package com.example.ui.navigation

import kotlinx.serialization.Serializable

@Serializable
object HomeRoute

@Serializable
object CollectionsRoute

@Serializable
data class CollectionDetailRoute(val collectionId: String)

@Serializable
object TimelineRoute

@Serializable
object ScreenshotsRoute

@Serializable
object SettingsRoute

@Serializable
data class SearchRoute(val initialQuery: String = "")

@Serializable
data class ItemDetailRoute(val itemId: String)

@Serializable
object StatisticsRoute

@Serializable
data class SettingsDetailRoute(val sectionKey: String)

enum class TopDestination(
    val label: String,
    val testTag: String,
) {
    HOME("Home", "nav_home"),
    COLLECTIONS("Collections", "nav_collections"),
    TIMELINE("Timeline", "nav_timeline"),
    SCREENSHOTS("Screenshots", "nav_screenshots"),
    SETTINGS("Settings", "nav_settings"),
}
