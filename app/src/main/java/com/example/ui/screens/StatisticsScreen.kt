package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.domain.model.CategoryBreakdown
import com.example.domain.model.ItemType
import com.example.domain.model.PlatformBreakdown
import com.example.ui.MonoSaveUiState
import com.example.ui.components.Formatters
import com.example.ui.components.WeeklyActivityBarChart
import com.example.ui.components.resolveCollectionVisual
import com.example.ui.components.resolvePlatformVisual
import com.example.ui.theme.MonoTheme
import com.example.ui.theme.TintAmber
import com.example.ui.theme.TintBlue
import com.example.ui.theme.TintCyan
import com.example.ui.theme.TintViolet
import java.util.concurrent.TimeUnit
import kotlin.math.roundToInt

@Composable
fun StatisticsScreen(
    uiState: MonoSaveUiState,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MonoTheme.colors
    val stats = uiState.stats
    var timeframe by remember { mutableStateOf("This Month") }
    var menuOpen by remember { mutableStateOf(false) }
    var showAllCategories by remember { mutableStateOf(false) }

    val scopedItems = remember(uiState.items, timeframe) {
        val now = System.currentTimeMillis()
        val cutoff = when (timeframe) {
            "This Week" -> now - TimeUnit.DAYS.toMillis(7)
            "This Month" -> now - TimeUnit.DAYS.toMillis(30)
            else -> 0L
        }
        uiState.items.filter { it.createdAt >= cutoff }
    }

    val linkCount = remember(scopedItems) { scopedItems.count { it.itemType == ItemType.LINK && !it.isArchived } }
    val screenshotCount = remember(scopedItems) { scopedItems.count { it.itemType == ItemType.SCREENSHOT && !it.isArchived } }
    val recordingCount = remember(scopedItems) { scopedItems.count { it.itemType == ItemType.SCREEN_RECORDING && !it.isArchived } }
    val favoriteCount = remember(scopedItems) { scopedItems.count { it.isFavorite && !it.isArchived } }
    val archivedCount = remember(scopedItems) { scopedItems.count { it.isArchived } }
    val collectionCount = uiState.collections.size

    val scopedCategories = remember(scopedItems) {
        val active = scopedItems.filter { !it.isArchived }
        val total = active.size.coerceAtLeast(1)
        active.groupBy { it.category }
            .map { (cat, list) ->
                CategoryBreakdown(
                    category = cat,
                    count = list.size,
                    percentage = ((list.size.toFloat() / total) * 100f).roundToInt(),
                )
            }
            .sortedByDescending { it.count }
    }

    val scopedPlatforms = remember(scopedItems) {
        scopedItems
            .filter { !it.isArchived && it.itemType == ItemType.LINK }
            .groupBy { it.platform }
            .map { (plat, list) -> PlatformBreakdown(plat, list.size) }
            .sortedByDescending { it.count }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(colors.background),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = colors.primaryText)
            }
            Icon(Icons.Filled.BarChart, null, tint = colors.accent, modifier = Modifier.size(22.dp))
            Spacer(Modifier.width(8.dp))
            Text("Statistics", style = MaterialTheme.typography.headlineSmall, color = colors.primaryText, modifier = Modifier.weight(1f))
            Box {
                Surface(
                    onClick = { menuOpen = true },
                    shape = RoundedCornerShape(50),
                    color = colors.secondarySurface,
                    border = BorderStroke(1.dp, colors.border),
                ) {
                    Text(
                        text = "$timeframe ▾",
                        style = MaterialTheme.typography.labelLarge,
                        color = colors.primaryText,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                    )
                }
                DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                    listOf("This Week", "This Month", "All Time").forEach { option ->
                        DropdownMenuItem(text = { Text(option) }, onClick = { timeframe = option; menuOpen = false })
                    }
                }
            }
        }

        LazyColumn(
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            // 2x2 Metric Grid matching Image 2 Screen 7
            item {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    StatMetricCard(
                        icon = Icons.Filled.Link,
                        tint = TintBlue,
                        value = "$linkCount",
                        label = "Saved Links",
                        modifier = Modifier.weight(1f),
                    )
                    StatMetricCard(
                        icon = Icons.Filled.Image,
                        tint = TintCyan,
                        value = "$screenshotCount",
                        label = "Screenshots",
                        modifier = Modifier.weight(1f),
                    )
                }
            }
            item {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    StatMetricCard(
                        icon = Icons.Filled.Folder,
                        tint = TintViolet,
                        value = "$collectionCount",
                        label = "Collections",
                        modifier = Modifier.weight(1f),
                    )
                    StatMetricCard(
                        icon = Icons.Filled.Star,
                        tint = TintAmber,
                        value = "$favoriteCount",
                        label = "Favorites",
                        modifier = Modifier.weight(1f),
                    )
                }
            }

            // Saving Activity Weekly Chart
            item {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = colors.primarySurface,
                    border = BorderStroke(1.dp, colors.border),
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text("Saving Activity", style = MaterialTheme.typography.titleMedium, color = colors.primaryText)
                        Spacer(Modifier.height(14.dp))
                        WeeklyActivityBarChart(
                            activity = stats?.dailyActivity.orEmpty(),
                            chartHeight = 130.dp,
                        )
                    }
                }
            }

            // Top Categories 4-tile row matching Image 2 Screen 7
            if (scopedCategories.isNotEmpty()) {
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = "Top Categories",
                                style = MaterialTheme.typography.titleMedium,
                                color = colors.primaryText,
                                modifier = Modifier.weight(1f),
                            )
                            if (scopedCategories.size > 4) {
                                Row(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .clickable { showAllCategories = !showAllCategories }
                                        .padding(horizontal = 6.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(
                                        text = if (showAllCategories) "Less" else "See all",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = colors.secondaryText,
                                    )
                                    Spacer(Modifier.width(2.dp))
                                    Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, null, tint = colors.secondaryText, modifier = Modifier.size(18.dp))
                                }
                            }
                        }

                        val displayed = if (showAllCategories) scopedCategories else scopedCategories.take(4)
                        displayed.chunked(4).forEach { chunk ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                chunk.forEach { cat ->
                                    val (iconKey, colorKey) = when (cat.category) {
                                        "Technology" -> "tech" to "violet"
                                        "Food" -> "food" to "amber"
                                        "Travel", "Maps" -> "travel" to "blue"
                                        "Memes" -> "memes" to "coral"
                                        "Gaming" -> "gaming" to "blue"
                                        else -> "unsorted" to "lavender"
                                    }
                                    val (ic, tint) = resolveCollectionVisual(iconKey, colorKey)
                                    Surface(
                                        shape = RoundedCornerShape(16.dp),
                                        color = colors.primarySurface,
                                        border = BorderStroke(1.dp, colors.border),
                                        modifier = Modifier.weight(1f),
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(vertical = 12.dp, horizontal = 6.dp),
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                        ) {
                                            Icon(ic, null, tint = tint, modifier = Modifier.size(22.dp))
                                            Spacer(Modifier.height(6.dp))
                                            Text(
                                                text = cat.category,
                                                style = MaterialTheme.typography.labelMedium,
                                                color = colors.primaryText,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                            Text(
                                                text = "${cat.percentage}%",
                                                style = MaterialTheme.typography.labelLarge,
                                                fontWeight = FontWeight.SemiBold,
                                                color = colors.accent,
                                            )
                                        }
                                    }
                                }
                                repeat(4 - chunk.size) {
                                    Spacer(Modifier.weight(1f))
                                }
                            }
                        }
                    }
                }
            }

            // Secondary Counters + Real Storage Usage
            item {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = colors.primarySurface,
                    border = BorderStroke(1.dp, colors.border),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column {
                            Text("$recordingCount", style = MaterialTheme.typography.titleMedium, color = colors.primaryText)
                            Text("Recordings", style = MaterialTheme.typography.bodySmall, color = colors.secondaryText)
                        }
                        Column {
                            Text("$archivedCount", style = MaterialTheme.typography.titleMedium, color = colors.primaryText)
                            Text("Archived", style = MaterialTheme.typography.bodySmall, color = colors.secondaryText)
                        }
                        Column {
                            Text("${stats?.totalTags ?: 0}", style = MaterialTheme.typography.titleMedium, color = colors.primaryText)
                            Text("Tags", style = MaterialTheme.typography.bodySmall, color = colors.secondaryText)
                        }
                        Column {
                            Text(Formatters.fileSize(stats?.storageUsedBytes ?: 0L), style = MaterialTheme.typography.titleMedium, color = colors.accent)
                            Text("Storage", style = MaterialTheme.typography.bodySmall, color = colors.secondaryText)
                        }
                    }
                }
            }

            // Most Saved Platforms
            if (scopedPlatforms.isNotEmpty()) {
                item {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = colors.primarySurface,
                        border = BorderStroke(1.dp, colors.border),
                    ) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text("Most Saved Platforms", style = MaterialTheme.typography.titleMedium, color = colors.primaryText)
                            scopedPlatforms.forEach { plat ->
                                val (pIcon, pTint) = resolvePlatformVisual(plat.platform)
                                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                                    Icon(pIcon, null, tint = pTint, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(10.dp))
                                    Text(plat.platform.displayName, style = MaterialTheme.typography.bodyMedium, color = colors.primaryText, modifier = Modifier.weight(1f))
                                    Text("${plat.count} links", style = MaterialTheme.typography.labelLarge, color = colors.secondaryText)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StatMetricCard(
    icon: ImageVector,
    tint: Color,
    value: String,
    label: String,
    modifier: Modifier = Modifier,
) {
    val colors = MonoTheme.colors
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = colors.primarySurface,
        border = BorderStroke(1.dp, colors.border),
        modifier = modifier,
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Icon(icon, null, tint = tint, modifier = Modifier.size(22.dp))
            Spacer(Modifier.height(10.dp))
            Text(value, style = MaterialTheme.typography.headlineMedium, color = colors.primaryText)
            Text(label, style = MaterialTheme.typography.bodySmall, color = colors.secondaryText)
        }
    }
}
