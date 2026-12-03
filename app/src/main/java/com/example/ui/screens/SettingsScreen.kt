package com.example.ui.screens

import android.net.Uri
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
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Backup
import androidx.compose.material.icons.filled.Brightness6
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.example.data.backup.BackupPreview
import com.example.domain.model.HomeSection
import com.example.domain.model.LibraryViewMode
import com.example.domain.model.QuickSaveMode
import com.example.ui.MonoSaveUiState
import com.example.ui.components.Formatters
import com.example.ui.components.MonoBrandMark
import com.example.ui.theme.AppThemeMode
import com.example.ui.theme.MonoTheme
import com.example.ui.theme.TintCoral

@Composable
fun SettingsScreen(
    uiState: MonoSaveUiState,
    onOpenSection: (String) -> Unit,
    onOpenStatistics: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MonoTheme.colors
    var searchOpen by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }

    data class SettingsEntry(
        val key: String,
        val icon: ImageVector,
        val title: String,
        val subtitle: String,
    )

    val entries = listOf(
        SettingsEntry(
            key = "appearance",
            icon = Icons.Filled.Brightness6,
            title = "Appearance",
            subtitle = "Dark, Light, or System (${uiState.prefs.themeMode.name.lowercase().replaceFirstChar { it.uppercase() }})",
        ),
        SettingsEntry(
            key = "library",
            icon = Icons.Filled.Tune,
            title = "Library Preferences",
            subtitle = "Customize your library",
        ),
        SettingsEntry(
            key = "organization",
            icon = Icons.Filled.AutoAwesome,
            title = "Automatic Organization",
            subtitle = "Smart categorization & more",
        ),
        SettingsEntry(
            key = "permissions",
            icon = Icons.Filled.FolderOpen,
            title = "Screenshot Permissions & Folders",
            subtitle = "${uiState.prefs.linkedFolderUris.size} linked folder(s)",
        ),
        SettingsEntry(
            key = "storage",
            icon = Icons.Filled.Storage,
            title = "Storage Management",
            subtitle = Formatters.fileSize(uiState.stats?.storageUsedBytes ?: 0L) + " local storage",
        ),
        SettingsEntry(
            key = "security",
            icon = Icons.Filled.Security,
            title = "Privacy & Security",
            subtitle = if (uiState.prefs.pinHash != null) "PIN & Vault encryption active" else "Lock, encryption, and more",
        ),
        SettingsEntry(
            key = "backup",
            icon = Icons.Filled.Backup,
            title = "Backup & Restore",
            subtitle = "Keep your data safe",
        ),
        SettingsEntry(
            key = "export",
            icon = Icons.Filled.FileDownload,
            title = "Export",
            subtitle = "Export your library",
        ),
        SettingsEntry(
            key = "about",
            icon = Icons.Filled.Info,
            title = "About",
            subtitle = "Version 1.0.0",
        ),
    )

    val filteredEntries = remember(entries, searchQuery) {
        val q = searchQuery.trim().lowercase()
        if (q.isEmpty()) entries
        else entries.filter { it.title.lowercase().contains(q) || it.subtitle.lowercase().contains(q) }
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(colors.background),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "Settings",
                    style = MaterialTheme.typography.headlineMedium,
                    color = colors.primaryText,
                    modifier = Modifier.weight(1f),
                )
                IconButton(onClick = {
                    searchOpen = !searchOpen
                    if (!searchOpen) searchQuery = ""
                }) {
                    Icon(
                        imageVector = if (searchOpen) Icons.Filled.Close else Icons.Filled.Search,
                        contentDescription = if (searchOpen) "Close settings search" else "Search settings",
                        tint = colors.primaryText,
                    )
                }
            }
            if (searchOpen) {
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("Search settings...") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }

        // Top Mono Save Profile Card (matches Image 2 Screen 8)
        item {
            Surface(
                onClick = onOpenStatistics,
                shape = RoundedCornerShape(18.dp),
                color = colors.primarySurface,
                border = BorderStroke(1.dp, colors.border),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(androidx.compose.foundation.shape.CircleShape)
                            .background(colors.accentContainer),
                        contentAlignment = Alignment.Center,
                    ) {
                        MonoBrandMark(size = 34.dp)
                    }
                    Spacer(Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Mono Save", style = MaterialTheme.typography.titleMedium, color = colors.primaryText)
                        Text(
                            text = "Personal Library • ${uiState.items.size} items",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.secondaryText,
                        )
                    }
                    Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, null, tint = colors.secondaryText)
                }
            }
        }

        item {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = colors.primarySurface,
                border = BorderStroke(1.dp, colors.border),
            ) {
                Column {
                    filteredEntries.forEachIndexed { idx, entry ->
                        SettingsMenuRow(
                            icon = entry.icon,
                            title = entry.title,
                            subtitle = entry.subtitle,
                            onClick = { onOpenSection(entry.key) },
                        )
                        if (idx < filteredEntries.lastIndex) {
                            HorizontalDivider(color = colors.border)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingsMenuRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
) {
    val colors = MonoTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp)
            .testTag("settings_row_${title.lowercase().replace(" ", "_")}"),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, null, tint = colors.primaryText, modifier = Modifier.size(22.dp))
        Spacer(Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleSmall, color = colors.primaryText)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = colors.secondaryText)
        }
        Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, null, tint = colors.secondaryText)
    }
}

