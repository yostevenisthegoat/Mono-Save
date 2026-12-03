package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.ContentPaste
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.domain.model.CollectionInfo
import com.example.domain.model.PlatformType
import com.example.domain.model.ScreenshotCategories
import com.example.domain.model.SmartRule
import com.example.ui.QuickSaveDraft
import com.example.ui.theme.MonoTheme
import com.example.ui.theme.TintCoral

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun QuickSaveBottomSheet(
    draft: QuickSaveDraft,
    collections: List<CollectionInfo>,
    onUpdateDraft: ((QuickSaveDraft) -> QuickSaveDraft) -> Unit,
    onApplyClipboard: () -> Unit,
    onSubmit: () -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = MonoTheme.colors
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val selectableCollections = remember(collections) {
        collections.filter { !it.isSmart && it.id != "sys_archived" && it.id != "sys_favorites" }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = colors.primarySurface,
        contentColor = colors.primaryText,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .navigationBarsPadding(),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Filled.Bolt,
                    contentDescription = null,
                    tint = colors.accent,
                    modifier = Modifier.size(24.dp),
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = "Quick Save",
                    style = MaterialTheme.typography.headlineSmall,
                    color = colors.primaryText,
                )
                Spacer(Modifier.weight(1f))
                draft.recognizedPlatform?.let { platform ->
                    val (pIcon, pColor) = resolvePlatformVisual(platform)
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = colors.secondarySurface,
                        border = BorderStroke(1.dp, colors.border),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(pIcon, null, tint = pColor, modifier = Modifier.size(14.dp))
                            Spacer(Modifier.width(5.dp))
                            Text(platform.displayName, style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }
            }

            if (!draft.clipboardSuggestionUrl.isNullOrBlank()) {
                Spacer(Modifier.height(12.dp))
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = colors.accentContainer,
                    border = BorderStroke(1.dp, colors.accent.copy(alpha = 0.4f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onApplyClipboard() },
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(Icons.Filled.ContentPaste, null, tint = colors.accent, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Copied link detected",
                                style = MaterialTheme.typography.labelMedium,
                                color = colors.accent,
                            )
                            Text(
                                text = draft.clipboardSuggestionUrl,
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.primaryText,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        Text(
                            text = "Paste",
                            style = MaterialTheme.typography.labelLarge,
                            color = colors.accent,
                        )
                    }
                }
            }

            Spacer(Modifier.height(14.dp))
            OutlinedTextField(
                value = draft.urlText,
                onValueChange = { txt -> onUpdateDraft { it.copy(urlText = txt) } },
                label = { Text("Paste or enter URL") },
                placeholder = { Text("https://youtube.com/watch?v=...") },
                singleLine = true,
                isError = draft.errorMessage != null,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("quick_save_url_input"),
            )
            if (draft.errorMessage != null) {
                Text(
                    text = draft.errorMessage,
                    style = MaterialTheme.typography.bodySmall,
                    color = TintCoral,
                    modifier = Modifier.padding(top = 4.dp),
                )
            }

            Spacer(Modifier.height(10.dp))
            OutlinedTextField(
                value = draft.title,
                onValueChange = { txt -> onUpdateDraft { it.copy(title = txt) } },
                label = { Text("Title (optional — auto-fetched if blank)") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("quick_save_title_input"),
            )

            Spacer(Modifier.height(10.dp))
            OutlinedTextField(
                value = draft.notes,
                onValueChange = { txt -> onUpdateDraft { it.copy(notes = txt) } },
                label = { Text("Personal note (optional)") },
                minLines = 2,
                maxLines = 4,
                modifier = Modifier.fillMaxWidth(),
            )

            Spacer(Modifier.height(10.dp))
            OutlinedTextField(
                value = draft.tagsText,
                onValueChange = { txt -> onUpdateDraft { it.copy(tagsText = txt) } },
                label = { Text("Tags (comma separated)") },
                placeholder = { Text("desk setup, workspace, inspiration") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )

            Spacer(Modifier.height(14.dp))
            Text(
                text = "Save to Collections",
                style = MaterialTheme.typography.labelLarge,
                color = colors.secondaryText,
            )
            Spacer(Modifier.height(8.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                selectableCollections.forEach { col ->
                    val selected = col.id in draft.selectedCollectionIds
                    FilterChip(
                        selected = selected,
                        onClick = {
                            onUpdateDraft { current ->
                                val next = if (selected && current.selectedCollectionIds.size > 1) {
                                    current.selectedCollectionIds - col.id
                                } else {
                                    current.selectedCollectionIds + col.id
                                }
                                current.copy(selectedCollectionIds = next)
                            }
                        },
                        label = { Text(col.name) },
                    )
                }
            }

            Spacer(Modifier.height(18.dp))
            Button(
                onClick = onSubmit,
                enabled = !draft.isSaving,
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = colors.accent,
                    contentColor = colors.onAccent,
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("quick_save_submit_button"),
            ) {
                if (draft.isSaving) {
                    CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                } else {
                    Icon(Icons.Filled.Bolt, null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Save to Library", fontWeight = FontWeight.SemiBold)
                }
            }
            Spacer(Modifier.height(20.dp))
        }
    }
}

@Composable
fun CollectionEditorDialog(
    initial: CollectionInfo? = null,
    availableParents: List<CollectionInfo>,
    hasPinConfigured: Boolean,
    onSave: (
        name: String,
        description: String,
        iconKey: String,
        colorKey: String,
        parentId: String?,
        isPrivate: Boolean,
        smartRule: SmartRule?,
    ) -> Unit,
    onDismiss: () -> Unit,
) {
    var name by remember { mutableStateOf(initial?.name.orEmpty()) }
    var description by remember { mutableStateOf(initial?.description.orEmpty()) }
    var iconKey by remember { mutableStateOf(initial?.iconKey ?: "folder") }
    var colorKey by remember { mutableStateOf(initial?.colorKey ?: "lavender") }
    var parentId by remember { mutableStateOf(initial?.parentCollectionId) }
    var isPrivate by remember { mutableStateOf(initial?.isPrivate ?: false) }
    var isSmart by remember { mutableStateOf(initial?.isSmart ?: false) }
    var smartKeyword by remember { mutableStateOf(initial?.smartRule?.keyword.orEmpty()) }
    var smartCategory by remember { mutableStateOf(initial?.smartRule?.category.orEmpty()) }
    var smartPlatform by remember { mutableStateOf(initial?.smartRule?.platform) }

    val iconOptions = listOf("folder", "tech", "gaming", "travel", "food", "book", "play", "image", "lock")
    val colorOptions = listOf("lavender", "blue", "emerald", "amber", "coral", "violet", "pink", "orange")

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) "New Collection" else "Edit Collection") },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Collection name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("collection_name_input"),
                )
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("Description") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )

                Text("Icon & Color", style = MaterialTheme.typography.labelMedium)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    iconOptions.forEach { key ->
                        val (ic, _) = resolveCollectionVisual(key, colorKey)
                        FilterChip(
                            selected = iconKey == key,
                            onClick = { iconKey = key },
                            label = { Icon(ic, null, modifier = Modifier.size(18.dp)) },
                        )
                    }
                }
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    colorOptions.forEach { cKey ->
                        val (_, tint) = resolveCollectionVisual(iconKey, cKey)
                        FilterChip(
                            selected = colorKey == cKey,
                            onClick = { colorKey = cKey },
                            label = { Text(cKey.replaceFirstChar { it.uppercase() }, color = tint) },
                        )
                    }
                }

                if (availableParents.isNotEmpty() && !isSmart) {
                    Text("Parent Collection (Nested)", style = MaterialTheme.typography.labelMedium)
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        FilterChip(
                            selected = parentId == null,
                            onClick = { parentId = null },
                            label = { Text("Top-level") },
                        )
                        availableParents.filter { it.id != initial?.id && !it.isSmart }.forEach { p ->
                            FilterChip(
                                selected = parentId == p.id,
                                onClick = { parentId = p.id },
                                label = { Text(p.name) },
                            )
                        }
                    }
                }

                if (initial == null) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Smart Rule Collection", style = MaterialTheme.typography.bodyMedium)
                            Text("Auto-populate from filter rules", style = MaterialTheme.typography.bodySmall)
                        }
                        Switch(checked = isSmart, onCheckedChange = { isSmart = it; if (it) isPrivate = false })
                    }
                }

                if (isSmart) {
                    OutlinedTextField(
                        value = smartKeyword,
                        onValueChange = { smartKeyword = it },
                        label = { Text("Match keyword (optional)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Text("Category Filter", style = MaterialTheme.typography.labelMedium)
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        FilterChip(
                            selected = smartCategory.isBlank(),
                            onClick = { smartCategory = "" },
                            label = { Text("Any") },
                        )
                        ScreenshotCategories.all.take(10).forEach { cat ->
                            FilterChip(
                                selected = smartCategory == cat,
                                onClick = { smartCategory = cat },
                                label = { Text(cat) },
                            )
                        }
                    }
                    Text("Platform Filter", style = MaterialTheme.typography.labelMedium)
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        FilterChip(
                            selected = smartPlatform == null,
                            onClick = { smartPlatform = null },
                            label = { Text("Any") },
                        )
                        PlatformType.entries.forEach { p ->
                            FilterChip(
                                selected = smartPlatform == p,
                                onClick = { smartPlatform = p },
                                label = { Text(p.displayName) },
                            )
                        }
                    }
                }

                if (!isSmart) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(Icons.Filled.Lock, null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Private Encrypted Vault", style = MaterialTheme.typography.bodyMedium)
                            Text(
                                if (hasPinConfigured) "Require PIN or Biometrics" else "Set a PIN in Settings to lock",
                                style = MaterialTheme.typography.bodySmall,
                            )
                        }
                        Switch(checked = isPrivate, onCheckedChange = { isPrivate = it })
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val rule = if (isSmart) {
                        SmartRule(
                            keyword = smartKeyword.takeIf { it.isNotBlank() },
                            category = smartCategory.takeIf { it.isNotBlank() },
                            platform = smartPlatform,
                        )
                    } else null
                    onSave(name, description, if (isPrivate) "lock" else iconKey, colorKey, parentId, isPrivate, rule)
                },
                enabled = name.isNotBlank(),
            ) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        },
    )
}
