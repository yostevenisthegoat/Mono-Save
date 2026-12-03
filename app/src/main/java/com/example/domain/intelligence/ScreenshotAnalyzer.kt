package com.example.domain.intelligence

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.media.MediaMetadataRetriever
import android.net.Uri
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.label.ImageLabeling
import com.google.mlkit.vision.label.defaults.ImageLabelerOptions
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.security.MessageDigest
import java.util.Locale
import kotlin.coroutines.resume

data class ScreenshotAnalysisResult(
    val thumbnailPath: String?,
    val fileHash: String?,
    val perceptualHash: String?,
    val ocrText: String,
    val category: String,
    val confidence: Float,
    val suggestedTags: List<String>,
    val durationMs: Long = 0L,
    val fileSizeBytes: Long = 0L,
)

class ScreenshotAnalyzer(private val context: Context) {

    private val textRecognizer by lazy {
        TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
    }

    private val imageLabeler by lazy {
        ImageLabeling.getClient(ImageLabelerOptions.DEFAULT_OPTIONS)
    }

    suspend fun analyzeImageUri(
        uri: Uri,
        itemId: String,
        ocrEnabled: Boolean,
        autoCategorizeEnabled: Boolean,
    ): ScreenshotAnalysisResult = withContext(Dispatchers.IO) {
        val fileHash = computeSha256(uri)
        val sizeBytes = queryUriSize(uri)
        val bitmap = decodeSampledBitmap(uri, maxDimension = 1280)
        val thumbPath = bitmap?.let { saveThumbnail(it, itemId) }
        val pHash = bitmap?.let { computeDHash(it) }

        var ocrText = ""
        val mlLabels = mutableListOf<Pair<String, Float>>()

        if (bitmap != null) {
            val inputImage = InputImage.fromBitmap(bitmap, 0)
            if (ocrEnabled) {
                ocrText = runTextRecognition(inputImage)
            }
            if (autoCategorizeEnabled) {
                mlLabels += runImageLabeling(inputImage)
            }
        }

        val classification = if (autoCategorizeEnabled) {
            classify(ocrText = ocrText, labels = mlLabels)
        } else {
            ClassificationOutcome(category = "Unsorted", confidence = 0f, tags = emptyList())
        }

        ScreenshotAnalysisResult(
            thumbnailPath = thumbPath,
            fileHash = fileHash,
            perceptualHash = pHash,
            ocrText = ocrText,
            category = classification.category,
            confidence = classification.confidence,
            suggestedTags = classification.tags,
            fileSizeBytes = sizeBytes,
        )
    }

