package com.example.domain.model

import kotlinx.serialization.Serializable

@Serializable
enum class ItemType {
    LINK,
    SCREENSHOT,
    SCREEN_RECORDING,
}

@Serializable
enum class PlatformType(val displayName: String) {
    TIKTOK("TikTok"),
    INSTAGRAM("Instagram"),
    YOUTUBE("YouTube"),
    FACEBOOK("Facebook"),
    REDDIT("Reddit"),
    X("X"),
    PINTEREST("Pinterest"),
    WEBSITE("Website"),
    DEVICE("Device"),
}

@Serializable
enum class AvailabilityStatus(val label: String) {
    AVAILABLE("Available"),
    UNAVAILABLE("Unavailable"),
    NOT_CHECKED("Not Checked"),
    NETWORK_ERROR("Network Error"),
}

@Serializable
enum class QuickSaveMode(val label: String, val subtitle: String) {
    INBOX_IMMEDIATE("Save to Inbox", "One-tap instant save to Inbox"),
    COLLECTION_PICKER("Choose Collection", "Pick destination folder when saving"),
    DETAIL_EDITOR("Open Editor", "Review title, notes, and tags before saving"),
}

@Serializable
enum class LibraryViewMode(val label: String) {
    GRID("Grid"),
    LIST("List"),
    COMPACT("Compact"),
}

@Serializable
enum class HomeSection(val key: String, val title: String) {
    STATS_STRIP("stats_strip", "Library Quick Stats"),
    RECENTLY_SAVED("recently_saved", "Recently Saved"),
    FAVORITES("favorites", "Favorite Content"),
    COLLECTIONS("collections", "Your Collections"),
    QUICK_ACCESS("quick_access", "Read & Watch Later"),
    SUGGESTED_CATEGORIES("suggested_categories", "Suggested Categories"),
    RECENTLY_VIEWED("recently_viewed", "Recently Viewed"),
}

@Serializable
data class SmartRule(
    val itemType: ItemType? = null,
    val platform: PlatformType? = null,
    val category: String? = null,
    val favoritesOnly: Boolean = false,
    val unsortedOnly: Boolean = false,
    val recentDays: Int? = null,
    val recentlyViewedOnly: Boolean = false,
    val keyword: String? = null,
)
