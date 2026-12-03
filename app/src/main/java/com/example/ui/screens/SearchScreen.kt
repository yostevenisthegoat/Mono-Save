package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import com.example.domain.model.ItemType
import com.example.domain.model.PlatformType
import com.example.domain.model.ScreenshotCategories
import com.example.ui.MonoSaveUiState
import com.example.ui.SearchUiState
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.MonoFilterChip
import com.example.ui.components.SavedItemRowCard
import com.example.ui.components.resolveCollectionVisual
import com.example.ui.theme.MonoTheme

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SearchScreen(
    initialQuery: String,
    uiState: MonoSaveUiState,
    searchState: SearchUiState,
    onQueryChange: (String) -> Unit,
    onSubmitQuery: (String) -> Unit,
    onUpdateFilters: (ItemType?, PlatformType?, String?, String?, Boolean) -> Unit,
    onClearFilters: () -> Unit,
    onRemoveHistory: (String) -> Unit,
    onClearHistory: () -> Unit,
    onOpenItem: (String) -> Unit,
    onOpenCollection: (String) -> Unit,
    onToggleFavorite: (String) -> Unit,
    onToggleArchive: (String) -> Unit,
    onDeleteItem: (String) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MonoTheme.colors
    var showAdvancedFilters by remember { mutableStateOf(false) }
    var showCollectionsOnly by remember { mutableStateOf(false) }

    LaunchedEffect(initialQuery) {
        if (initialQuery.isNotBlank() && searchState.query.isBlank()) {
            onQueryChange(initialQuery)
        }
    }

    val matchingCollections = remember(uiState.collections, searchState.query) {
        val q = searchState.query.trim().lowercase()
        if (q.isBlank()) uiState.collections.take(6)
        else uiState.collections.filter { it.name.lowercase().contains(q) || it.description.lowercase().contains(q) }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(colors.background)
            .padding(horizontal = 16.dp),
    ) {
        Spacer(Modifier.height(10.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = colors.primaryText)
            }
            OutlinedTextField(
                value = searchState.query,
                onValueChange = onQueryChange,
                placeholder = { Text("Search titles, OCR text, notes, URLs...") },
                leadingIcon = { Icon(Icons.Filled.Search, null, tint = colors.secondaryText) },
                trailingIcon = {
                    Row {
                        if (searchState.query.isNotEmpty()) {
                            IconButton(onClick = { onQueryChange("") }) {
                                Icon(Icons.Filled.Close, contentDescription = "Clear search")
                            }
                        }
                        IconButton(onClick = { showAdvancedFilters = !showAdvancedFilters }) {
                            Icon(
                                Icons.Filled.Tune,
                                contentDescription = "Toggle filters",
                                tint = if (showAdvancedFilters) colors.accent else colors.secondaryText,
                            )
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(50),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = colors.primarySurface,
                    unfocusedContainerColor = colors.primarySurface,
                    focusedBorderColor = colors.accent,
                    unfocusedBorderColor = colors.border,
                ),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(onSearch = { onSubmitQuery(searchState.query) }),
                modifier = Modifier
                    .weight(1f)
                    .testTag("search_input"),
            )
        }

        Spacer(Modifier.height(12.dp))
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            item {
                MonoFilterChip(
                    label = "All",
                    selected = !showCollectionsOnly && searchState.selectedType == null,
                    onClick = {
                        showCollectionsOnly = false
                        onUpdateFilters(null, searchState.selectedPlatform, searchState.selectedCategory, searchState.selectedCollectionId, searchState.includeArchived)
                    },
                )
            }
            item {
                MonoFilterChip(
                    label = "Links",
                    selected = !showCollectionsOnly && searchState.selectedType == ItemType.LINK,
                    onClick = {
                        showCollectionsOnly = false
                        onUpdateFilters(ItemType.LINK, searchState.selectedPlatform, searchState.selectedCategory, searchState.selectedCollectionId, searchState.includeArchived)
                    },
                )
            }
            item {
                MonoFilterChip(
                    label = "Screenshots",
                    selected = !showCollectionsOnly && searchState.selectedType == ItemType.SCREENSHOT,
                    onClick = {
                        showCollectionsOnly = false
                        onUpdateFilters(ItemType.SCREENSHOT, searchState.selectedPlatform, searchState.selectedCategory, searchState.selectedCollectionId, searchState.includeArchived)
                    },
                )
            }
            item {
                MonoFilterChip(
                    label = "Recordings",
                    selected = !showCollectionsOnly && searchState.selectedType == ItemType.SCREEN_RECORDING,
                    onClick = {
                        showCollectionsOnly = false
                        onUpdateFilters(ItemType.SCREEN_RECORDING, searchState.selectedPlatform, searchState.selectedCategory, searchState.selectedCollectionId, searchState.includeArchived)
                    },
                )
            }
            item {
                MonoFilterChip(
                    label = "Collections",
                    selected = showCollectionsOnly,
                    onClick = { showCollectionsOnly = !showCollectionsOnly },
                )
            }
        }

        if (showAdvancedFilters) {
            Spacer(Modifier.height(10.dp))
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = colors.primarySurface,
                border = BorderStroke(1.dp, colors.border),
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                        Text("Platform", style = MaterialTheme.typography.labelLarge, modifier = Modifier.weight(1f))
                        TextButton(onClick = onClearFilters) { Text("Reset") }
                    }
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(PlatformType.entries) { p ->
                            FilterChip(
                                selected = searchState.selectedPlatform == p,
                                onClick = {
                                    onUpdateFilters(
                                        searchState.selectedType,
                                        if (searchState.selectedPlatform == p) null else p,
                                        searchState.selectedCategory,
                                        searchState.selectedCollectionId,
                                        searchState.includeArchived,
                                    )
                                },
                                label = { Text(p.displayName) },
                            )
                        }
                    }
                    Text("Category", style = MaterialTheme.typography.labelLarge)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(ScreenshotCategories.all.take(12)) { cat ->
                            FilterChip(
                                selected = searchState.selectedCategory == cat,
                                onClick = {
                                    onUpdateFilters(
                                        searchState.selectedType,
                                        searchState.selectedPlatform,
                                        if (searchState.selectedCategory == cat) null else cat,
                                        searchState.selectedCollectionId,
                                        searchState.includeArchived,
                                    )
                                },
                                label = { Text(cat) },
                            )
                        }
                    }
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                        Text("Include Archived Items", style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                        Switch(
                            checked = searchState.includeArchived,
                            onCheckedChange = { checked ->
                                onUpdateFilters(
                                    searchState.selectedType,
                                    searchState.selectedPlatform,
                                    searchState.selectedCategory,
                                    searchState.selectedCollectionId,
                                    checked,
                                )
                            },
                        )
                    }
                }
            }
        }

        Spacer(Modifier.height(12.dp))

        if (showCollectionsOnly) {
            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(bottom = 12.dp),
            ) {
                items(matchingCollections, key = { it.id }) { col ->
                    val (ic, tint) = resolveCollectionVisual(col.iconKey, col.colorKey)
                    Surface(
                        onClick = { onOpenCollection(col.id) },
                        shape = RoundedCornerShape(16.dp),
                        color = colors.primarySurface,
                        border = BorderStroke(1.dp, colors.border),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(ic, null, tint = tint, modifier = Modifier.size(22.dp))
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(col.name, style = MaterialTheme.typography.titleSmall, color = colors.primaryText)
                                Text(col.description, style = MaterialTheme.typography.bodySmall, color = colors.secondaryText)
                            }
                            Text("${col.itemCount}", style = MaterialTheme.typography.titleSmall, color = colors.secondaryText)
                        }
                    }
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(bottom = 12.dp),
            ) {
                if (searchState.query.isBlank() && uiState.searchHistory.isNotEmpty()) {
                    item {
                        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            Text("Recent Searches", style = MaterialTheme.typography.labelLarge, color = colors.secondaryText, modifier = Modifier.weight(1f))
                            IconButton(onClick = onClearHistory) {
                                Icon(Icons.Filled.DeleteSweep, contentDescription = "Clear search history", tint = colors.secondaryText)
                            }
                        }
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            uiState.searchHistory.forEach { entry ->
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = colors.secondarySurface,
                                    border = BorderStroke(1.dp, colors.border),
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .clickable { onQueryChange(entry.query) }
                                            .padding(start = 12.dp, end = 6.dp, top = 6.dp, bottom = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Icon(Icons.Filled.History, null, tint = colors.secondaryText, modifier = Modifier.size(14.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text(entry.query, style = MaterialTheme.typography.labelMedium)
                                        Icon(
                                            Icons.Filled.Close,
                                            contentDescription = "Remove",
                                            tint = colors.secondaryText,
                                            modifier = Modifier
                                                .size(18.dp)
                                                .clickable { onRemoveHistory(entry.query) }
                                                .padding(2.dp),
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                if (searchState.query.isBlank() && uiState.tags.isNotEmpty()) {
                    item {
                        Text("Tag Suggestions", style = MaterialTheme.typography.labelLarge, color = colors.secondaryText)
                        Spacer(Modifier.height(6.dp))
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(uiState.tags.take(10), key = { it.name }) { tag ->
                                FilterChip(
                                    selected = false,
                                    onClick = { onQueryChange(tag.name) },
                                    label = { Text("#${tag.name}") },
                                )
                            }
                        }
                    }
                }

                if (searchState.results.isEmpty()) {
                    item {
                        EmptyStateCard(
                            icon = Icons.Filled.Search,
                            title = if (searchState.query.isBlank()) "Search your entire library" else "No matching items found",
                            subtitle = if (searchState.query.isBlank()) {
                                "Try searching by title, domain, tags, personal notes, or text extracted from screenshots."
                            } else {
                                "No saved links or screenshots matched \"${searchState.query}\"."
                            },
                        )
                    }
                } else {
                    items(searchState.results, key = { it.id }) { item ->
                        SavedItemRowCard(
                            item = item,
                            onClick = {
                                if (searchState.query.isNotBlank()) onSubmitQuery(searchState.query)
                                onOpenItem(item.id)
                            },
                            onToggleFavorite = { onToggleFavorite(item.id) },
                            onToggleArchive = { onToggleArchive(item.id) },
                            onDelete = { onDeleteItem(item.id) },
                        )
                    }
                }
            }
        }

        Surface(
            onClick = { showAdvancedFilters = !showAdvancedFilters },
            shape = RoundedCornerShape(18.dp),
            color = colors.primarySurface,
            border = BorderStroke(1.dp, colors.border),
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 14.dp, top = 4.dp),
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(Icons.Filled.Search, contentDescription = null, tint = colors.secondaryText, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(12.dp))
                Text(
                    text = "Search in your screenshots, notes and more...",
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.secondaryText,
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}
