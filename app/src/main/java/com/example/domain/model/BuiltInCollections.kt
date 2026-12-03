package com.example.domain.model

import com.example.data.local.CollectionEntity
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

object BuiltInCollections {
    const val INBOX = "sys_inbox"
    const val FAVORITES = "sys_favorites"
    const val READ_LATER = "sys_read_later"
    const val WATCH_LATER = "sys_watch_later"
    const val ARCHIVED = "sys_archived"
    const val SCREENSHOTS = "sys_screenshots"

    const val SMART_TIKTOK = "smart_tiktok"
    const val SMART_YOUTUBE = "smart_youtube"
    const val SMART_SCREENSHOTS = "smart_screenshots"
    const val SMART_FOOD = "smart_food"
    const val SMART_RECENT_SAVED = "smart_recent_saved"
    const val SMART_RECENT_VIEWED = "smart_recent_viewed"
    const val SMART_UNSORTED = "smart_unsorted"

    private val json = Json { encodeDefaults = true; ignoreUnknownKeys = true }

    fun systemDefaults(now: Long = System.currentTimeMillis()): List<CollectionEntity> = listOf(
        CollectionEntity(
            id = INBOX,
            name = "Inbox",
            description = "Quickly saved & unorganized items",
            iconKey = "inbox",
            colorKey = "lavender",
            isSystem = true,
            isSmart = false,
            sortOrder = 0,
            createdAt = now,
        ),
        CollectionEntity(
            id = FAVORITES,
            name = "Favorites",
            description = "Your favorite content",
            iconKey = "star",
            colorKey = "amber",
            isSystem = true,
            isSmart = false,
            sortOrder = 1,
            createdAt = now,
        ),
        CollectionEntity(
            id = READ_LATER,
            name = "Read Later",
            description = "Save for later reading",
            iconKey = "book",
            colorKey = "emerald",
            isSystem = true,
            isSmart = false,
            sortOrder = 2,
            createdAt = now,
        ),
        CollectionEntity(
            id = WATCH_LATER,
            name = "Watch Later",
            description = "Videos to watch",
            iconKey = "play",
            colorKey = "coral",
            isSystem = true,
            isSmart = false,
            sortOrder = 3,
            createdAt = now,
        ),
        CollectionEntity(
            id = SCREENSHOTS,
            name = "Screenshots",
            description = "Your captured moments",
            iconKey = "image",
            colorKey = "violet",
            isSystem = true,
            isSmart = false,
            sortOrder = 4,
            createdAt = now,
        ),
        CollectionEntity(
            id = ARCHIVED,
            name = "Archived",
            description = "Hidden but saved",
            iconKey = "archive",
            colorKey = "orange",
            isSystem = true,
            isSmart = false,
            sortOrder = 5,
            createdAt = now,
        ),
        CollectionEntity(
            id = SMART_TIKTOK,
            name = "All TikTok Links",
            description = "Smart rule: TikTok saves",
            iconKey = "video",
            colorKey = "pink",
            isSystem = true,
            isSmart = true,
            smartRuleJson = json.encodeToString(SmartRule(platform = PlatformType.TIKTOK)),
            sortOrder = 10,
            createdAt = now,
        ),
        CollectionEntity(
            id = SMART_YOUTUBE,
            name = "All YouTube Videos",
            description = "Smart rule: YouTube videos",
            iconKey = "play",
            colorKey = "coral",
            isSystem = true,
            isSmart = true,
            smartRuleJson = json.encodeToString(SmartRule(platform = PlatformType.YOUTUBE)),
            sortOrder = 11,
            createdAt = now,
        ),
        CollectionEntity(
            id = SMART_SCREENSHOTS,
            name = "All Screenshots",
            description = "Smart rule: Captured screenshots",
            iconKey = "image",
            colorKey = "violet",
            isSystem = true,
            isSmart = true,
            smartRuleJson = json.encodeToString(SmartRule(itemType = ItemType.SCREENSHOT)),
            sortOrder = 12,
            createdAt = now,
        ),
        CollectionEntity(
            id = SMART_FOOD,
            name = "All Food Content",
            description = "Smart rule: Food & recipes",
            iconKey = "food",
            colorKey = "amber",
            isSystem = true,
            isSmart = true,
            smartRuleJson = json.encodeToString(SmartRule(category = "Food")),
            sortOrder = 13,
            createdAt = now,
        ),
        CollectionEntity(
            id = SMART_RECENT_SAVED,
            name = "Recently Saved",
            description = "Saved in the last 7 days",
            iconKey = "clock",
            colorKey = "blue",
            isSystem = true,
            isSmart = true,
            smartRuleJson = json.encodeToString(SmartRule(recentDays = 7)),
            sortOrder = 14,
            createdAt = now,
        ),
        CollectionEntity(
            id = SMART_RECENT_VIEWED,
            name = "Recently Viewed",
            description = "Items you opened recently",
            iconKey = "history",
            colorKey = "cyan",
            isSystem = true,
            isSmart = true,
            smartRuleJson = json.encodeToString(SmartRule(recentlyViewedOnly = true)),
            sortOrder = 15,
            createdAt = now,
        ),
        CollectionEntity(
            id = SMART_UNSORTED,
            name = "Unsorted Items",
            description = "Items needing a category",
            iconKey = "unsorted",
            colorKey = "neutral",
            isSystem = true,
            isSmart = true,
            smartRuleJson = json.encodeToString(SmartRule(unsortedOnly = true)),
            sortOrder = 16,
            createdAt = now,
        ),
    )
}
