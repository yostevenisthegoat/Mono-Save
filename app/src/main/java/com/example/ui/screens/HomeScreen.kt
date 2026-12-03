package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Bookmarks
import androidx.compose.material.icons.filled.CollectionsBookmark
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.PlayCircleFilled
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.domain.model.BuiltInCollections
import com.example.domain.model.CollectionInfo
import com.example.domain.model.HomeSection
import com.example.domain.model.ItemType
import com.example.domain.model.SavedItem
import com.example.ui.MonoSaveUiState
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.Formatters
import com.example.ui.components.ItemThumbnail
import com.example.ui.components.MonoBrandMark
import com.example.ui.components.OverlaySavedItemCard
import com.example.ui.components.SavedItemGridCard
import com.example.ui.components.SavedItemRowCard
import com.example.ui.components.WeeklyActivityBarChart
import com.example.ui.components.resolveCollectionVisual
import com.example.ui.theme.MonoTheme
import com.example.ui.theme.TintAmber
import com.example.ui.theme.TintBlue
import com.example.ui.theme.TintCoral
import com.example.ui.theme.TintCyan
import com.example.ui.theme.TintEmerald
import com.example.ui.theme.TintViolet

@Composable
fun HomeScreen(
    uiState: MonoSaveUiState,
    onOpenQuickSave: () -> Unit,
    onOpenSearch: (String) -> Unit,
    onOpenItem: (String) -> Unit,
    onOpenCollection: (String) -> Unit,
    onOpenCollectionsTab: () -> Unit,
    onOpenScreenshotsTab: () -> Unit,
    onOpenStatistics: () -> Unit,
    onCreateCollectionClick: () -> Unit,
    onPickScreenshots: () -> Unit,
    onToggleFavorite: (String) -> Unit,
    onToggleArchive: (String) -> Unit,
    onDeleteItem: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MonoTheme.colors
    val visibleSections = uiState.prefs.visibleHomeSections
    val activeItems = uiState.items.filter { !it.isArchived }
    val recentSaved = activeItems.take(8)
    val recentViewed = activeItems.filter { it.lastViewedAt != null && !it.isLockedRedacted }
        .sortedByDescending { it.lastViewedAt }
        .take(5)
    val favoriteItems = activeItems.filter { it.isFavorite }.take(6)
    val pinnedItems = activeItems.filter { it.isPinned }.take(6)

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(colors.background),
    ) {
        val isWide = maxWidth >= 840.dp

        if (isWide) {
            // Tablet Layout (matches Image 1)
            Column(modifier = Modifier.fillMaxSize()) {
                TabletHeroTopSection(
                    onOpenSearch = { onOpenSearch("") },
                    onOpenQuickSave = onOpenQuickSave,
                    onOpenStatistics = onOpenStatistics,
                )

                Row(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp),
                    horizontalArrangement = Arrangement.spacedBy(20.dp),
                ) {
                    LazyColumn(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight(),
                        contentPadding = PaddingValues(bottom = 24.dp),
                        verticalArrangement = Arrangement.spacedBy(20.dp),
                    ) {
                        if (HomeSection.STATS_STRIP.key in visibleSections) {
                            item {
                                QuickStatStrip(
                                    uiState = uiState,
                                    onOpenCollectionsTab = onOpenCollectionsTab,
                                    onOpenScreenshotsTab = onOpenScreenshotsTab,
                                    onOpenCollection = onOpenCollection,
                                )
                            }
                        }

                        if (HomeSection.RECENTLY_SAVED.key in visibleSections) {
                            item {
                                RecentlySavedSection(
                                    items = recentSaved,
                                    useOverlayCards = false,
                                    onSeeAll = { onOpenSearch("") },
                                    onOpenItem = onOpenItem,
                                    onOpenQuickSave = onOpenQuickSave,
                                    onPickScreenshots = onPickScreenshots,
                                    onToggleFavorite = onToggleFavorite,
                                    onToggleArchive = onToggleArchive,
                                    onDeleteItem = onDeleteItem,
                                )
                            }
                        }

                        if (HomeSection.COLLECTIONS.key in visibleSections) {
                            item {
                                TabletCollectionsRowSection(
                                    collections = uiState.collections.filter { !it.isSmart }.take(6),
                                    onSeeAll = onOpenCollectionsTab,
                                    onOpenCollection = onOpenCollection,
                                    onCreateCollectionClick = onCreateCollectionClick,
                                )
                            }
                        }

                        if (HomeSection.FAVORITES.key in visibleSections && (pinnedItems.isNotEmpty() || favoriteItems.isNotEmpty())) {
                            item {
                                val list = (pinnedItems + favoriteItems).distinctBy { it.id }.take(6)
                                PinnedFavoritesSection(
                                    items = list,
                                    onOpenItem = onOpenItem,
                                    onToggleFavorite = onToggleFavorite,
                                    onToggleArchive = onToggleArchive,
                                    onDeleteItem = onDeleteItem,
                                )
                            }
                        }
                    }

                    // Right Pane: Library Statistics & Recent Activity
                    Column(
                        modifier = Modifier
                            .width(296.dp)
                            .fillMaxHeight()
                            .verticalScroll(rememberScrollState())
                            .padding(bottom = 24.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp),
                    ) {
                        TabletStatisticsPane(
                            uiState = uiState,
                            onViewAll = onOpenStatistics,
                        )

                        RecentActivityPane(
                            items = recentSaved.take(4),
                            onSeeAll = { onOpenSearch("") },
                            onOpenItem = onOpenItem,
                        )
                    }
                }
            }
        } else {
            // Mobile Layout (matches Image 2 Screen 1)
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(18.dp),
            ) {
                item {
                    MobileHeroHeader(
                        onOpenSearch = { onOpenSearch("") },
                        onOpenQuickSave = onOpenQuickSave,
                        onOpenStatistics = onOpenStatistics,
                    )
                }

                if (HomeSection.RECENTLY_SAVED.key in visibleSections) {
                    item {
                        Box(modifier = Modifier.padding(horizontal = 16.dp)) {
                            RecentlySavedSection(
                                items = recentSaved,
                                useOverlayCards = true,
                                onSeeAll = { onOpenSearch("") },
                                onOpenItem = onOpenItem,
                                onOpenQuickSave = onOpenQuickSave,
                                onPickScreenshots = onPickScreenshots,
                                onToggleFavorite = onToggleFavorite,
                                onToggleArchive = onToggleArchive,
                                onDeleteItem = onDeleteItem,
                            )
                        }
                    }
                }

                if (HomeSection.COLLECTIONS.key in visibleSections) {
                    item {
                        Box(modifier = Modifier.padding(horizontal = 16.dp)) {
                            YourCollectionsCompactGrid(
                                collections = uiState.collections.filter { !it.isSmart },
                                onSeeAll = onOpenCollectionsTab,
                                onOpenCollection = onOpenCollection,
                            )
                        }
                    }
                }

                if (HomeSection.STATS_STRIP.key in visibleSections && activeItems.isNotEmpty()) {
                    item {
                        Box(modifier = Modifier.padding(horizontal = 16.dp)) {
                            QuickStatStrip(
                                uiState = uiState,
                                onOpenCollectionsTab = onOpenCollectionsTab,
                                onOpenScreenshotsTab = onOpenScreenshotsTab,
                                onOpenCollection = onOpenCollection,
                            )
                        }
                    }
                }

                if (HomeSection.QUICK_ACCESS.key in visibleSections && activeItems.isNotEmpty()) {
                    item {
                        Box(modifier = Modifier.padding(horizontal = 16.dp)) {
                            QuickAccessRow(
                                collections = uiState.collections,
                                onOpenCollection = onOpenCollection,
                                onOpenScreenshots = onOpenScreenshotsTab,
                            )
                        }
                    }
                }

                if (HomeSection.SUGGESTED_CATEGORIES.key in visibleSections &&
                    uiState.stats != null && uiState.stats.topCategories.isNotEmpty()
                ) {
                    item {
                        Column(modifier = Modifier.padding(horizontal = 16.dp)) {
                            Text(
                                text = "Suggested Categories",
                                style = MaterialTheme.typography.titleMedium,
                                color = colors.primaryText,
                            )
                            Spacer(Modifier.height(10.dp))
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                items(uiState.stats.topCategories) { cat ->
                                    Surface(
                                        onClick = { onOpenSearch(cat.category) },
                                        shape = RoundedCornerShape(14.dp),
                                        color = colors.primarySurface,
                                        border = BorderStroke(1.dp, colors.border),
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            Text(cat.category, style = MaterialTheme.typography.labelLarge, color = colors.primaryText)
                                            Spacer(Modifier.width(6.dp))
                                            Text("${cat.count}", style = MaterialTheme.typography.labelMedium, color = colors.accent)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                if (HomeSection.RECENTLY_VIEWED.key in visibleSections && recentViewed.isNotEmpty()) {
                    item {
                        Column(
                            modifier = Modifier.padding(horizontal = 16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Text(
                                text = "Recently Viewed",
                                style = MaterialTheme.typography.titleMedium,
                                color = colors.primaryText,
                            )
                            recentViewed.forEach { item ->
                                SavedItemRowCard(
                                    item = item,
                                    compact = true,
                                    onClick = { onOpenItem(item.id) },
                                    onToggleFavorite = { onToggleFavorite(item.id) },
                                    onToggleArchive = { onToggleArchive(item.id) },
                                    onDelete = { onDeleteItem(item.id) },
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MobileHeroHeader(
    onOpenSearch: () -> Unit,
    onOpenQuickSave: () -> Unit,
    onOpenStatistics: () -> Unit,
) {
    val colors = MonoTheme.colors

    Box(modifier = Modifier.fillMaxWidth()) {
        if (colors.isDark) {
            Image(
                painter = painterResource(id = R.drawable.img_hero_wave),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .matchParentSize()
                    .alpha(0.75f),
            )
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .background(
                        Brush.verticalGradient(
                            0.0f to colors.background.copy(alpha = 0.25f),
                            0.65f to colors.background.copy(alpha = 0.78f),
                            1.0f to colors.background,
                        ),
                    ),
            )
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                MonoBrandMark(size = 30.dp)
                Spacer(Modifier.width(10.dp))
                Text(
                    text = "Mono Save",
                    style = MaterialTheme.typography.titleLarge,
                    color = colors.primaryText,
                    modifier = Modifier.weight(1f),
                )
                IconButton(onClick = onOpenSearch) {
                    Icon(Icons.Filled.Search, contentDescription = "Search", tint = colors.primaryText)
                }
                Surface(
                    onClick = onOpenStatistics,
                    shape = CircleShape,
                    color = colors.accentContainer,
                    border = BorderStroke(1.dp, colors.accent.copy(alpha = 0.5f)),
                    modifier = Modifier.size(34.dp).testTag("home_stats_button"),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(Icons.Filled.BarChart, contentDescription = "Library Statistics", tint = colors.accent, modifier = Modifier.size(18.dp))
                    }
                }
            }

            Spacer(Modifier.height(14.dp))
            Text(
                text = "Save anything.\nFind everything.",
                style = MaterialTheme.typography.displaySmall,
                color = colors.primaryText,
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = "Your personal digital library",
                style = MaterialTheme.typography.bodyMedium,
                color = colors.secondaryText,
            )
            Spacer(Modifier.height(16.dp))

            SearchBarPill(onClick = onOpenSearch)

            Spacer(Modifier.height(12.dp))
            Button(
                onClick = onOpenQuickSave,
                shape = RoundedCornerShape(50),
                colors = ButtonDefaults.buttonColors(
                    containerColor = colors.accent,
                    contentColor = colors.onAccent,
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("quick_save_button"),
            ) {
                Icon(Icons.Filled.Bolt, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Quick Save", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun TabletHeroTopSection(
    onOpenSearch: () -> Unit,
    onOpenQuickSave: () -> Unit,
    onOpenStatistics: () -> Unit,
) {
    val colors = MonoTheme.colors
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 16.dp),
    ) {
        if (colors.isDark) {
            Image(
                painter = painterResource(id = R.drawable.img_hero_wave),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .matchParentSize()
                    .alpha(0.7f),
            )
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .background(
                        Brush.verticalGradient(
                            0.0f to Color.Transparent,
                            0.75f to colors.background.copy(alpha = 0.85f),
                            1.0f to colors.background,
                        ),
                    ),
            )
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 14.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Top,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Save anything.\nFind everything.",
                        style = MaterialTheme.typography.displaySmall,
                        color = colors.primaryText,
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "Your personal digital library",
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.secondaryText,
                    )
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    IconButton(onClick = onOpenSearch) {
                        Icon(Icons.Filled.Search, contentDescription = "Search", tint = colors.primaryText)
                    }
                    IconButton(onClick = onOpenStatistics) {
                        Icon(Icons.Filled.Notifications, contentDescription = "Reminders & Stats", tint = colors.primaryText)
                    }
                    Surface(
                        onClick = onOpenStatistics,
                        shape = CircleShape,
                        color = colors.accentContainer,
                        border = BorderStroke(1.dp, colors.accent.copy(alpha = 0.4f)),
                        modifier = Modifier.size(36.dp).testTag("home_stats_button"),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(Icons.Filled.BarChart, contentDescription = "Statistics", tint = colors.accent, modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }

            Spacer(Modifier.height(16.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(20.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(modifier = Modifier.weight(1f)) {
                    SearchBarPill(onClick = onOpenSearch)
                }
                Button(
                    onClick = onOpenQuickSave,
                    shape = RoundedCornerShape(50),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.accent,
                        contentColor = colors.onAccent,
                    ),
                    modifier = Modifier
                        .width(296.dp)
                        .height(50.dp)
                        .testTag("quick_save_button"),
                ) {
                    Icon(Icons.Filled.Bolt, null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Quick Save", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
private fun SearchBarPill(onClick: () -> Unit) {
    val colors = MonoTheme.colors
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(50),
        color = colors.primarySurface.copy(alpha = 0.92f),
        border = BorderStroke(1.dp, colors.border),
        modifier = Modifier
            .fillMaxWidth()
            .height(50.dp)
            .testTag("home_search_bar"),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = Icons.Filled.Search,
                contentDescription = null,
                tint = colors.secondaryText,
                modifier = Modifier.size(20.dp),
            )
            Spacer(Modifier.width(10.dp))
            Text(
                text = "Search your library...",
                style = MaterialTheme.typography.bodyLarge,
                color = colors.secondaryText,
                modifier = Modifier.weight(1f),
            )
            Icon(
                imageVector = Icons.Filled.Tune,
                contentDescription = "Search filters",
                tint = colors.secondaryText,
                modifier = Modifier.size(20.dp),
            )
        }
    }
}

@Composable
private fun QuickStatStrip(
    uiState: MonoSaveUiState,
    onOpenCollectionsTab: () -> Unit,
    onOpenScreenshotsTab: () -> Unit,
    onOpenCollection: (String) -> Unit,
) {
    val stats = uiState.stats
    val items = listOf(
        Triple(Icons.Filled.Link, "Links", stats?.totalLinks ?: 0) to TintCyan,
        Triple(Icons.Filled.Image, "Screenshots", stats?.totalScreenshots ?: 0) to TintViolet,
        Triple(Icons.Filled.Videocam, "Recordings", stats?.totalRecordings ?: 0) to MonoTheme.colors.accent,
        Triple(Icons.Filled.GridView, "Collections", stats?.totalCollections ?: 0) to MonoTheme.colors.accent,
        Triple(Icons.Filled.Star, "Favorites", stats?.totalFavorites ?: 0) to TintAmber,
        Triple(Icons.Filled.Schedule, "Reminders", stats?.activeReminders ?: 0) to TintBlue,
    )

    LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        items(items) { (info, tint) ->
            val (icon, label, count) = info
            Surface(
                onClick = {
                    when (label) {
                        "Screenshots", "Recordings" -> onOpenScreenshotsTab()
                        "Collections" -> onOpenCollectionsTab()
                        "Favorites" -> onOpenCollection(BuiltInCollections.FAVORITES)
                        else -> onOpenCollectionsTab()
                    }
                },
                shape = RoundedCornerShape(16.dp),
                color = MonoTheme.colors.primarySurface,
                border = BorderStroke(1.dp, MonoTheme.colors.border),
                modifier = Modifier.width(106.dp),
            ) {
                Column(
                    modifier = Modifier.padding(vertical = 12.dp, horizontal = 10.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Icon(icon, null, tint = tint, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.height(6.dp))
                    Text(label, style = MaterialTheme.typography.labelSmall, color = MonoTheme.colors.secondaryText)
                    Spacer(Modifier.height(2.dp))
                    Text("$count", style = MaterialTheme.typography.titleMedium, color = MonoTheme.colors.primaryText)
                }
            }
        }
    }
}

@Composable
private fun RecentlySavedSection(
    items: List<SavedItem>,
    useOverlayCards: Boolean,
    onSeeAll: () -> Unit,
    onOpenItem: (String) -> Unit,
    onOpenQuickSave: () -> Unit,
    onPickScreenshots: () -> Unit,
    onToggleFavorite: (String) -> Unit,
    onToggleArchive: (String) -> Unit,
    onDeleteItem: (String) -> Unit,
) {
    val colors = MonoTheme.colors
    Column {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "Recently Saved",
                style = MaterialTheme.typography.titleLarge,
                color = colors.primaryText,
                modifier = Modifier.weight(1f),
            )
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .clickable(onClick = onSeeAll)
                    .padding(horizontal = 6.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("See all", style = MaterialTheme.typography.labelLarge, color = colors.secondaryText)
                Spacer(Modifier.width(2.dp))
                Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, null, tint = colors.secondaryText, modifier = Modifier.size(18.dp))
            }
        }
        Spacer(Modifier.height(10.dp))

        if (items.isEmpty()) {
            EmptyStateCard(
                icon = Icons.Filled.Bookmarks,
                title = "Your library is ready",
                subtitle = "Save links from TikTok, YouTube, Reddit, or scan your device screenshots.",
                actionLabel = "Quick Save a Link",
                onAction = onOpenQuickSave,
            )
            Spacer(Modifier.height(10.dp))
            OutlinedButton(
                onClick = onPickScreenshots,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth().height(48.dp),
            ) {
                Icon(Icons.Filled.Image, null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("Import Screenshots or Recordings")
            }
        } else {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                items(items, key = { it.id }) { item ->
                    if (useOverlayCards) {
                        OverlaySavedItemCard(
                            item = item,
                            onClick = { onOpenItem(item.id) },
                            onToggleFavorite = { onToggleFavorite(item.id) },
                            modifier = Modifier.width(158.dp).height(164.dp),
                        )
                    } else {
                        SavedItemGridCard(
                            item = item,
                            onClick = { onOpenItem(item.id) },
                            onToggleFavorite = { onToggleFavorite(item.id) },
                            onToggleArchive = { onToggleArchive(item.id) },
                            onDelete = { onDeleteItem(item.id) },
                            modifier = Modifier.width(196.dp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun YourCollectionsCompactGrid(
    collections: List<CollectionInfo>,
    onSeeAll: () -> Unit,
    onOpenCollection: (String) -> Unit,
) {
    val colors = MonoTheme.colors
    val featured = listOfNotNull(
        collections.find { it.id == BuiltInCollections.FAVORITES },
        collections.find { it.id == BuiltInCollections.READ_LATER },
        collections.find { it.id == BuiltInCollections.WATCH_LATER },
    ).ifEmpty { collections.take(3) }

    Column {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "Your Collections",
                style = MaterialTheme.typography.titleLarge,
                color = colors.primaryText,
                modifier = Modifier.weight(1f),
            )
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .clickable(onClick = onSeeAll)
                    .padding(horizontal = 6.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("See all", style = MaterialTheme.typography.labelLarge, color = colors.secondaryText)
                Spacer(Modifier.width(2.dp))
                Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, null, tint = colors.secondaryText, modifier = Modifier.size(18.dp))
            }
        }
        Spacer(Modifier.height(10.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            featured.take(3).forEach { col ->
                val (icon, tint) = when (col.id) {
                    BuiltInCollections.FAVORITES -> Icons.Filled.Favorite to TintCoral
                    BuiltInCollections.READ_LATER -> Icons.Filled.CollectionsBookmark to TintCyan
                    BuiltInCollections.WATCH_LATER -> Icons.Filled.Folder to TintViolet
                    else -> resolveCollectionVisual(col.iconKey, col.colorKey)
                }
                Surface(
                    onClick = { onOpenCollection(col.id) },
                    shape = RoundedCornerShape(16.dp),
                    color = colors.primarySurface,
                    border = BorderStroke(1.dp, colors.border),
                    modifier = Modifier.weight(1f),
                ) {
                    Column(
                        modifier = Modifier.padding(vertical = 14.dp, horizontal = 8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Icon(icon, null, tint = tint, modifier = Modifier.size(24.dp))
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = col.name,
                            style = MaterialTheme.typography.labelLarge,
                            color = colors.primaryText,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = "${col.itemCount}",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.secondaryText,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun TabletCollectionsRowSection(
    collections: List<CollectionInfo>,
    onSeeAll: () -> Unit,
    onOpenCollection: (String) -> Unit,
    onCreateCollectionClick: () -> Unit,
) {
    val colors = MonoTheme.colors
    Column {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text("Your Collections", style = MaterialTheme.typography.titleLarge, color = colors.primaryText, modifier = Modifier.weight(1f))
            Row(
                modifier = Modifier.clickable(onClick = onSeeAll).padding(4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("See all", style = MaterialTheme.typography.labelLarge, color = colors.secondaryText)
                Spacer(Modifier.width(4.dp))
                Icon(Icons.AutoMirrored.Filled.ArrowForward, null, tint = colors.secondaryText, modifier = Modifier.size(16.dp))
            }
        }
        Spacer(Modifier.height(10.dp))
        LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            items(collections, key = { it.id }) { col ->
                val (icon, tint) = resolveCollectionVisual(col.iconKey, col.colorKey)
                Surface(
                    onClick = { onOpenCollection(col.id) },
                    shape = RoundedCornerShape(16.dp),
                    color = colors.primarySurface,
                    border = BorderStroke(1.dp, colors.border),
                    modifier = Modifier.width(134.dp),
                ) {
                    Column {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(54.dp)
                                .background(
                                    Brush.linearGradient(
                                        listOf(tint.copy(alpha = 0.28f), colors.elevatedSurface),
                                    ),
                                ),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(icon, null, tint = tint.copy(alpha = 0.7f), modifier = Modifier.size(26.dp))
                        }
                        Row(
                            modifier = Modifier.padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(icon, null, tint = tint, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(col.name, style = MaterialTheme.typography.labelLarge, color = colors.primaryText, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text("${col.itemCount}", style = MaterialTheme.typography.labelSmall, color = colors.secondaryText)
                            }
                        }
                    }
                }
            }
            item {
                Surface(
                    onClick = onCreateCollectionClick,
                    shape = RoundedCornerShape(16.dp),
                    color = colors.primarySurface,
                    border = BorderStroke(1.dp, colors.border),
                    modifier = Modifier.width(134.dp).height(106.dp),
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                    ) {
                        Icon(Icons.Filled.Add, null, tint = colors.primaryText, modifier = Modifier.size(26.dp))
                        Spacer(Modifier.height(6.dp))
                        Text("New Collection", style = MaterialTheme.typography.labelMedium, color = colors.secondaryText)
                    }
                }
            }
        }
    }
}

@Composable
private fun QuickAccessRow(
    collections: List<CollectionInfo>,
    onOpenCollection: (String) -> Unit,
    onOpenScreenshots: () -> Unit,
) {
    val readCount = collections.find { it.id == BuiltInCollections.READ_LATER }?.itemCount ?: 0
    val watchCount = collections.find { it.id == BuiltInCollections.WATCH_LATER }?.itemCount ?: 0
    val shotCount = collections.find { it.id == BuiltInCollections.SCREENSHOTS }?.itemCount ?: 0

    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        QuickAccessTile(
            title = "Read Later",
            count = readCount,
            icon = Icons.Filled.CollectionsBookmark,
            tint = TintEmerald,
            onClick = { onOpenCollection(BuiltInCollections.READ_LATER) },
            modifier = Modifier.weight(1f),
        )
        QuickAccessTile(
            title = "Watch Later",
            count = watchCount,
            icon = Icons.Filled.PlayCircleFilled,
            tint = TintCoral,
            onClick = { onOpenCollection(BuiltInCollections.WATCH_LATER) },
            modifier = Modifier.weight(1f),
        )
        QuickAccessTile(
            title = "Screenshots",
            count = shotCount,
            icon = Icons.Filled.Image,
            tint = TintViolet,
            onClick = onOpenScreenshots,
            modifier = Modifier.weight(1f),
        )
    }
}

@Composable
private fun QuickAccessTile(
    title: String,
    count: Int,
    icon: ImageVector,
    tint: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MonoTheme.colors
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        color = colors.primarySurface,
        border = BorderStroke(1.dp, colors.border),
        modifier = modifier,
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Icon(icon, null, tint = tint, modifier = Modifier.size(20.dp))
            Spacer(Modifier.height(6.dp))
            Text(title, style = MaterialTheme.typography.labelMedium, color = colors.primaryText, maxLines = 1)
            Text("$count saved", style = MaterialTheme.typography.bodySmall, color = colors.secondaryText)
        }
    }
}

@Composable
private fun PinnedFavoritesSection(
    items: List<SavedItem>,
    onOpenItem: (String) -> Unit,
    onToggleFavorite: (String) -> Unit,
    onToggleArchive: (String) -> Unit,
    onDeleteItem: (String) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("Pinned & Favorites", style = MaterialTheme.typography.titleLarge, color = MonoTheme.colors.primaryText)
        items.forEach { item ->
            SavedItemRowCard(
                item = item,
                compact = true,
                onClick = { onOpenItem(item.id) },
                onToggleFavorite = { onToggleFavorite(item.id) },
                onToggleArchive = { onToggleArchive(item.id) },
                onDelete = { onDeleteItem(item.id) },
            )
        }
    }
}

@Composable
private fun TabletStatisticsPane(
    uiState: MonoSaveUiState,
    onViewAll: () -> Unit,
) {
    val colors = MonoTheme.colors
    val stats = uiState.stats
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = colors.primarySurface,
        border = BorderStroke(1.dp, colors.border),
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                Icon(Icons.Filled.BarChart, null, tint = colors.accent, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(8.dp))
                Text("Library Statistics", style = MaterialTheme.typography.titleMedium, color = colors.primaryText, modifier = Modifier.weight(1f))
                Text(
                    text = "View all →",
                    style = MaterialTheme.typography.labelMedium,
                    color = colors.accent,
                    modifier = Modifier.clickable(onClick = onViewAll),
                )
            }
            Spacer(Modifier.height(14.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                StatCounterColumn("Links", stats?.totalLinks ?: 0)
                StatCounterColumn("Screenshots", stats?.totalScreenshots ?: 0)
                StatCounterColumn("Recordings", stats?.totalRecordings ?: 0)
            }
            Spacer(Modifier.height(14.dp))
            WeeklyActivityBarChart(
                activity = stats?.dailyActivity.orEmpty(),
                chartHeight = 90.dp,
            )
        }
    }
}

@Composable
private fun StatCounterColumn(label: String, count: Int) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text("$count", style = MaterialTheme.typography.titleLarge, color = MonoTheme.colors.primaryText)
        Text(label, style = MaterialTheme.typography.labelSmall, color = MonoTheme.colors.secondaryText)
    }
}

@Composable
private fun RecentActivityPane(
    items: List<SavedItem>,
    onSeeAll: () -> Unit,
    onOpenItem: (String) -> Unit,
) {
    val colors = MonoTheme.colors
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = colors.primarySurface,
        border = BorderStroke(1.dp, colors.border),
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                Text("Recent Activity", style = MaterialTheme.typography.titleMedium, color = colors.primaryText, modifier = Modifier.weight(1f))
                Text("See all →", style = MaterialTheme.typography.labelMedium, color = colors.accent, modifier = Modifier.clickable(onClick = onSeeAll))
            }
            Spacer(Modifier.height(12.dp))
            if (items.isEmpty()) {
                Text("No saved activity yet.", style = MaterialTheme.typography.bodySmall, color = colors.secondaryText)
            } else {
                items.forEach { item ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { onOpenItem(item.id) }
                            .padding(vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        ItemThumbnail(item = item, modifier = Modifier.size(40.dp), cornerRadius = 8.dp)
                        Spacer(Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = when (item.itemType) {
                                    ItemType.LINK -> "Saved link"
                                    ItemType.SCREENSHOT -> "Added screenshot"
                                    ItemType.SCREEN_RECORDING -> "Added recording"
                                },
                                style = MaterialTheme.typography.labelMedium,
                                color = colors.primaryText,
                            )
                            Text(
                                text = "${item.title} • ${Formatters.relativeTime(item.createdAt)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.secondaryText,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }
        }
    }
}
