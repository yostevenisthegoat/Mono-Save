package com.example

import com.example.domain.intelligence.SimilarityEngine
import com.example.domain.intelligence.UrlRecognizer
import com.example.domain.model.AvailabilityStatus
import com.example.domain.model.BuiltInCollections
import com.example.domain.model.ItemType
import com.example.domain.model.PlatformType
import com.example.domain.model.SavedItem
import com.example.domain.security.PrivateItemPayload
import com.example.domain.security.VaultCryptoManager
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class MonoSaveUnitTest {

    @Test
    fun `url recognizer identifies platforms and strips tracking parameters`() {
        val yt = UrlRecognizer.recognize("Check this out: https://www.youtube.com/watch?v=dQw4w9WgXcQ&si=abc123&utm_source=share")
        assertNotNull(yt)
        assertEquals(PlatformType.YOUTUBE, yt!!.platform)
        assertEquals(BuiltInCollections.WATCH_LATER, yt.suggestedCollectionId)
        assertEquals("https://www.youtube.com/watch?v=dQw4w9WgXcQ", yt.normalizedUrl)

        val tt = UrlRecognizer.recognize("https://vm.tiktok.com/ZM8abc123/?_r=1")
        assertNotNull(tt)
        assertEquals(PlatformType.TIKTOK, tt!!.platform)

        val web = UrlRecognizer.recognize("https://developer.android.com/jetpack/compose?utm_medium=social")
        assertNotNull(web)
        assertEquals(PlatformType.WEBSITE, web!!.platform)
        assertEquals("developer.android.com", web.domain)
        assertEquals(BuiltInCollections.READ_LATER, web.suggestedCollectionId)
    }

    @Test
    fun `similarity engine finds related desk setup items and exact duplicates`() {
        val item1 = sampleItem(
            id = "1",
            title = "Minimal Desk Setup Ideas",
            tags = listOf("desk", "workspace", "minimal"),
            category = "Design",
            fileHash = "hash_abc",
        )
        val item2 = sampleItem(
            id = "2",
            title = "Clean Workspace Desk Inspiration",
            tags = listOf("desk", "workspace"),
            category = "Design",
            fileHash = "hash_abc",
        )
        val item3 = sampleItem(
            id = "3",
            title = "Best Ramen in Tokyo",
            tags = listOf("ramen", "food"),
            category = "Food",
            fileHash = "hash_xyz",
        )

        val related = SimilarityEngine.findSimilarItems(item1, listOf(item1, item2, item3))
        assertEquals(1, related.size)
        assertEquals("2", related.first().item.id)

        val dupes = SimilarityEngine.detectDuplicates(
            listOf(
                item1.copy(itemType = ItemType.SCREENSHOT),
                item2.copy(itemType = ItemType.SCREENSHOT),
                item3.copy(itemType = ItemType.SCREENSHOT),
            ),
        )
        assertEquals(1, dupes.size)
        assertTrue(dupes.first().isExact)
        assertEquals(2, dupes.first().items.size)
    }

    @Test
    fun `vault crypto hashes pins securely and roundtrips encrypted payloads`() {
        val crypto = VaultCryptoManager()
        val (hash, salt) = crypto.hashPin("2580")
        assertTrue(crypto.verifyPin("2580", hash, salt))
        assertFalse(crypto.verifyPin("1234", hash, salt))

        val payload = PrivateItemPayload(
            title = "Secret Recipe",
            description = "Hidden note",
            url = "https://example.com/secret",
            notes = "Private notes",
            ocrText = "CONFIDENTIAL",
            thumbnailPath = null,
        )
        val encrypted = crypto.encryptPayload(payload)
        assertFalse(encrypted.contains("Secret Recipe"))
        val decrypted = crypto.decryptPayload(encrypted)
        assertEquals(payload, decrypted)
    }

    private fun sampleItem(
        id: String,
        title: String,
        tags: List<String>,
        category: String,
        fileHash: String,
    ) = SavedItem(
        id = id,
        itemType = ItemType.LINK,
        url = "https://example.com/$id",
        normalizedUrl = "https://example.com/$id",
        domain = "example.com",
        platform = PlatformType.WEBSITE,
        title = title,
        description = "",
        notes = "",
        thumbnailPath = null,
        mediaUri = null,
        fileHash = fileHash,
        perceptualHash = null,
        ocrText = "",
        category = category,
        categoryConfidence = 0.9f,
        isManuallyCategorized = false,
        isFavorite = false,
        isPinned = false,
        isArchived = false,
        isReadOrWatched = false,
        availabilityStatus = AvailabilityStatus.NOT_CHECKED,
        lastCheckedAt = null,
        durationMs = 0L,
        fileSizeBytes = 0L,
        sourceFolder = null,
        isPrivate = false,
        createdAt = 1000L,
        lastViewedAt = null,
        tags = tags,
        collectionIds = listOf(BuiltInCollections.INBOX),
    )
}
