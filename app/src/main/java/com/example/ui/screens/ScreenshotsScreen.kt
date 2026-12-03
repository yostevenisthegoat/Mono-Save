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
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.CreateNewFolder
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.domain.model.DuplicateGroup
import com.example.domain.model.ItemType
import com.example.domain.model.SavedItem
import com.example.ui.MonoSaveUiState
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.ItemThumbnail
import com.example.ui.components.MonoFilterChip
import com.example.ui.components.resolveCollectionVisual
import com.example.ui.theme.MonoTheme
import com.example.ui.theme.TintAmber
import com.example.ui.theme.TintCoral

private enum class ScreenshotFilterTab(val label: String) {
    ALL("All"),
    AUTO_CATEGORIZED("Auto-Categorized"),
    RECORDINGS("Recordings"),
    UNSORTED("Unsorted"),
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ScreenshotsScreen(
    uiState: MonoSaveUiState,
    onOpenItem: (String) -> Unit,
    onOpenSearch: (String) -> Unit,
    onPickPhotosAndVideos: () -> Unit,
    onLinkFolder: () -> Unit,
    onScanFolders: () -> Unit,
    onBulkDeleteDuplicates: (List<String>) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MonoTheme.colors
    var selectedTab by remember { mutableStateOf(ScreenshotFilterTab.ALL) }
    var selectedCategoryChip by remember { mutableStateOf<String?>(null) }
    var showDuplicatesSheet by remember { mutableStateOf(false) }
    var menuExpanded by remember { mutableStateOf(false) }
    var showAllGridItems by remember { mutableStateOf(false) }
    var showAllCategories by remember { mutableStateOf(false) }

    val allMedia = remember(uiState.items) {
        uiState.items.filter {
            !it.isArchived && (it.itemType == ItemType.SCREENSHOT || it.itemType == ItemType.SCREEN_RECORDING)
        }
    }

    val filteredMedia = remember(allMedia, selectedTab, selectedCategoryChip) {
        allMedia.filter { item ->
            val tabOk = when (selectedTab) {
                ScreenshotFilterTab.ALL -> true
                ScreenshotFilterTab.AUTO_CATEGORIZED -> item.category != "Unsorted"
                ScreenshotFilterTab.RECORDINGS -> item.itemType == ItemType.SCREEN_RECORDING
                ScreenshotFilterTab.UNSORTED -> item.category.equals("Unsorted", ignoreCase = true)
            }
            val catOk = selectedCategoryChip == null || item.category.equals(selectedCategoryChip, ignoreCase = true)
            tabOk && catOk
        }
    }

    val collapsedPreviewLimit = 6
    val hasOverflowTile = !showAllGridItems && filteredMedia.size > collapsedPreviewLimit
    val displayedMedia = if (hasOverflowTile) filteredMedia.take(collapsedPreviewLimit) else filteredMedia
    val overflowRemainingCount = (filteredMedia.size - (collapsedPreviewLimit - 1)).coerceAtLeast(1)

    val categoryCounts = remember(allMedia) {
        allMedia
            .filter { it.category != "Unsorted" }
            .groupBy { it.category }
            .mapValues { it.value.size }
            .entries
            .sortedByDescending { it.value }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(colors.background)
            .padding(horizontal = 16.dp),
    ) {
        Spacer(Modifier.height(12.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "Screenshots",
                style = MaterialTheme.typography.headlineMedium,
                color = colors.primaryText,
                modifier = Modifier.weight(1f),
            )
            IconButton(onClick = { onOpenSearch("") }) {
                Icon(Icons.Filled.Search, contentDescription = "Search OCR text", tint = colors.primaryText)
            }
            Box {
                IconButton(
                    onClick = { menuExpanded = true },
                    modifier = Modifier.testTag("screenshots_more_button"),
                ) {
                    Icon(Icons.Filled.MoreVert, contentDescription = "Media options", tint = colors.primaryText)
                }
                DropdownMenu(expanded = menuExpanded, onDismissRequest = { menuExpanded = false }) {
                    DropdownMenuItem(
                        leadingIcon = { Icon(Icons.Filled.AddPhotoAlternate, null) },
                        text = { Text("Import with Photo Picker") },
                        onClick = {
                            menuExpanded = false
                            onPickPhotosAndVideos()
                        },
                    )
                    DropdownMenuItem(
                        leadingIcon = { Icon(Icons.Filled.CreateNewFolder, null) },
                        text = { Text("Link Screenshots Folder") },
                        onClick = {
                            menuExpanded = false
                            onLinkFolder()
                        },
                    )
                    if (uiState.prefs.linkedFolderUris.isNotEmpty()) {
                        DropdownMenuItem(
                            leadingIcon = { Icon(Icons.Filled.Refresh, null) },
                            text = { Text("Scan Linked Folders") },
                            onClick = {
                                menuExpanded = false
                                onScanFolders()
                            },
                        )
                    }
                    if (uiState.duplicateGroups.isNotEmpty()) {
                        DropdownMenuItem(
                            leadingIcon = { Icon(Icons.Filled.ContentCopy, null) },
                            text = { Text("Review Duplicates (${uiState.duplicateGroups.size})") },
                            onClick = {
                                menuExpanded = false
                                showDuplicatesSheet = true
                            },
                        )
                    }
                }
            }
        }

        if (uiState.isScanningMedia) {
            Spacer(Modifier.height(6.dp))
            LinearProgressIndicator(modifier = Modifier.fillMaxWidth(), color = colors.accent)
        }

        Spacer(Modifier.height(10.dp))
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(ScreenshotFilterTab.entries) { tab ->
                MonoFilterChip(
                    label = tab.label,
                    selected = selectedTab == tab && selectedCategoryChip == null,
                    onClick = {
                        selectedTab = tab
                        selectedCategoryChip = null
                    },
                )
            }
        }

        Spacer(Modifier.height(14.dp))

        LazyVerticalGrid(
            columns = GridCells.Fixed(2),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            contentPadding = PaddingValues(bottom = 24.dp),
        ) {
            if (uiState.duplicateGroups.isNotEmpty()) {
                item(span = { GridItemSpan(maxLineSpan) }) {
                    Surface(
                        onClick = { showDuplicatesSheet = true },
                        shape = RoundedCornerShape(16.dp),
                        color = colors.accentContainer,
                        border = BorderStroke(1.dp, colors.accent.copy(alpha = 0.45f)),
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(Icons.Filled.ContentCopy, null, tint = colors.accent, modifier = Modifier.size(20.dp))
                            Spacer(Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "${uiState.duplicateGroups.size} Duplicate Suggestion(s)",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = colors.primaryText,
                                )
                                Text(
                                    text = "Review exact & visually similar captures",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.secondaryText,
                                )
                            }
                            Text("Review", style = MaterialTheme.typography.labelLarge, color = colors.accent)
                        }
                    }
                }
            }

