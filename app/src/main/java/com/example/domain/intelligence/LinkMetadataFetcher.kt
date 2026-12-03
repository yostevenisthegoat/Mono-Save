package com.example.domain.intelligence

import android.content.Context
import com.example.domain.model.AvailabilityStatus
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.net.URI
import java.util.concurrent.TimeUnit

data class LinkMetadataResult(
    val title: String?,
    val description: String?,
    val thumbnailPath: String?,
    val status: AvailabilityStatus,
)

class LinkMetadataFetcher(private val context: Context) {

    private val client = OkHttpClient.Builder()
        .connectTimeout(7, TimeUnit.SECONDS)
        .readTimeout(8, TimeUnit.SECONDS)
        .followRedirects(true)
        .followSslRedirects(true)
        .build()

    suspend fun fetchMetadata(url: String, itemId: String): LinkMetadataResult = withContext(Dispatchers.IO) {
        try {
            val request = Request.Builder()
                .url(url)
                .header("User-Agent", "Mozilla/5.0 (Linux; Android 14) AppleWebKit/537.36 Chrome/124.0 Mobile Safari/537.36")
                .header("Accept", "text/html,application/xhtml+xml,application/xml;q=0.9,*/*;q=0.8")
                .build()

            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    return@withContext LinkMetadataResult(
                        title = null,
                        description = null,
                        thumbnailPath = null,
                        status = AvailabilityStatus.UNAVAILABLE,
                    )
                }

                val bodyString = response.body?.string()?.take(180_000).orEmpty()
                val title = extractMetaContent(bodyString, "og:title")
                    ?: extractMetaContent(bodyString, "twitter:title")
                    ?: extractHtmlTitle(bodyString)

                val description = extractMetaContent(bodyString, "og:description")
                    ?: extractMetaContent(bodyString, "twitter:description")
                    ?: extractMetaName(bodyString, "description")

                val rawImageUrl = extractMetaContent(bodyString, "og:image")
                    ?: extractMetaContent(bodyString, "twitter:image")

                val resolvedImageUrl = rawImageUrl?.let { resolveRelativeUrl(url, it) }
                val localThumb = resolvedImageUrl?.let { downloadThumbnail(it, itemId) }

                LinkMetadataResult(
                    title = title?.takeIf { it.isNotBlank() },
                    description = description?.takeIf { it.isNotBlank() },
                    thumbnailPath = localThumb,
                    status = AvailabilityStatus.AVAILABLE,
                )
            }
        } catch (_: Exception) {
            LinkMetadataResult(
                title = null,
                description = null,
                thumbnailPath = null,
                status = AvailabilityStatus.NETWORK_ERROR,
            )
        }
    }

    suspend fun checkAvailability(url: String): AvailabilityStatus = withContext(Dispatchers.IO) {
        try {
            val request = Request.Builder()
                .url(url)
                .head()
                .header("User-Agent", "MonoSave/1.0")
                .build()
            client.newCall(request).execute().use { response ->
                when {
                    response.isSuccessful -> AvailabilityStatus.AVAILABLE
                    response.code == 405 -> {
                        val getReq = Request.Builder().url(url).get().build()
                        client.newCall(getReq).execute().use { getResp ->
                            if (getResp.isSuccessful) AvailabilityStatus.AVAILABLE else AvailabilityStatus.UNAVAILABLE
                        }
                    }
                    else -> AvailabilityStatus.UNAVAILABLE
                }
            }
        } catch (_: Exception) {
            AvailabilityStatus.NETWORK_ERROR
        }
    }

    private fun downloadThumbnail(imageUrl: String, itemId: String): String? {
        return runCatching {
            val req = Request.Builder()
                .url(imageUrl)
                .header("User-Agent", "MonoSave/1.0")
                .build()
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return null
                val bytes = resp.body?.bytes() ?: return null
                if (bytes.isEmpty() || bytes.size > 4 * 1024 * 1024) return null
                val dir = File(context.filesDir, "thumbnails").apply { mkdirs() }
                val outFile = File(dir, "$itemId.jpg")
                outFile.writeBytes(bytes)
                outFile.absolutePath
            }
        }.getOrNull()
    }

    private fun resolveRelativeUrl(baseUrl: String, target: String): String? {
        return runCatching {
            URI(baseUrl).resolve(target.trim()).toString()
        }.getOrNull()
    }

    private fun extractMetaContent(html: String, property: String): String? {
        val pattern1 = Regex(
            """<meta[^>]*?(?:property|name)\s*=\s*["']${Regex.escape(property)}["'][^>]*?content\s*=\s*["']([^"']+)["']""",
            RegexOption.IGNORE_CASE,
        )
        val pattern2 = Regex(
            """<meta[^>]*?content\s*=\s*["']([^"']+)["'][^>]*?(?:property|name)\s*=\s*["']${Regex.escape(property)}["']""",
            RegexOption.IGNORE_CASE,
        )
        val raw = pattern1.find(html)?.groupValues?.getOrNull(1)
            ?: pattern2.find(html)?.groupValues?.getOrNull(1)
        return raw?.let(::decodeHtmlEntities)?.trim()
    }

    private fun extractMetaName(html: String, name: String): String? = extractMetaContent(html, name)

    private fun extractHtmlTitle(html: String): String? {
        val match = Regex("""<title[^>]*>(.*?)</title>""", setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL))
            .find(html)
        return match?.groupValues?.getOrNull(1)?.let(::decodeHtmlEntities)?.replace(Regex("\\s+"), " ")?.trim()
    }

    private fun decodeHtmlEntities(input: String): String {
        return input
            .replace("&amp;", "&")
            .replace("&lt;", "<")
            .replace("&gt;", ">")
            .replace("&quot;", "\"")
            .replace("&#39;", "'")
            .replace("&apos;", "'")
            .replace("&nbsp;", " ")
    }
}