@Composable
fun SettingsDetailScreen(
    sectionKey: String,
    uiState: MonoSaveUiState,
    pendingBackupPreview: Pair<Uri, BackupPreview>?,
    onBack: () -> Unit,
    onSetThemeMode: (AppThemeMode) -> Unit,
    onSetQuickSaveMode: (QuickSaveMode) -> Unit,
    onSetDefaultViewMode: (LibraryViewMode) -> Unit,
    onToggleHomeSection: (String) -> Unit,
    onSetViewingHistoryEnabled: (Boolean) -> Unit,
    onClearViewingHistory: () -> Unit,
    onSetOcrEnabled: (Boolean) -> Unit,
    onSetAutoCategorizeEnabled: (Boolean) -> Unit,
    onSetScheduledScanEnabled: (Boolean) -> Unit,
    onLinkFolder: () -> Unit,
    onRemoveLinkedFolder: (String) -> Unit,
    onPickMedia: () -> Unit,
    onClearThumbnailCache: () -> Unit,
    onSetPin: (String) -> Unit,
    onClearPin: () -> Unit,
    onSetAppLockEnabled: (Boolean) -> Unit,
    onSetBiometricEnabled: (Boolean) -> Unit,
    onSetAutoLockSeconds: (Int) -> Unit,
    onLockVaultNow: () -> Unit,
    onStartBackupZip: () -> Unit,
    onPickRestoreZip: () -> Unit,
    onConfirmRestore: (Boolean) -> Unit,
    onDismissBackupPreview: () -> Unit,
    onExportJson: () -> Unit,
    onExportCsv: () -> Unit,
    onExportHtml: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MonoTheme.colors
    var showPinSetupDialog by remember { mutableStateOf(false) }

    val title = when (sectionKey) {
        "appearance" -> "Appearance"
        "library" -> "Library Preferences"
        "organization" -> "Automatic Organization"
        "permissions" -> "Screenshot Permissions & Folders"
        "storage" -> "Storage Management"
        "security" -> "Privacy & Security"
        "backup" -> "Backup & Restore"
        "export" -> "Export Library"
        else -> "About & Licenses"
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(colors.background),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = colors.primaryText)
            }
            Text(title, style = MaterialTheme.typography.titleLarge, color = colors.primaryText)
        }

        LazyColumn(
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            when (sectionKey) {
                "appearance" -> {
                    item {
                        SettingsSectionCard("Theme Mode") {
                            AppThemeMode.entries.forEach { mode ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { onSetThemeMode(mode) }
                                        .padding(vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    RadioButton(selected = uiState.prefs.themeMode == mode, onClick = { onSetThemeMode(mode) })
                                    Spacer(Modifier.width(8.dp))
                                    Text(mode.name.lowercase().replaceFirstChar { it.uppercase() }, color = colors.primaryText)
                                }
                            }
                        }
                    }
                }

                "library" -> {
                    item {
                        SettingsSectionCard("Quick Save Behavior") {
                            QuickSaveMode.entries.forEach { mode ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { onSetQuickSaveMode(mode) }
                                        .padding(vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    RadioButton(selected = uiState.prefs.quickSaveMode == mode, onClick = { onSetQuickSaveMode(mode) })
                                    Spacer(Modifier.width(8.dp))
                                    Column {
                                        Text(mode.label, style = MaterialTheme.typography.titleSmall, color = colors.primaryText)
                                        Text(mode.subtitle, style = MaterialTheme.typography.bodySmall, color = colors.secondaryText)
                                    }
                                }
                            }
                        }
                    }
                    item {
                        SettingsSectionCard("Default Layout Mode") {
                            LibraryViewMode.entries.forEach { mode ->
                                Row(
                                    modifier = Modifier.fillMaxWidth().clickable { onSetDefaultViewMode(mode) }.padding(vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    RadioButton(selected = uiState.prefs.defaultViewMode == mode, onClick = { onSetDefaultViewMode(mode) })
                                    Spacer(Modifier.width(8.dp))
                                    Text(mode.label, color = colors.primaryText)
                                }
                            }
                        }
                    }
                    item {
                        SettingsSectionCard("Customize Home Sections") {
                            HomeSection.entries.forEach { sec ->
                                val enabled = sec.key in uiState.prefs.visibleHomeSections
                                Row(
                                    modifier = Modifier.fillMaxWidth().clickable { onToggleHomeSection(sec.key) }.padding(vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Checkbox(checked = enabled, onCheckedChange = { onToggleHomeSection(sec.key) })
                                    Text(sec.title, color = colors.primaryText)
                                }
                            }
                        }
                    }
                    item {
                        SettingsSectionCard("Viewing History") {
                            SettingsToggleRow(
                                title = "Record Recently Viewed",
                                subtitle = "Local only inside Mono Save",
                                checked = uiState.prefs.viewingHistoryEnabled,
                                onCheckedChange = onSetViewingHistoryEnabled,
                            )
                            Spacer(Modifier.height(8.dp))
                            OutlinedButton(onClick = onClearViewingHistory, modifier = Modifier.fillMaxWidth()) {
                                Text("Clear Viewing History")
                            }
                        }
                    }
                }

                "organization" -> {
                    item {
                        SettingsSectionCard("On-Device Intelligence") {
                            SettingsToggleRow(
                                title = "Extract Screenshot Text (OCR)",
                                subtitle = "Search text inside screenshots offline via ML Kit",
                                checked = uiState.prefs.ocrEnabled,
                                onCheckedChange = onSetOcrEnabled,
                            )
                            HorizontalDivider(color = colors.border, modifier = Modifier.padding(vertical = 8.dp))
                            SettingsToggleRow(
                                title = "Automatic Categorization",
                                subtitle = "Use on-device image labeling & keyword rules",
                                checked = uiState.prefs.autoCategorizeEnabled,
                                onCheckedChange = onSetAutoCategorizeEnabled,
                            )
                            HorizontalDivider(color = colors.border, modifier = Modifier.padding(vertical = 8.dp))
                            SettingsToggleRow(
                                title = "Scheduled Background Folder Scan",
                                subtitle = "Scan linked SAF folders periodically via WorkManager",
                                checked = uiState.prefs.scheduledScanEnabled,
                                onCheckedChange = onSetScheduledScanEnabled,
                            )
                        }
                    }
                }

                "permissions" -> {
                    item {
                        SettingsSectionCard("Privacy-First Media Access") {
                            Text(
                                text = "Mono Save respects your privacy and never requests broad gallery permissions. Use Android's Photo Picker for one-off imports or grant persistent SAF access to specific Screenshots/Recordings folders.",
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.secondaryText,
                            )
                            Spacer(Modifier.height(12.dp))
                            Button(
                                onClick = onLinkFolder,
                                colors = ButtonDefaults.buttonColors(containerColor = colors.accent, contentColor = colors.onAccent),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Text("Link Screenshots / Recordings Folder")
                            }
                            Spacer(Modifier.height(8.dp))
                            OutlinedButton(onClick = onPickMedia, modifier = Modifier.fillMaxWidth()) {
                                Text("Import with Android Photo Picker")
                            }
                            if (uiState.prefs.linkedFolderUris.isNotEmpty()) {
                                Spacer(Modifier.height(12.dp))
                                Text("Linked Folders", style = MaterialTheme.typography.labelLarge)
                                uiState.prefs.linkedFolderUris.forEach { uriStr ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Text(
                                            text = Uri.parse(uriStr).lastPathSegment ?: uriStr,
                                            style = MaterialTheme.typography.bodySmall,
                                            modifier = Modifier.weight(1f),
                                        )
                                        IconButton(onClick = { onRemoveLinkedFolder(uriStr) }) {
                                            Icon(Icons.Filled.Delete, contentDescription = "Unlink folder", tint = TintCoral)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                "storage" -> {
                    item {
                        SettingsSectionCard("Local Storage Breakdown") {
                            Text(
                                text = "Used by Mono Save: ${Formatters.fileSize(uiState.stats?.storageUsedBytes ?: 0L)}",
                                style = MaterialTheme.typography.titleMedium,
                                color = colors.accent,
                            )
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = "Includes local link thumbnails, screenshot previews, and the Room FTS4 library database.",
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.secondaryText,
                            )
                            Spacer(Modifier.height(14.dp))
                            OutlinedButton(onClick = onClearThumbnailCache, modifier = Modifier.fillMaxWidth()) {
                                Text("Clear Cached Thumbnails")
                            }
                        }
                    }
                }

                "security" -> {
                    item {
                        SettingsSectionCard("Vault & App Lock") {
                            val hasPin = uiState.prefs.pinHash != null
                            Button(
                                onClick = { showPinSetupDialog = true },
                                colors = ButtonDefaults.buttonColors(containerColor = colors.accent, contentColor = colors.onAccent),
                                modifier = Modifier.fillMaxWidth().testTag("setup_pin_button"),
                            ) {
                                Icon(Icons.Filled.Lock, null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text(if (hasPin) "Change Security PIN" else "Set Security PIN")
                            }
                            if (hasPin) {
                                Spacer(Modifier.height(10.dp))
                                SettingsToggleRow(
                                    title = "Require Lock on App Launch",
                                    subtitle = "Protect the entire Mono Save library",
                                    checked = uiState.prefs.appLockEnabled,
                                    onCheckedChange = onSetAppLockEnabled,
                                )
                                HorizontalDivider(color = colors.border, modifier = Modifier.padding(vertical = 8.dp))
                                SettingsToggleRow(
                                    title = "Biometric Unlock",
                                    subtitle = "Allow fingerprint or face unlock",
                                    checked = uiState.prefs.biometricEnabled,
                                    onCheckedChange = onSetBiometricEnabled,
                                )
                                Spacer(Modifier.height(10.dp))
                                Text("Auto-Lock After Inactivity", style = MaterialTheme.typography.labelLarge)
                                listOf(0 to "Immediately", 60 to "1 minute", 300 to "5 minutes").forEach { (secs, label) ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth().clickable { onSetAutoLockSeconds(secs) },
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        RadioButton(selected = uiState.prefs.autoLockSeconds == secs, onClick = { onSetAutoLockSeconds(secs) })
                                        Text(label, color = colors.primaryText)
                                    }
                                }
                                Spacer(Modifier.height(8.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedButton(onClick = onLockVaultNow, modifier = Modifier.weight(1f)) { Text("Lock Vault Now") }
                                    OutlinedButton(onClick = onClearPin, modifier = Modifier.weight(1f)) { Text("Remove PIN", color = TintCoral) }
                                }
                            }
                        }
                    }
                }

                "backup" -> {
                    item {
                        SettingsSectionCard("Local ZIP Backup & Restore") {
                            Text(
                                text = "Create a portable versioned ZIP archive containing your links, notes, tags, collections, reminders, OCR text, and cached thumbnails.",
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.secondaryText,
                            )
                            Spacer(Modifier.height(14.dp))
                            Button(
                                onClick = onStartBackupZip,
                                colors = ButtonDefaults.buttonColors(containerColor = colors.accent, contentColor = colors.onAccent),
                                modifier = Modifier.fillMaxWidth().testTag("create_backup_button"),
                            ) {
                                Text("Create Backup (.zip)")
                            }
                            Spacer(Modifier.height(8.dp))
                            OutlinedButton(
                                onClick = onPickRestoreZip,
                                modifier = Modifier.fillMaxWidth().testTag("restore_backup_button"),
                            ) {
                                Text("Restore from Backup (.zip)")
                            }
                        }
                    }
                }

                "export" -> {
                    item {
                        SettingsSectionCard("Portable Library Export") {
                            Button(
                                onClick = onExportJson,
                                colors = ButtonDefaults.buttonColors(containerColor = colors.accent, contentColor = colors.onAccent),
                                modifier = Modifier.fillMaxWidth(),
                            ) { Text("Export as JSON") }
                            Spacer(Modifier.height(8.dp))
                            OutlinedButton(onClick = onExportCsv, modifier = Modifier.fillMaxWidth()) { Text("Export as CSV (Spreadsheet)") }
                            Spacer(Modifier.height(8.dp))
                            OutlinedButton(onClick = onExportHtml, modifier = Modifier.fillMaxWidth()) { Text("Export as HTML Bookmarks") }
                        }
                    }
                }

                else -> {
                    item {
                        SettingsSectionCard("Mono Save v1.0.0") {
                            Text("Save anything. Find everything.", style = MaterialTheme.typography.titleMedium, color = colors.accent)
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = "A private, offline-first personal digital library built with Kotlin, Jetpack Compose, Room FTS4, WorkManager, Android Keystore, BiometricPrompt, and on-device ML Kit.",
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.secondaryText,
                            )
                        }
                    }
                    item {
                        SettingsSectionCard("Open Source Licenses") {
                            val libs = listOf(
                                "AndroidX Jetpack Compose & Material 3 (Apache 2.0)",
                                "AndroidX Room & WorkManager & DataStore (Apache 2.0)",
                                "AndroidX Biometric & DocumentFile (Apache 2.0)",
                                "Kotlinx Coroutines & Serialization (Apache 2.0)",
                                "OkHttp & Coil Image Loading (Apache 2.0)",
                                "Google ML Kit Text Recognition & Image Labeling (Google APIs Terms)",
                            )
                            libs.forEach { lib ->
                                Text("• $lib", style = MaterialTheme.typography.bodySmall, color = colors.secondaryText, modifier = Modifier.padding(vertical = 3.dp))
                            }
                        }
                    }
                }
            }
        }
    }

    if (showPinSetupDialog) {
        var newPin by remember { mutableStateOf("") }
        var confirmPin by remember { mutableStateOf("") }
        var err by remember { mutableStateOf<String?>(null) }

        AlertDialog(
            onDismissRequest = { showPinSetupDialog = false },
            title = { Text("Configure Security PIN") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = newPin,
                        onValueChange = { if (it.length <= 8) { newPin = it; err = null } },
                        label = { Text("Enter 4–8 digit PIN") },
                        visualTransformation = PasswordVisualTransformation(),
                        singleLine = true,
                    )
                    OutlinedTextField(
                        value = confirmPin,
                        onValueChange = { if (it.length <= 8) { confirmPin = it; err = null } },
                        label = { Text("Confirm PIN") },
                        visualTransformation = PasswordVisualTransformation(),
                        singleLine = true,
                    )
                    if (err != null) Text(err!!, color = TintCoral, style = MaterialTheme.typography.bodySmall)
                }
            },
            confirmButton = {
                Button(onClick = {
                    when {
                        newPin.length < 4 -> err = "PIN must be at least 4 characters"
                        newPin != confirmPin -> err = "PINs do not match"
                        else -> {
                            onSetPin(newPin)
                            showPinSetupDialog = false
                        }
                    }
                }) { Text("Save PIN") }
            },
            dismissButton = { TextButton(onClick = { showPinSetupDialog = false }) { Text("Cancel") } },
        )
    }

    if (pendingBackupPreview != null) {
        val (_, preview) = pendingBackupPreview
        var overwriteDuplicates by remember { mutableStateOf(false) }

        AlertDialog(
            onDismissRequest = onDismissBackupPreview,
            title = { Text("Restore Backup Preview") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Backup created: ${Formatters.fullDate(preview.exportedAt)}", style = MaterialTheme.typography.bodySmall)
                    Text("Items in archive: ${preview.itemCount}")
                    Text("Collections: ${preview.collectionCount}")
                    Text("Reminders: ${preview.reminderCount}")
                    Text("Duplicates already in library: ${preview.duplicateCount}", color = colors.accent)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = overwriteDuplicates, onCheckedChange = { overwriteDuplicates = it })
                        Text("Overwrite existing matching items", style = MaterialTheme.typography.bodySmall)
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = { onConfirmRestore(overwriteDuplicates) },
                    enabled = preview.isCompatible,
                ) { Text("Restore Now") }
            },
            dismissButton = { TextButton(onClick = onDismissBackupPreview) { Text("Cancel") } },
        )
    }
}

@Composable
private fun SettingsSectionCard(
    title: String,
    content: @Composable () -> Unit,
) {
    val colors = MonoTheme.colors
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = colors.primarySurface,
        border = BorderStroke(1.dp, colors.border),
    ) {
        Column(modifier = Modifier.fillMaxWidth().padding(16.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium, color = colors.primaryText)
            Spacer(Modifier.height(10.dp))
            content()
        }
    }
}

@Composable
private fun SettingsToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    val colors = MonoTheme.colors
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleSmall, color = colors.primaryText)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = colors.secondaryText)
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