            if (filteredMedia.isEmpty()) {
                item(span = { GridItemSpan(maxLineSpan) }) {
                    EmptyStateCard(
                        icon = Icons.Filled.Image,
                        title = "No screenshots or recordings yet",
                        subtitle = "Import with Android Photo Picker or link your Screenshots folder for offline OCR and automatic categorization.",
                        actionLabel = "Import Screenshots",
                        onAction = onPickPhotosAndVideos,
                    )
                }
                if (uiState.prefs.linkedFolderUris.isEmpty()) {
                    item(span = { GridItemSpan(maxLineSpan) }) {
                        OutlinedButton(
                            onClick = onLinkFolder,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth().height(48.dp),
                        ) {
                            Icon(Icons.Filled.FolderOpen, null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Link Screenshots / Recordings Folder")
                        }
                    }
                }
            } else {
                items(displayedMedia.size, key = { displayedMedia[it].id }) { idx ->
                    val item = displayedMedia[idx]
                    val isMoreOverlay = hasOverflowTile && idx == displayedMedia.lastIndex
                    ScreenshotGridTile(
                        item = item,
                        overflowCount = if (isMoreOverlay) overflowRemainingCount else null,
                        onClick = {
                            if (isMoreOverlay) showAllGridItems = true else onOpenItem(item.id)
                        },
                    )
                }
            }

            if (categoryCounts.isNotEmpty()) {
                item(span = { GridItemSpan(maxLineSpan) }) {
                    Column {
                        Spacer(Modifier.height(10.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = "Smart Categories",
                                style = MaterialTheme.typography.titleLarge,
                                color = colors.primaryText,
                                modifier = Modifier.weight(1f),
                            )
                            Row(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable {
                                        if (selectedCategoryChip != null) selectedCategoryChip = null
                                        else showAllCategories = !showAllCategories
                                    }
                                    .padding(horizontal = 6.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = if (selectedCategoryChip != null) "Show all" else if (showAllCategories) "Less" else "See all",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = colors.secondaryText,
                                )
                                Spacer(Modifier.width(2.dp))
                                Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, null, tint = colors.secondaryText, modifier = Modifier.size(18.dp))
                            }
                        }
                        Spacer(Modifier.height(10.dp))

                        val shownCategories = if (showAllCategories) categoryCounts else categoryCounts.take(4)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            shownCategories.take(4).forEach { (category, count) ->
                                SmartCategoryCard(
                                    category = category,
                                    count = count,
                                    selected = selectedCategoryChip == category,
                                    onClick = {
                                        selectedCategoryChip = if (selectedCategoryChip == category) null else category
                                    },
                                    modifier = Modifier.weight(1f),
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showDuplicatesSheet) {
        DuplicateReviewBottomSheet(
            groups = uiState.duplicateGroups,
            onDeleteSelected = { ids ->
                onBulkDeleteDuplicates(ids)
                showDuplicatesSheet = false
            },
            onDismiss = { showDuplicatesSheet = false },
        )
    }
}

@Composable
private fun SmartCategoryCard(
    category: String,
    count: Int,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MonoTheme.colors
    val (iconKey, colorKey) = when (category) {
        "Technology" -> "tech" to "violet"
        "Food" -> "food" to "amber"
        "Travel", "Maps" -> "travel" to "blue"
        "Memes" -> "memes" to "coral"
        "Gaming" -> "gaming" to "blue"
        else -> "unsorted" to "lavender"
    }
    val (ic, tint) = resolveCollectionVisual(iconKey, colorKey)
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        color = if (selected) colors.accentContainer else colors.primarySurface,
        border = BorderStroke(1.dp, if (selected) colors.accent else colors.border),
        modifier = modifier,
    ) {
        Column(
            modifier = Modifier.padding(vertical = 12.dp, horizontal = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Icon(ic, null, tint = tint, modifier = Modifier.size(22.dp))
            Spacer(Modifier.height(6.dp))
            Text(category, style = MaterialTheme.typography.labelLarge, color = colors.primaryText, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text("$count", style = MaterialTheme.typography.bodySmall, color = colors.secondaryText)
        }
    }
}

@Composable
private fun ScreenshotGridTile(
    item: SavedItem,
    overflowCount: Int?,
    onClick: () -> Unit,
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .aspectRatio(0.95f)
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .testTag("screenshot_tile_${item.id}"),
    ) {
        ItemThumbnail(
            item = item,
            modifier = Modifier.fillMaxSize(),
            cornerRadius = 16.dp,
        )
        if (overflowCount != null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.68f)),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = "+$overflowCount",
                    style = MaterialTheme.typography.headlineMedium,
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                )
            }
        } else if (item.itemType == ItemType.SCREEN_RECORDING) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(8.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(Color.Black.copy(alpha = 0.72f))
                    .padding(horizontal = 6.dp, vertical = 3.dp),
            ) {
                Icon(Icons.Filled.PlayArrow, null, tint = Color.White, modifier = Modifier.size(14.dp))
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DuplicateReviewBottomSheet(
    groups: List<DuplicateGroup>,
    onDeleteSelected: (List<String>) -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = MonoTheme.colors
    var markedForRemoval by remember(groups) {
        mutableStateOf(
            groups.flatMap { group -> group.items.drop(1).map { it.id } }.toSet(),
        )
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = colors.primarySurface,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .navigationBarsPadding(),
        ) {
            Text("Duplicate Suggestions", style = MaterialTheme.typography.headlineSmall, color = colors.primaryText)
            Spacer(Modifier.height(4.dp))
            Text(
                text = "Nothing is deleted without your confirmation. Uncheck any copy you want to keep.",
                style = MaterialTheme.typography.bodySmall,
                color = colors.secondaryText,
            )
            Spacer(Modifier.height(14.dp))

            LazyColumn(
                modifier = Modifier.weight(1f, fill = false).height(340.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                items(groups, key = { it.key }) { group ->
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = colors.secondarySurface,
                        border = BorderStroke(1.dp, colors.border),
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text(
                                text = if (group.isExact) "Exact Duplicate (SHA-256)" else "Visually Similar Capture",
                                style = MaterialTheme.typography.labelLarge,
                                color = if (group.isExact) TintCoral else TintAmber,
                            )
                            Spacer(Modifier.height(8.dp))
                            group.items.forEachIndexed { idx, item ->
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    ItemThumbnail(item = item, modifier = Modifier.size(44.dp), cornerRadius = 8.dp)
                                    Spacer(Modifier.width(10.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(item.title, style = MaterialTheme.typography.labelLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        Text(
                                            text = "${com.example.ui.components.Formatters.relativeTime(item.createdAt)} • ${com.example.ui.components.Formatters.fileSize(item.fileSizeBytes)}${if (idx == 0) " (Original)" else ""}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = colors.secondaryText,
                                        )
                                    }
                                    Checkbox(
                                        checked = item.id in markedForRemoval,
                                        onCheckedChange = { checked ->
                                            markedForRemoval = if (checked) markedForRemoval + item.id else markedForRemoval - item.id
                                        },
                                    )
                                }
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(14.dp))
            Button(
                onClick = { onDeleteSelected(markedForRemoval.toList()) },
                enabled = markedForRemoval.isNotEmpty(),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = TintCoral, contentColor = Color.White),
                modifier = Modifier.fillMaxWidth().height(50.dp),
            ) {
                Icon(Icons.Filled.Delete, null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("Remove ${markedForRemoval.size} Selected Duplicate(s)", fontWeight = FontWeight.SemiBold)
            }
            Spacer(Modifier.height(16.dp))
        }
    }
}
