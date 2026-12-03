package com.example.domain.model

data class SavedItem(
    val id: String,
    val itemType: ItemType,
    val url: String?,
    val normalizedUrl: String?,
    val domain: String?,
    val platform: PlatformType,
    val title: String,
    val description: String,
    val notes: String,
    val thumbnailPath: String?,
    val mediaUri: String?,
    val fileHash: String?,
    val perceptualHash: String?,
    val ocrText: String,
    val category: String,
    val categoryConfidence: Float,
    val isManuallyCategorized: Boolean,
    val isFavorite: Boolean,
    val isPinned: Boolean,
    val isArchived: Boolean,
    val isReadOrWatched: Boolean,
    val availabilityStatus: AvailabilityStatus,
    val lastCheckedAt: Long?,
    val durationMs: Long,
    val fileSizeBytes: Long,
    val sourceFolder: String?,
    val isPrivate: Boolean,
    val isLockedRedacted: Boolean = false,
    val createdAt: Long,
    val lastViewedAt: Long?,
    val tags: List<String> = emptyList(),
    val collectionIds: List<String> = emptyList(),
)

data class CollectionInfo(
    val id: String,
    val name: String,
    val description: String,
    val iconKey: String,
    val colorKey: String,
    val coverPath: String?,
    val parentCollectionId: String?,
    val isSystem: Boolean,
    val isSmart: Boolean,
    val smartRule: SmartRule?,
    val isPrivate: Boolean,
    val sortOrder: Int,
    val createdAt: Long,
    val itemCount: Int,
)

data class DuplicateGroup(
    val key: String,
    val isExact: Boolean,
    val items: List<SavedItem>,
)

data class SimilaritySuggestion(
    val item: SavedItem,
    val score: Float,
    val reason: String,
)

data class CategoryBreakdown(
    val category: String,
    val count: Int,
    val percentage: Int,
)

data class PlatformBreakdown(
    val platform: PlatformType,
    val count: Int,
)

data class DayActivity(
    val dayLabel: String,
    val count: Int,
)

data class LibraryStats(
    val totalLinks: Int,
    val totalScreenshots: Int,
    val totalRecordings: Int,
    val totalCollections: Int,
    val totalFavorites: Int,
    val totalArchived: Int,
    val totalTags: Int,
    val activeReminders: Int,
    val storageUsedBytes: Long,
    val dailyActivity: List<DayActivity>,
    val topCategories: List<CategoryBreakdown>,
    val topPlatforms: List<PlatformBreakdown>,
)

object ScreenshotCategories {
    val all = listOf(
        "Technology",
        "Food",
        "Fashion",
        "Education",
        "Travel",
        "Shopping",
        "Design",
        "Memes",
        "Quotes",
        "Entertainment",
        "Gaming",
        "Social Media",
        "Finance",
        "Receipts",
        "Documents",
        "Conversations",
        "Maps",
        "Unsorted",
        "Other",
    )
}
