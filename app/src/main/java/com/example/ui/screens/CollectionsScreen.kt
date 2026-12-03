package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.SubdirectoryArrowRight
import androidx.compose.material.icons.filled.ViewAgenda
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.domain.model.CollectionInfo
import com.example.ui.MonoSaveUiState
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.MonoFilterChip
import com.example.ui.components.resolveCollectionVisual
import com.example.ui.theme.MonoTheme
import com.example.ui.theme.TintCoral

private enum class CollectionFilterTab(val label: String) {
    ALL("All"),
    SMART("Smart"),
    CUSTOM("Custom"),
    SYSTEM("System"),
    PRIVATE("Private"),
}

@Composable
fun CollectionsScreen(
    uiState: MonoSaveUiState,
    onOpenCollection: (String) -> Unit,
    onCreateCollection: () -> Unit,
    onEditCollection: (CollectionInfo) -> Unit,
    onDeleteCollection: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MonoTheme.colors
    var selectedTab by remember { mutableStateOf(CollectionFilterTab.ALL) }
    var isGridView by remember { mutableStateOf(false) }

    val filteredCollections = remember(uiState.collections, selectedTab) {
        when (selectedTab) {
            CollectionFilterTab.ALL -> uiState.collections
            CollectionFilterTab.SMART -> uiState.collections.filter { it.isSmart }
            CollectionFilterTab.CUSTOM -> uiState.collections.filter { !it.isSystem && !it.isSmart }
            CollectionFilterTab.SYSTEM -> uiState.collections.filter { it.isSystem && !it.isSmart }
            CollectionFilterTab.PRIVATE -> uiState.collections.filter { it.isPrivate }
        }
    }

    val parentNameMap = remember(uiState.collections) {
        uiState.collections.associate { it.id to it.name }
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
                text = "Collections",
                style = MaterialTheme.typography.headlineMedium,
                color = colors.primaryText,
                modifier = Modifier.weight(1f),
            )
            IconButton(onClick = { isGridView = !isGridView }) {
                Icon(
                    imageVector = if (isGridView) Icons.Filled.ViewAgenda else Icons.Filled.GridView,
                    contentDescription = "Toggle grid or list view",
                    tint = colors.primaryText,
                )
            }
            Surface(
                onClick = onCreateCollection,
                shape = RoundedCornerShape(50),
                color = colors.secondarySurface,
                border = BorderStroke(1.dp, colors.border),
                modifier = Modifier.size(44.dp).testTag("new_collection_button"),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(Icons.Filled.Add, contentDescription = "New collection", tint = colors.primaryText)
                }
            }
        }

        Spacer(Modifier.height(14.dp))
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(CollectionFilterTab.entries) { tab ->
                MonoFilterChip(
                    label = tab.label,
                    selected = selectedTab == tab,
                    onClick = { selectedTab = tab },
                )
            }
        }
        Spacer(Modifier.height(16.dp))

        if (filteredCollections.isEmpty()) {
            EmptyStateCard(
                icon = Icons.Filled.Folder,
                title = "No matching collections",
                subtitle = "Create a custom, nested, smart, or private encrypted collection.",
                actionLabel = "Create Collection",
                onAction = onCreateCollection,
            )
        } else if (isGridView) {
            LazyVerticalGrid(
                columns = GridCells.Adaptive(minSize = 156.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                contentPadding = PaddingValues(bottom = 24.dp),
            ) {
                items(filteredCollections, key = { it.id }) { col ->
                    CollectionGridTile(
                        collection = col,
                        parentName = col.parentCollectionId?.let { parentNameMap[it] },
                        onClick = { onOpenCollection(col.id) },
                        onEdit = { onEditCollection(col) },
                        onDelete = { onDeleteCollection(col.id) },
                    )
                }
            }
        } else {
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(bottom = 24.dp),
            ) {
                items(filteredCollections, key = { it.id }) { col ->
                    CollectionListRow(
                        collection = col,
                        parentName = col.parentCollectionId?.let { parentNameMap[it] },
                        onClick = { onOpenCollection(col.id) },
                        onEdit = { onEditCollection(col) },
                        onDelete = { onDeleteCollection(col.id) },
                    )
                }
            }
        }
    }
}

