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
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Archive
import androidx.compose.material.icons.filled.CheckBox
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DriveFileMove
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.ViewAgenda
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.example.domain.model.BuiltInCollections
import com.example.domain.model.CollectionInfo
import com.example.domain.model.LibraryViewMode
import com.example.domain.model.SavedItem
import com.example.ui.MonoSaveUiState
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.MonoFilterChip
import com.example.ui.components.SavedItemGridCard
import com.example.ui.components.SavedItemRowCard
import com.example.ui.components.resolveCollectionVisual
import com.example.ui.theme.MonoTheme
import com.example.ui.theme.TintCoral

@Composable
fun CollectionDetailScreen(
    collectionId: String,
    uiState: MonoSaveUiState,
    items: List<SavedItem>,
    onBack: () -> Unit,
    onOpenItem: (String) -> Unit,
    onOpenCollection: (String) -> Unit,
    onToggleFavorite: (String) -> Unit,
    onToggleArchive: (String) -> Unit,
    onDeleteItem: (String) -> Unit,
    onBulkMove: (List<String>, String) -> Unit,
    onBulkArchive: (List<String>, Boolean) -> Unit,
    onBulkDelete: (List<String>) -> Unit,
    onVerifyPin: (String) -> Boolean,
    onRequestBiometricUnlock: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MonoTheme.colors
    val collection = uiState.collections.find { it.id == collectionId }
    val nestedChildren = remember(uiState.collections, collectionId) {
        uiState.collections.filter { it.parentCollectionId == collectionId }
    }

    var viewMode by remember { mutableStateOf(uiState.prefs.defaultViewMode) }
    var statusFilter by remember { mutableStateOf<String>("All") } // All / Unread / Done for Read Later & Watch Later
    var selectedIds by remember { mutableStateOf<Set<String>>(emptySet()) }
    var showMoveDialog by remember { mutableStateOf(false) }

    val isReadOrWatch = collectionId == BuiltInCollections.READ_LATER || collectionId == BuiltInCollections.WATCH_LATER
    val filteredItems = remember(items, statusFilter, isReadOrWatch) {
        if (!isReadOrWatch || statusFilter == "All") items
        else if (statusFilter == "Pending") items.filter { !it.isReadOrWatched }
        else items.filter { it.isReadOrWatched }
    }

    val isVaultGateActive = collection?.isPrivate == true && !uiState.isVaultUnlocked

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
            if (selectedIds.isNotEmpty()) {
                IconButton(onClick = { selectedIds = emptySet() }) {
                    Icon(Icons.Filled.Close, contentDescription = "Clear selection", tint = colors.primaryText)
                }
                Text(
                    text = "${selectedIds.size} selected",
                    style = MaterialTheme.typography.titleMedium,
                    color = colors.primaryText,
                    modifier = Modifier.weight(1f),
                )
                IconButton(onClick = { showMoveDialog = true }) {
                    Icon(Icons.Filled.DriveFileMove, contentDescription = "Move selected", tint = colors.accent)
                }
                IconButton(onClick = {
                    onBulkArchive(selectedIds.toList(), collectionId != BuiltInCollections.ARCHIVED)
                    selectedIds = emptySet()
                }) {
                    Icon(Icons.Filled.Archive, contentDescription = "Archive selected", tint = colors.primaryText)
                }
                IconButton(onClick = {
                    onBulkDelete(selectedIds.toList())
                    selectedIds = emptySet()
                }) {
                    Icon(Icons.Filled.Delete, contentDescription = "Delete selected", tint = TintCoral)
                }
            } else {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = colors.primaryText)
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = collection?.name ?: "Collection",
                        style = MaterialTheme.typography.titleLarge,
                        color = colors.primaryText,
                    )
                    Text(
                        text = "${filteredItems.size} item(s)",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.secondaryText,
                    )
                }
                if (!isVaultGateActive && filteredItems.isNotEmpty()) {
                    IconButton(onClick = {
                        selectedIds = if (selectedIds.isEmpty()) setOf(filteredItems.first().id) else emptySet()
                    }) {
                        Icon(Icons.Filled.CheckBox, contentDescription = "Multi-select", tint = colors.secondaryText)
                    }
                }
                IconButton(onClick = {
                    viewMode = when (viewMode) {
                        LibraryViewMode.GRID -> LibraryViewMode.LIST
                        LibraryViewMode.LIST -> LibraryViewMode.COMPACT
                        LibraryViewMode.COMPACT -> LibraryViewMode.GRID
                    }
                }) {
                    Icon(
                        imageVector = if (viewMode == LibraryViewMode.GRID) Icons.Filled.ViewAgenda else Icons.Filled.GridView,
                        contentDescription = "Cycle view mode",
                        tint = colors.primaryText,
                    )
                }
            }
        }

        if (isVaultGateActive) {
            VaultUnlockGate(
                hasPin = uiState.prefs.pinHash != null,
                biometricEnabled = uiState.prefs.biometricEnabled,
                onVerifyPin = onVerifyPin,
                onRequestBiometric = onRequestBiometricUnlock,
            )
            return@Column
        }

        if (nestedChildren.isNotEmpty()) {
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                items(nestedChildren, key = { it.id }) { child ->
                    val (ic, tint) = resolveCollectionVisual(child.iconKey, child.colorKey)
                    Surface(
                        onClick = { onOpenCollection(child.id) },
                        shape = RoundedCornerShape(14.dp),
                        color = colors.primarySurface,
                        border = BorderStroke(1.dp, colors.border),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(ic, null, tint = tint, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("${child.name} (${child.itemCount})", style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }
            }
            Spacer(Modifier.height(10.dp))
        }

        if (isReadOrWatch) {
            Row(
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                MonoFilterChip(label = "All", selected = statusFilter == "All", onClick = { statusFilter = "All" })
                MonoFilterChip(
                    label = if (collectionId == BuiltInCollections.READ_LATER) "Unread" else "Unwatched",
                    selected = statusFilter == "Pending",
                    onClick = { statusFilter = "Pending" },
                )
                MonoFilterChip(
                    label = if (collectionId == BuiltInCollections.READ_LATER) "Read" else "Watched",
                    selected = statusFilter == "Done",
                    onClick = { statusFilter = "Done" },
                )
            }
        }

        if (filteredItems.isEmpty()) {
            Box(modifier = Modifier.padding(16.dp)) {
                EmptyStateCard(
                    icon = Icons.Filled.Folder,
                    title = "No items here yet",
                    subtitle = "Save links or move existing items into ${collection?.name ?: "this collection"}.",
                )
            }
        } else if (viewMode == LibraryViewMode.GRID) {
            LazyVerticalGrid(
                columns = GridCells.Adaptive(minSize = 164.dp),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                items(filteredItems, key = { it.id }) { item ->
                    val selected = item.id in selectedIds
                    SavedItemGridCard(
                        item = item,
                        isSelected = selected,
                        onClick = {
                            if (selectedIds.isNotEmpty()) {
                                selectedIds = if (selected) selectedIds - item.id else selectedIds + item.id
                            } else {
                                onOpenItem(item.id)
                            }
                        },
                        onLongClick = { selectedIds = selectedIds + item.id },
                        onToggleFavorite = { onToggleFavorite(item.id) },
                        onToggleArchive = { onToggleArchive(item.id) },
                        onDelete = { onDeleteItem(item.id) },
                    )
                }
            }
        } else {
            LazyColumn(
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                items(filteredItems, key = { it.id }) { item ->
                    val selected = item.id in selectedIds
                    SavedItemRowCard(
                        item = item,
                        isSelected = selected,
                        compact = viewMode == LibraryViewMode.COMPACT,
                        onClick = {
                            if (selectedIds.isNotEmpty()) {
                                selectedIds = if (selected) selectedIds - item.id else selectedIds + item.id
                            } else {
                                onOpenItem(item.id)
                            }
                        },
                        onLongClick = { selectedIds = selectedIds + item.id },
                        onToggleFavorite = { onToggleFavorite(item.id) },
                        onToggleArchive = { onToggleArchive(item.id) },
                        onDelete = { onDeleteItem(item.id) },
                    )
                }
            }
        }
    }

    if (showMoveDialog) {
        val targets = uiState.collections.filter { !it.isSmart && it.id != BuiltInCollections.FAVORITES && it.id != BuiltInCollections.ARCHIVED }
        AlertDialog(
            onDismissRequest = { showMoveDialog = false },
            title = { Text("Move ${selectedIds.size} item(s) to") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    targets.forEach { target ->
                        Surface(
                            onClick = {
                                onBulkMove(selectedIds.toList(), target.id)
                                selectedIds = emptySet()
                                showMoveDialog = false
                            },
                            shape = RoundedCornerShape(12.dp),
                            color = colors.secondarySurface,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(
                                text = target.name,
                                style = MaterialTheme.typography.titleSmall,
                                modifier = Modifier.padding(14.dp),
                            )
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showMoveDialog = false }) { Text("Cancel") } },
        )
    }
}

