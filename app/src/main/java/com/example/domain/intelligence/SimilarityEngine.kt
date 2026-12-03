package com.example.domain.intelligence

import com.example.domain.model.DuplicateGroup
import com.example.domain.model.ItemType
import com.example.domain.model.SavedItem
import com.example.domain.model.SimilaritySuggestion
import java.util.Locale

object SimilarityEngine {

    private val stopWords = setOf(
        "the", "and", "for", "with", "this", "that", "from", "your", "have", "are", "was",
        "how", "what", "when", "into", "about", "com", "www", "http", "https", "html",
    )

    fun findSimilarItems(
        target: SavedItem,
        candidates: List<SavedItem>,
        maxResults: Int = 5,
    ): List<SimilaritySuggestion> {
        if (target.isLockedRedacted) return emptyList()
        val targetTokens = tokenize(target)

        return candidates
            .asSequence()
            .filter { it.id != target.id && !it.isArchived && !it.isLockedRedacted }
            .mapNotNull { candidate ->
                val candidateTokens = tokenize(candidate)
                val tokenScore = jaccard(targetTokens, candidateTokens)
                val tagOverlap = jaccard(
                    target.tags.map { it.lowercase(Locale.ROOT) }.toSet(),
                    candidate.tags.map { it.lowercase(Locale.ROOT) }.toSet(),
                )
                val sameCategory = if (target.category.equals(candidate.category, ignoreCase = true) &&
                    !target.category.equals("Unsorted", ignoreCase = true)
                ) 0.18f else 0f
                val samePlatform = if (target.platform == candidate.platform && target.itemType == ItemType.LINK) 0.08f else 0f

                val totalScore = (tokenScore * 0.50f) + (tagOverlap * 0.34f) + sameCategory + samePlatform
                if (totalScore >= 0.22f) {
                    val reason = when {
                        tagOverlap > 0.2f -> "Shared tags & topic"
                        sameCategory > 0f && tokenScore > 0.1f -> "Similar ${target.category.lowercase(Locale.ROOT)} content"
                        sameCategory > 0f -> "Same category: ${target.category}"
                        else -> "Related keywords"
                    }
                    SimilaritySuggestion(candidate, totalScore.coerceAtMost(1f), reason)
                } else {
                    null
                }
            }
            .sortedByDescending { it.score }
            .take(maxResults)
            .toList()
    }

    fun detectDuplicates(items: List<SavedItem>): List<DuplicateGroup> {
        val mediaItems = items.filter {
            (it.itemType == ItemType.SCREENSHOT || it.itemType == ItemType.SCREEN_RECORDING) && !it.isLockedRedacted
        }
        val groups = mutableListOf<DuplicateGroup>()
        val groupedIds = mutableSetOf<String>()

        // 1. Exact SHA-256 matches
        mediaItems
            .filter { !it.fileHash.isNullOrBlank() }
            .groupBy { it.fileHash!! }
            .forEach { (hash, list) ->
                if (list.size > 1) {
                    groups += DuplicateGroup(
                        key = "exact_$hash",
                        isExact = true,
                        items = list.sortedBy { it.createdAt },
                    )
                    list.forEach { groupedIds += it.id }
                }
            }

        // 2. Visually similar perceptual dHash matches
        val remaining = mediaItems.filter { it.id !in groupedIds && !it.perceptualHash.isNullOrBlank() }
        val visited = mutableSetOf<String>()
        for (i in remaining.indices) {
            val anchor = remaining[i]
            if (anchor.id in visited) continue
            val cluster = mutableListOf(anchor)
            for (j in i + 1 until remaining.size) {
                val other = remaining[j]
                if (other.id in visited) continue
                val dist = ScreenshotAnalyzer.hammingDistance(anchor.perceptualHash!!, other.perceptualHash!!)
                if (dist <= 8) {
                    cluster += other
                }
            }
            if (cluster.size > 1) {
                cluster.forEach { visited += it.id }
                groups += DuplicateGroup(
                    key = "near_${anchor.id}",
                    isExact = false,
                    items = cluster.sortedBy { it.createdAt },
                )
            }
        }
        return groups
    }

    private fun tokenize(item: SavedItem): Set<String> {
        val raw = "${item.title} ${item.description} ${item.notes} ${item.ocrText} ${item.tags.joinToString(" ")}"
        return raw.lowercase(Locale.ROOT)
            .split(Regex("[^a-z0-9]+"))
            .filter { it.length >= 3 && it !in stopWords }
            .toSet()
    }

    private fun jaccard(a: Set<String>, b: Set<String>): Float {
        if (a.isEmpty() || b.isEmpty()) return 0f
        val intersection = a.intersect(b).size.toFloat()
        val union = a.union(b).size.toFloat()
        return if (union == 0f) 0f else intersection / union
    }
}