@Composable
private fun CollectionListRow(
    collection: CollectionInfo,
    parentName: String?,
    onClick: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
) {
    val colors = MonoTheme.colors
    val (icon, tint) = resolveCollectionVisual(collection.iconKey, collection.colorKey)
    var menuExpanded by remember { mutableStateOf(false) }

    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(18.dp),
        color = colors.primarySurface,
        border = BorderStroke(1.dp, colors.border),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("collection_row_${collection.id}"),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 15.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(26.dp))
            Spacer(Modifier.width(16.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = collection.name,
                        style = MaterialTheme.typography.titleMedium,
                        color = colors.primaryText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (collection.isPrivate) {
                        Spacer(Modifier.width(6.dp))
                        Icon(Icons.Filled.Lock, contentDescription = "Private", tint = colors.accent, modifier = Modifier.size(14.dp))
                    }
                    if (collection.isSmart) {
                        Spacer(Modifier.width(6.dp))
                        Surface(shape = RoundedCornerShape(6.dp), color = colors.accentContainer) {
                            Text(
                                text = "SMART",
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.accent,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                            )
                        }
                    }
                }
                if (parentName != null) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.SubdirectoryArrowRight, null, tint = colors.secondaryText, modifier = Modifier.size(13.dp))
                        Text("Inside $parentName", style = MaterialTheme.typography.bodySmall, color = colors.secondaryText)
                    }
                } else if (collection.description.isNotBlank()) {
                    Text(
                        text = collection.description,
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.secondaryText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            Spacer(Modifier.width(8.dp))
            Text(
                text = "${collection.itemCount}",
                style = MaterialTheme.typography.titleMedium,
                color = colors.secondaryText,
            )
            if (!collection.isSystem) {
                Box {
                    IconButton(onClick = { menuExpanded = true }, modifier = Modifier.size(32.dp)) {
                        Icon(Icons.Filled.MoreVert, contentDescription = "Collection options", tint = colors.secondaryText, modifier = Modifier.size(18.dp))
                    }
                    DropdownMenu(expanded = menuExpanded, onDismissRequest = { menuExpanded = false }) {
                        DropdownMenuItem(text = { Text("Edit") }, onClick = { menuExpanded = false; onEdit() })
                        DropdownMenuItem(text = { Text("Delete", color = TintCoral) }, onClick = { menuExpanded = false; onDelete() })
                    }
                }
            }
        }
    }
}

@Composable
private fun CollectionGridTile(
    collection: CollectionInfo,
    parentName: String?,
    onClick: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
) {
    val colors = MonoTheme.colors
    val (icon, tint) = resolveCollectionVisual(collection.iconKey, collection.colorKey)
    var menuExpanded by remember { mutableStateOf(false) }

    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(18.dp),
        color = colors.primarySurface,
        border = BorderStroke(1.dp, colors.border),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(11.dp))
                        .background(tint.copy(alpha = 0.14f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(icon, null, tint = tint, modifier = Modifier.size(20.dp))
                }
                Spacer(Modifier.weight(1f))
                if (!collection.isSystem) {
                    Box {
                        IconButton(onClick = { menuExpanded = true }, modifier = Modifier.size(28.dp)) {
                            Icon(Icons.Filled.MoreVert, null, tint = colors.secondaryText, modifier = Modifier.size(18.dp))
                        }
                        DropdownMenu(expanded = menuExpanded, onDismissRequest = { menuExpanded = false }) {
                            DropdownMenuItem(text = { Text("Edit") }, onClick = { menuExpanded = false; onEdit() })
                            DropdownMenuItem(text = { Text("Delete", color = TintCoral) }, onClick = { menuExpanded = false; onDelete() })
                        }
                    }
                }
            }
            Spacer(Modifier.height(12.dp))
            Text(collection.name, style = MaterialTheme.typography.titleMedium, color = colors.primaryText, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(
                text = parentName?.let { "In $it • ${collection.itemCount}" } ?: "${collection.itemCount} items",
                style = MaterialTheme.typography.bodySmall,
                color = colors.secondaryText,
            )
        }
    }
}