@Composable
fun VaultUnlockGate(
    hasPin: Boolean,
    biometricEnabled: Boolean,
    onVerifyPin: (String) -> Boolean,
    onRequestBiometric: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MonoTheme.colors
    var pinInput by remember { mutableStateOf("") }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = colors.accentContainer,
            modifier = Modifier.size(64.dp),
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(Icons.Filled.Lock, contentDescription = null, tint = colors.accent, modifier = Modifier.size(30.dp))
            }
        }
        Spacer(Modifier.height(16.dp))
        Text("Private Vault Locked", style = MaterialTheme.typography.headlineSmall, color = colors.primaryText)
        Spacer(Modifier.height(6.dp))
        Text(
            text = if (hasPin) "Enter your PIN or use biometrics to reveal private content." else "Configure a PIN in Privacy & Security settings to protect private collections.",
            style = MaterialTheme.typography.bodyMedium,
            color = colors.secondaryText,
        )
        if (hasPin) {
            Spacer(Modifier.height(18.dp))
            OutlinedTextField(
                value = pinInput,
                onValueChange = { if (it.length <= 8) { pinInput = it; errorMsg = null } },
                label = { Text("Enter PIN") },
                visualTransformation = PasswordVisualTransformation(),
                singleLine = true,
                isError = errorMsg != null,
                modifier = Modifier.fillMaxWidth().testTag("vault_pin_input"),
            )
            if (errorMsg != null) {
                Text(errorMsg!!, style = MaterialTheme.typography.bodySmall, color = TintCoral, modifier = Modifier.padding(top = 4.dp))
            }
            Spacer(Modifier.height(12.dp))
            Button(
                onClick = {
                    if (!onVerifyPin(pinInput)) {
                        errorMsg = "Incorrect PIN"
                    }
                },
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = colors.accent, contentColor = colors.onAccent),
                modifier = Modifier.fillMaxWidth().height(48.dp).testTag("vault_unlock_button"),
            ) {
                Text("Unlock")
            }
            if (biometricEnabled) {
                Spacer(Modifier.height(10.dp))
                OutlinedButton(
                    onClick = onRequestBiometric,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth().height(48.dp),
                ) {
                    Icon(Icons.Filled.Fingerprint, null, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Use Biometrics")
                }
            }
        }
    }
}
