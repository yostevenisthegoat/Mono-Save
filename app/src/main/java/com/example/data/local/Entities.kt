package com.example.data.local

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Fts4
import androidx.room.Index
import androidx.room.PrimaryKey
import com.example.domain.model.AvailabilityStatus
import com.example.domain.model.ItemType
import com.example.domain.model.PlatformType

@Entity(
    tableName = "saved_items",
    indices = [
        Index(value = ["createdAt"]),
        Index(value = ["itemType"]),
        Index(value = ["category"]),
        Index(value = ["fileHash"]),
        Index(value = ["normalizedUrl"]),
    ],
)
data class SavedItemEntity(
    @PrimaryKey val id: String,
    val itemType: ItemType,
    val url: String? = null,
    val normalizedUrl: String? = null,
    val domain: String? = null,
    val platform: PlatformType = PlatformType.WEBSITE,
    val title: String,
    val description: String = "",
    val notes: String = "",
    val thumbnailPath: String? = null,
    val mediaUri: String? = null,
    val fileHash: String? = null,
    val perceptualHash: String? = null,
    val ocrText: String = "",
    val category: String = "Unsorted",
    val categoryConfidence: Float = 0f,
    val isManuallyCategorized: Boolean = false,
    val isFavorite: Boolean = false,
    val isPinned: Boolean = false,
    val isArchived: Boolean = false,
    val isReadOrWatched: Boolean = false,
    val availabilityStatus: AvailabilityStatus = AvailabilityStatus.NOT_CHECKED,
    val lastCheckedAt: Long? = null,
    val durationMs: Long = 0L,
    val fileSizeBytes: Long = 0L,
    val sourceFolder: String? = null,
    val isPrivate: Boolean = false,
    val encryptedPayload: String? = null,
    val createdAt: Long = System.currentTimeMillis(),
    val lastViewedAt: Long? = null,
)

@Fts4
@Entity(tableName = "saved_items_fts")
data class SavedItemFtsEntity(
    @PrimaryKey @ColumnInfo(name = "rowid") val rowId: Int = 0,
    val itemId: String,
    val title: String,
    val url: String,
    val domain: String,
    val description: String,
    val notes: String,
    val category: String,
    val ocrText: String,
    val tagsText: String,
)

@Entity(tableName = "collections")
data class CollectionEntity(
    @PrimaryKey val id: String,
    val name: String,
    val description: String = "",
    val iconKey: String = "folder",
    val colorKey: String = "lavender",
    val coverPath: String? = null,
    val parentCollectionId: String? = null,
    val isSystem: Boolean = false,
    val isSmart: Boolean = false,
    val smartRuleJson: String? = null,
    val isPrivate: Boolean = false,
    val sortOrder: Int = 100,
    val createdAt: Long = System.currentTimeMillis(),
)

@Entity(
    tableName = "item_collection_cross_ref",
    primaryKeys = ["itemId", "collectionId"],
    foreignKeys = [
        ForeignKey(
            entity = SavedItemEntity::class,
            parentColumns = ["id"],
            childColumns = ["itemId"],
            onDelete = ForeignKey.CASCADE,
        ),
        ForeignKey(
            entity = CollectionEntity::class,
            parentColumns = ["id"],
            childColumns = ["collectionId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index(value = ["collectionId"])],
)
data class ItemCollectionCrossRef(
    val itemId: String,
    val collectionId: String,
    val addedAt: Long = System.currentTimeMillis(),
)

@Entity(tableName = "tags")
data class TagEntity(
    @PrimaryKey val name: String,
    val usageCount: Int = 1,
    val createdAt: Long = System.currentTimeMillis(),
)

@Entity(
    tableName = "item_tag_cross_ref",
    primaryKeys = ["itemId", "tagName"],
    foreignKeys = [
        ForeignKey(
            entity = SavedItemEntity::class,
            parentColumns = ["id"],
            childColumns = ["itemId"],
            onDelete = ForeignKey.CASCADE,
        ),
        ForeignKey(
            entity = TagEntity::class,
            parentColumns = ["name"],
            childColumns = ["tagName"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index(value = ["tagName"])],
)
data class ItemTagCrossRef(
    val itemId: String,
    val tagName: String,
)

@Entity(
    tableName = "reminders",
    foreignKeys = [
        ForeignKey(
            entity = SavedItemEntity::class,
            parentColumns = ["id"],
            childColumns = ["itemId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index(value = ["itemId"])],
)
data class ReminderEntity(
    @PrimaryKey val id: String,
    val itemId: String,
    val title: String,
    val note: String = "",
    val triggerAtMillis: Long,
    val isCompleted: Boolean = false,
    val workRequestId: String? = null,
    val createdAt: Long = System.currentTimeMillis(),
)

@Entity(tableName = "search_history")
data class SearchHistoryEntity(
    @PrimaryKey val query: String,
    val searchedAt: Long = System.currentTimeMillis(),
)
