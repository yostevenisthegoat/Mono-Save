package com.example.domain.intelligence

import com.example.domain.model.BuiltInCollections
import com.example.domain.model.PlatformType
import java.net.URI
import java.net.URLDecoder
import java.net.URLEncoder
import java.util.Locale

data class RecognizedUrl(
    val originalUrl: String,
    val normalizedUrl: String,
    val domain: String,
    val platform: PlatformType,
    val suggestedCollectionId: String,
    val suggestedCategory: String,
)

object UrlRecognizer {

    private val urlRegex = Regex(
        pattern = """(https?://[^\s<>"'\)\]]+|(?:www\.)[a-zA-Z0-9\-]+(?:\.[a-zA-Z]{2,})+[^\s<>"'\)\]]*)""",
        option = RegexOption.IGNORE_CASE,
    )

    private val trackingParams = setOf(
        "utm_source", "utm_medium", "utm_campaign", "utm_term", "utm_content", "utm_id",
        "fbclid", "igshid", "igsh", "si", "ref_src", "ref_url", "mc_cid", "mc_eid",
        "gclid", "yclid", "_r", "checksum", "sec_user_id", "share_app_id",
    )

    fun extractFirstUrl(rawText: String): String? {
        val trimmed = rawText.trim()
        if (trimmed.isEmpty()) return null
        val match = urlRegex.find(trimmed)?.value ?: return null
        val cleaned = match.trimEnd('.', ',', ';', ')', ']', '!', '?')
        return if (cleaned.startsWith("http://", ignoreCase = true) ||
            cleaned.startsWith("https://", ignoreCase = true)
        ) {
            cleaned
        } else {
            "https://$cleaned"
        }
    }

    fun isValidHttpUrl(input: String): Boolean {
        return runCatching {
            val uri = URI(input.trim())
            val scheme = uri.scheme?.lowercase(Locale.ROOT)
            (scheme == "http" || scheme == "https") && !uri.host.isNullOrBlank()
        }.getOrDefault(false)
    }

    fun recognize(rawInput: String): RecognizedUrl? {
        val extracted = extractFirstUrl(rawInput) ?: return null
        if (!isValidHttpUrl(extracted)) return null

        val uri = URI(extracted)
        val rawHost = uri.host?.lowercase(Locale.ROOT) ?: return null
        val cleanHost = rawHost.removePrefix("www.").removePrefix("m.").removePrefix("mobile.")
        val platform = detectPlatform(cleanHost, uri.path.orEmpty())
        val normalized = normalizeUri(uri, platform)

        val suggestedCollection = when (platform) {
            PlatformType.YOUTUBE, PlatformType.TIKTOK -> BuiltInCollections.WATCH_LATER
            PlatformType.INSTAGRAM -> if (uri.path.orEmpty().contains("/reel", ignoreCase = true)) {
                BuiltInCollections.WATCH_LATER
            } else {
                BuiltInCollections.INBOX
            }
            PlatformType.WEBSITE, PlatformType.REDDIT -> BuiltInCollections.READ_LATER
            else -> BuiltInCollections.INBOX
        }

        val suggestedCategory = when (platform) {
            PlatformType.YOUTUBE, PlatformType.TIKTOK -> "Entertainment"
            PlatformType.PINTEREST -> "Design"
            PlatformType.INSTAGRAM, PlatformType.FACEBOOK, PlatformType.X, PlatformType.REDDIT -> "Social Media"
            else -> "Technology"
        }

        return RecognizedUrl(
            originalUrl = extracted,
            normalizedUrl = normalized,
            domain = cleanHost,
            platform = platform,
            suggestedCollectionId = suggestedCollection,
            suggestedCategory = suggestedCategory,
        )
    }

    private fun detectPlatform(host: String, path: String): PlatformType {
        return when {
            host == "tiktok.com" || host.endsWith(".tiktok.com") -> PlatformType.TIKTOK
            host == "instagram.com" || host.endsWith(".instagram.com") || host == "instagr.am" -> PlatformType.INSTAGRAM
            host == "youtube.com" || host.endsWith(".youtube.com") || host == "youtu.be" -> PlatformType.YOUTUBE
            host == "facebook.com" || host.endsWith(".facebook.com") || host == "fb.watch" || host == "fb.com" -> PlatformType.FACEBOOK
            host == "reddit.com" || host.endsWith(".reddit.com") || host == "redd.it" -> PlatformType.REDDIT
            host == "x.com" || host.endsWith(".x.com") || host == "twitter.com" || host.endsWith(".twitter.com") -> PlatformType.X
            host == "pinterest.com" || host.endsWith(".pinterest.com") || host == "pin.it" -> PlatformType.PINTEREST
            else -> PlatformType.WEBSITE
        }
    }

    private fun normalizeUri(uri: URI, platform: PlatformType): String {
        val scheme = (uri.scheme ?: "https").lowercase(Locale.ROOT)
        val host = uri.host?.lowercase(Locale.ROOT) ?: ""
        val path = uri.rawPath?.trimEnd('/').orEmpty()
        val rawQuery = uri.rawQuery

        val filteredQuery = if (!rawQuery.isNullOrBlank()) {
            rawQuery.split("&")
                .mapNotNull { pair ->
                    val idx = pair.indexOf('=')
                    val key = if (idx >= 0) pair.substring(0, idx) else pair
                    val value = if (idx >= 0) pair.substring(idx + 1) else ""
                    val lowerKey = URLDecoder.decode(key, "UTF-8").lowercase(Locale.ROOT)
                    if (lowerKey in trackingParams) {
                        null
                    } else if (platform != PlatformType.YOUTUBE && lowerKey == "t") {
                        null
                    } else {
                        val encKey = URLEncoder.encode(URLDecoder.decode(key, "UTF-8"), "UTF-8")
                        if (idx >= 0) "$encKey=$value" else encKey
                    }
                }
                .joinToString("&")
        } else {
            ""
        }

        return buildString {
            append(scheme).append("://").append(host)
            if (uri.port != -1 && uri.port != 80 && uri.port != 443) {
                append(":").append(uri.port)
            }
            append(path)
            if (filteredQuery.isNotEmpty()) {
                append("?").append(filteredQuery)
            }
        }
    }
}