    suspend fun analyzeVideoUri(
        uri: Uri,
        itemId: String,
        fileName: String,
    ): ScreenshotAnalysisResult = withContext(Dispatchers.IO) {
        val fileHash = computeSha256(uri)
        val sizeBytes = queryUriSize(uri)
        var durationMs = 0L
        var thumbPath: String? = null
        var pHash: String? = null

        val retriever = MediaMetadataRetriever()
        try {
            retriever.setDataSource(context, uri)
            durationMs = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: 0L
            val frame = retriever.getFrameAtTime(500_000L, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
                ?: retriever.frameAtTime
            if (frame != null) {
                thumbPath = saveThumbnail(frame, itemId)
                pHash = computeDHash(frame)
            }
        } catch (_: Exception) {
        } finally {
            runCatching { retriever.release() }
        }

        val classification = classify(ocrText = fileName, labels = emptyList())
        ScreenshotAnalysisResult(
            thumbnailPath = thumbPath,
            fileHash = fileHash,
            perceptualHash = pHash,
            ocrText = "",
            category = if (classification.confidence >= 0.55f) classification.category else "Unsorted",
            confidence = classification.confidence,
            suggestedTags = listOf("Recording"),
            durationMs = durationMs,
            fileSizeBytes = sizeBytes,
        )
    }

    private suspend fun runTextRecognition(image: InputImage): String =
        suspendCancellableCoroutine { cont ->
            textRecognizer.process(image)
                .addOnSuccessListener { result ->
                    if (cont.isActive) cont.resume(result.text.trim())
                }
                .addOnFailureListener {
                    if (cont.isActive) cont.resume("")
                }
        }

    private suspend fun runImageLabeling(image: InputImage): List<Pair<String, Float>> =
        suspendCancellableCoroutine { cont ->
            imageLabeler.process(image)
                .addOnSuccessListener { labels ->
                    if (cont.isActive) {
                        cont.resume(labels.map { it.text to it.confidence })
                    }
                }
                .addOnFailureListener {
                    if (cont.isActive) cont.resume(emptyList())
                }
        }

    data class ClassificationOutcome(
        val category: String,
        val confidence: Float,
        val tags: List<String>,
    )

    fun classify(ocrText: String, labels: List<Pair<String, Float>>): ClassificationOutcome {
        val textLower = ocrText.lowercase(Locale.ROOT)
        val scores = mutableMapOf<String, Float>()

        fun bump(category: String, amount: Float) {
            scores[category] = (scores[category] ?: 0f) + amount
        }

        val keywordRules: Map<String, List<String>> = mapOf(
            "Technology" to listOf("rtx", "nvidia", "cpu", "gpu", "kotlin", "android", "github", "code", "api", "terminal", "ssd", "ram", "laptop", "iphone", "pixel", "benchmark", "spec"),
            "Receipts" to listOf("subtotal", "total", "receipt", "invoice", "tax", "order #", "paid", "visa", "mastercard", "transaction", "qty"),
            "Finance" to listOf("balance", "portfolio", "stock", "crypto", "btc", "eth", "bank", "savings", "apr", "dividend", "transfer", "usd"),
            "Food" to listOf("recipe", "ingredients", "calories", "ramen", "restaurant", "menu", "coffee", "bake", "cook", "dinner", "lunch", "kitchen"),
            "Travel" to listOf("flight", "boarding", "hotel", "check-in", "itinerary", "airport", "tokyo", "japan", "airbnb", "passport", "gate"),
            "Maps" to listOf("directions", "min drive", "km", "miles", "route", "street", "ave", "blvd", "google maps", "eta"),
            "Shopping" to listOf("add to cart", "buy now", "checkout", "discount", "off", "free shipping", "wishlist", "price", "amazon"),
            "Gaming" to listOf("fps", "steam", "playstation", "xbox", "nintendo", "boss", "level", "quest", "match", "score", "esports", "controller"),
            "Fashion" to listOf("outfit", "sneakers", "jacket", "dress", "streetwear", "size", "brand", "collection", "hoodie"),
            "Education" to listOf("lecture", "study", "exam", "chapter", "university", "syllabus", "quiz", "notes", "formula", "theorem"),
            "Design" to listOf("figma", "typography", "palette", "ui", "ux", "wireframe", "layout", "font", "minimal", "inspiration"),
            "Conversations" to listOf("replied", "typing", "sent a message", "yesterday", "delivered", "read", "whatsapp", "imessage", "dm"),
            "Documents" to listOf("agreement", "pdf", "signed", "page", "certificate", "policy", "terms", "application", "id number"),
            "Quotes" to listOf("quote", "mindset", "wisdom", "discipline", "never give up", "philosophy"),
            "Memes" to listOf("when you", "nobody:", "pov:", "me trying", "meme", "lmao", "bro really"),
            "Social Media" to listOf("followers", "following", "likes", "comments", "repost", "subscribe", "@"),
            "Entertainment" to listOf("episode", "season", "trailer", "movie", "album", "spotify", "netflix", "concert"),
        )

        keywordRules.forEach { (category, keywords) ->
            var hits = 0
            keywords.forEach { kw ->
                if (textLower.contains(kw)) hits++
            }
            if (hits > 0) {
                bump(category, (0.42f + hits * 0.16f).coerceAtMost(0.95f))
            }
        }

        val labelRules: Map<String, String> = mapOf(
            "food" to "Food",
            "dish" to "Food",
            "cuisine" to "Food",
            "fast food" to "Food",
            "computer" to "Technology",
            "electronics" to "Technology",
            "keyboard" to "Technology",
            "mobile phone" to "Technology",
            "car" to "Travel",
            "airplane" to "Travel",
            "mountain" to "Travel",
            "building" to "Travel",
            "clothing" to "Fashion",
            "shoe" to "Fashion",
            "furniture" to "Design",
            "room" to "Design",
            "book" to "Education",
            "paper" to "Documents",
            "cat" to "Memes",
            "dog" to "Memes",
        )

        labels.forEach { (rawLabel, conf) ->
            val mapped = labelRules[rawLabel.lowercase(Locale.ROOT)]
            if (mapped != null) {
                bump(mapped, conf * 0.72f)
            }
        }

        val best = scores.maxByOrNull { it.value }
        val finalCategory = if (best != null && best.value >= 0.55f) best.key else "Unsorted"
        val finalConfidence = (best?.value ?: 0f).coerceIn(0f, 0.99f)

        val tags = buildList {
            if (finalCategory != "Unsorted") add(finalCategory)
            labels.sortedByDescending { it.second }
                .take(2)
                .map { it.first.trim() }
                .filter { it.isNotBlank() && !it.equals(finalCategory, ignoreCase = true) }
                .forEach { add(it) }
        }.distinct()

        return ClassificationOutcome(finalCategory, finalConfidence, tags)
    }

    private fun decodeSampledBitmap(uri: Uri, maxDimension: Int): Bitmap? {
        return runCatching {
            val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            context.contentResolver.openInputStream(uri)?.use {
                BitmapFactory.decodeStream(it, null, boundsOpts)
            }
            var sampleSize = 1
            while (boundsOpts.outWidth / sampleSize > maxDimension ||
                boundsOpts.outHeight / sampleSize > maxDimension
            ) {
                sampleSize *= 2
            }
            val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
            context.contentResolver.openInputStream(uri)?.use {
                BitmapFactory.decodeStream(it, null, decodeOpts)
            }
        }.getOrNull()
    }

    private fun saveThumbnail(bitmap: Bitmap, itemId: String): String? {
        return runCatching {
            val dir = File(context.filesDir, "thumbnails").apply { mkdirs() }
            val outFile = File(dir, "$itemId.jpg")
            val scale = minOf(640f / bitmap.width.coerceAtLeast(1), 640f / bitmap.height.coerceAtLeast(1), 1f)
            val scaled = if (scale < 1f) {
                Bitmap.createScaledBitmap(
                    bitmap,
                    (bitmap.width * scale).toInt().coerceAtLeast(1),
                    (bitmap.height * scale).toInt().coerceAtLeast(1),
                    true,
                )
            } else {
                bitmap
            }
            FileOutputStream(outFile).use { fos ->
                scaled.compress(Bitmap.CompressFormat.JPEG, 82, fos)
            }
            outFile.absolutePath
        }.getOrNull()
    }

    private fun computeSha256(uri: Uri): String? {
        return runCatching {
            val digest = MessageDigest.getInstance("SHA-256")
            context.contentResolver.openInputStream(uri)?.use { stream ->
                val buffer = ByteArray(8192)
                var read: Int
                while (stream.read(buffer).also { read = it } != -1) {
                    digest.update(buffer, 0, read)
                }
            } ?: return null
            digest.digest().joinToString("") { "%02x".format(it) }
        }.getOrNull()
    }

    private fun queryUriSize(uri: Uri): Long {
        return runCatching {
            context.contentResolver.openAssetFileDescriptor(uri, "r")?.use { it.length.coerceAtLeast(0L) } ?: 0L
        }.getOrDefault(0L)
    }

    companion object {
        fun computeDHash(bitmap: Bitmap): String {
            val small = Bitmap.createScaledBitmap(bitmap, 9, 8, true)
            var hash = 0L
            var bit = 0
            for (y in 0 until 8) {
                for (x in 0 until 8) {
                    val left = luma(small.getPixel(x, y))
                    val right = luma(small.getPixel(x + 1, y))
                    if (left > right) {
                        hash = hash or (1L shl bit)
                    }
                    bit++
                }
            }
            return java.lang.Long.toHexString(hash).padStart(16, '0')
        }

        private fun luma(pixel: Int): Int {
            val r = (pixel shr 16) and 0xFF
            val g = (pixel shr 8) and 0xFF
            val b = pixel and 0xFF
            return (r * 299 + g * 587 + b * 114) / 1000
        }

        fun hammingDistance(hex1: String, hex2: String): Int {
            val v1 = runCatching { java.lang.Long.parseUnsignedLong(hex1, 16) }.getOrNull() ?: return 64
            val v2 = runCatching { java.lang.Long.parseUnsignedLong(hex2, 16) }.getOrNull() ?: return 64
            return java.lang.Long.bitCount(v1 xor v2)
        }
    }
}
