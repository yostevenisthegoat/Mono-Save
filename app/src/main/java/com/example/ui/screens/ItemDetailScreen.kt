package com.example.ui.screens

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Alarm
import androidx.compose.material.icons.filled.Archive
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.data.local.ReminderEntity
import com.example.domain.model.AvailabilityStatus
import com.example.domain.model.ItemType
import com.example.domain.model.SavedItem
import com.example.domain.model.ScreenshotCategories
import com.example.domain.model.SimilaritySuggestion
import com.example.ui.MonoSaveUiState
import com.example.ui.components.Formatters
import com.example.ui.components.ItemThumbnail
import com.example.ui.components.resolveCollectionVisual
import com.example.ui.components.resolvePlatformVisual
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.MonoTheme
import com.example.ui.theme.TintAmber
import com.example.ui.theme.TintCoral
import com.example.ui.theme.TintEmerald
import java.util.concurrent.TimeUnit

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ItemDetailScreen(
    item: SavedItem?,
    uiState: MonoSaveUiState,
    similarItems: List<SimilaritySuggestion>,
    reminders: List<ReminderEntity>,
    onBack: () -> Unit,
    onMarkViewed: (String) -> Unit,
    onOpenRelatedItem: (String) -> Unit,
    onToggleFavorite: (String) -> Unit,
    onTogglePinned: (String) -> Unit,
    onToggleArchive: (String) -> Unit,
    onToggleReadOrWatched: (String) -> Unit,
    onDeleteItem: (String) -> Unit,
    onUpdateDetails: (
        itemId: String,
        title: String,
        description: String,
        notes: String,
        category: String,
        manualCategoryChanged: Boolean,
        tags: List<String>,
        collectionIds: List<String>,
    ) -> Unit,
    onCheckAvailability: (String) -> Unit,
    onRerunClassification: (String) -> Unit,
    onAddReminder: (itemId: String, title: String, note: String, triggerAtMillis: Long) -> Unit,
    onToggleReminderDone: (String, Boolean) -> Unit,
    onDeleteReminder: (String) -> Unit,
    onVerifyPin: (String) -> Boolean,
    onRequestBiometricUnlock: () -> Unit,
    onNotify: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MonoTheme.colors
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current

    if (item == null) {
        Box(modifier = modifier.fillMaxSize().background(colors.background), contentAlignment = Alignment.Center) {
            Text("Item not found", color = colors.secondaryText)
        }
        return
    }

    LaunchedEffect(item.id) {
        onMarkViewed(item.id)
    }

    if (item.isLockedRedacted) {
        Column(modifier = modifier.fillMaxSize().background(colors.background)) {
            IconButton(onClick = onBack, modifier = Modifier.padding(8.dp)) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = colors.primaryText)
            }
            VaultUnlockGate(
                hasPin = uiState.prefs.pinHash != null,
                biometricEnabled = uiState.prefs.biometricEnabled,
                onVerifyPin = onVerifyPin,
                onRequestBiometric = onRequestBiometricUnlock,
            )
        }
        return
    }

    var showEditDialog by remember { mutableStateOf(false) }
    var showCollectionsDialog by remember { mutableStateOf(false) }
    var showReminderDialog by remember { mutableStateOf(false) }
    var showOverflowMenu by remember { mutableStateOf(false) }

    val notificationLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        if (granted) showReminderDialog = true
        else onNotify("Enable notifications to receive scheduled reminders")
    }

    val (platformIcon, platformColor) = resolvePlatformVisual(item.platform)
    val primaryCol = uiState.collections.find { it.id in item.collectionIds }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(colors.background),
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState()),
        ) {
            // Hero Image Banner with overlay controls (matches Image 2 Screen 6)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(236.dp),
            ) {
                ItemThumbnail(
                    item = item,
                    modifier = Modifier.fillMaxSize(),
                    cornerRadius = 0.dp,
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                listOf(
                                    Color.Black.copy(alpha = 0.55f),
                                    Color.Transparent,
                                    colors.background,
                                ),
                            ),
                        ),
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Surface(
                        onClick = onBack,
                        shape = CircleShape,
                        color = Color.Black.copy(alpha = 0.55f),
                        modifier = Modifier.size(44.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = Color.White)
                        }
                    }
                    Spacer(Modifier.weight(1f))
                    Surface(
                        onClick = { showEditDialog = true },
                        shape = CircleShape,
                        color = Color.Black.copy(alpha = 0.55f),
                        modifier = Modifier.size(44.dp).testTag("detail_edit_button"),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(Icons.Filled.Edit, contentDescription = "Edit details", tint = Color.White, modifier = Modifier.size(20.dp))
                        }
                    }
                    Spacer(Modifier.width(8.dp))
                    Surface(
                        onClick = {
                            val shareText = item.url ?: item.title
                            val intent = Intent(Intent.ACTION_SEND).apply {
                                type = "text/plain"
                                putExtra(Intent.EXTRA_TEXT, shareText)
                            }
                            context.startActivity(Intent.createChooser(intent, "Share from Mono Save"))
                        },
                        shape = CircleShape,
                        color = Color.Black.copy(alpha = 0.55f),
                        modifier = Modifier.size(44.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(Icons.Filled.Share, contentDescription = "Share", tint = Color.White, modifier = Modifier.size(20.dp))
                        }
                    }
                    Spacer(Modifier.width(8.dp))
                    Box {
                        Surface(
                            onClick = { showOverflowMenu = true },
                            shape = CircleShape,
                            color = Color.Black.copy(alpha = 0.55f),
                            modifier = Modifier.size(44.dp),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(Icons.Filled.MoreVert, contentDescription = "More", tint = Color.White, modifier = Modifier.size(20.dp))
                            }
                        }
                        DropdownMenu(expanded = showOverflowMenu, onDismissRequest = { showOverflowMenu = false }) {
                            DropdownMenuItem(
                                text = { Text(if (item.isPinned) "Unpin from Home" else "Pin to Home") },
                                onClick = { showOverflowMenu = false; onTogglePinned(item.id) },
                            )
                            DropdownMenuItem(
                                text = { Text(if (item.isArchived) "Unarchive" else "Archive") },
                                onClick = { showOverflowMenu = false; onToggleArchive(item.id) },
                            )
                            if (item.itemType != ItemType.LINK) {
                                DropdownMenuItem(
                                    text = { Text("Re-run Classification & OCR") },
                                    onClick = { showOverflowMenu = false; onRerunClassification(item.id) },
                                )
                            }
                            DropdownMenuItem(
                                text = { Text("Delete", color = TintCoral) },
                                onClick = {
                                    showOverflowMenu = false
                                    onDeleteItem(item.id)
                                    onBack()
                                },
                            )
                        }
                    }
                }
            }

            Column(
                modifier = Modifier.padding(horizontal = 18.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Text(
                    text = item.title,
                    style = MaterialTheme.typography.headlineMedium,
                    color = colors.primaryText,
                )

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(platformIcon, null, tint = platformColor, modifier = Modifier.size(16.dp))
                    Text(
                        text = "${item.platform.displayName} • ${Formatters.relativeTime(item.createdAt)}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.secondaryText,
                    )
                    Spacer(Modifier.weight(1f))
                    if (item.itemType == ItemType.LINK) {
                        val badgeColor = when (item.availabilityStatus) {
                            AvailabilityStatus.AVAILABLE -> TintEmerald
                            AvailabilityStatus.UNAVAILABLE -> TintCoral
                            AvailabilityStatus.NETWORK_ERROR -> TintAmber
                            AvailabilityStatus.NOT_CHECKED -> colors.secondaryText
                        }
                        Surface(
                            onClick = { onCheckAvailability(item.id) },
                            shape = RoundedCornerShape(50),
                            color = badgeColor.copy(alpha = 0.14f),
                            border = BorderStroke(1.dp, badgeColor.copy(alpha = 0.4f)),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(item.availabilityStatus.label, style = MaterialTheme.typography.labelSmall, color = badgeColor)
                                Spacer(Modifier.width(4.dp))
                                Icon(Icons.Filled.Refresh, contentDescription = "Recheck link", tint = badgeColor, modifier = Modifier.size(12.dp))
                            }
                        }
                    }
                }

                if (item.description.isNotBlank()) {
                    Text(
                        text = item.description,
                        style = MaterialTheme.typography.bodyLarge,
                        color = colors.secondaryText,
                    )
                }

                // Category & Tags Pills
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Surface(
                        onClick = { showEditDialog = true },
                        shape = RoundedCornerShape(50),
                        color = colors.accentContainer,
                    ) {
                        Text(
                            text = item.category,
                            style = MaterialTheme.typography.labelLarge,
                            color = colors.accent,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        )
                    }
                    item.tags.forEach { tag ->
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = colors.secondarySurface,
                            border = BorderStroke(1.dp, colors.border),
                        ) {
                            Text(
                                text = tag,
                                style = MaterialTheme.typography.labelMedium,
                                color = colors.primaryText,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            )
                        }
                    }
                }

                // Metadata Card: Original URL + Collection (matches Image 2 Screen 6)
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = colors.primarySurface,
                    border = BorderStroke(1.dp, colors.border),
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        if (!item.url.isNullOrBlank()) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("Original URL", style = MaterialTheme.typography.labelSmall, color = colors.secondaryText)
                                    Text(
                                        text = item.url,
                                        style = MaterialTheme.typography.bodyMedium.copy(fontFamily = MonoFontFamily),
                                        color = colors.primaryText,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                                IconButton(
                                    onClick = {
                                        clipboard.setText(AnnotatedString(item.url))
                                        onNotify("Link copied to clipboard")
                                    },
                                ) {
                                    Icon(Icons.Filled.ContentCopy, contentDescription = "Copy URL", tint = colors.accent)
                                }
                            }
                            HorizontalDivider(color = colors.border)
                        }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { showCollectionsDialog = true },
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            val (cIcon, cTint) = primaryCol?.let { resolveCollectionVisual(it.iconKey, it.colorKey) }
                                ?: resolveCollectionVisual("inbox", "lavender")
                            Icon(cIcon, null, tint = cTint, modifier = Modifier.size(20.dp))
                            Spacer(Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Collection", style = MaterialTheme.typography.labelSmall, color = colors.secondaryText)
                                Text(primaryCol?.name ?: "Inbox", style = MaterialTheme.typography.titleSmall, color = colors.primaryText)
                            }
                            Text("Change", style = MaterialTheme.typography.labelMedium, color = colors.accent)
                        }
                    }
                }

                // Read / Watch Status Toggle
                if (item.itemType == ItemType.LINK) {
                    Surface(
                        onClick = { onToggleReadOrWatched(item.id) },
                        shape = RoundedCornerShape(14.dp),
                        color = colors.primarySurface,
                        border = BorderStroke(1.dp, colors.border),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                imageVector = Icons.Filled.CheckCircle,
                                contentDescription = null,
                                tint = if (item.isReadOrWatched) TintEmerald else colors.secondaryText,
                            )
                            Spacer(Modifier.width(10.dp))
                            Text(
                                text = if (item.isReadOrWatched) "Marked as Read / Watched" else "Mark as Read / Watched",
                                style = MaterialTheme.typography.titleSmall,
                                color = colors.primaryText,
                            )
                        }
                    }
                }

                // Personal Notes Card
                Surface(
                    onClick = { showEditDialog = true },
                    shape = RoundedCornerShape(16.dp),
                    color = colors.primarySurface,
                    border = BorderStroke(1.dp, colors.border),
                ) {
                    Column(modifier = Modifier.fillMaxWidth().padding(14.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("Personal Notes", style = MaterialTheme.typography.titleSmall, color = colors.primaryText, modifier = Modifier.weight(1f))
                            Text("Edit", style = MaterialTheme.typography.labelMedium, color = colors.accent)
                        }
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = item.notes.ifBlank { "Tap to add a personal note, quote, or context..." },
                            style = MaterialTheme.typography.bodyMedium,
                            color = if (item.notes.isBlank()) colors.disabledText else colors.primaryText,
                        )
                    }
                }

                // OCR Text Section for Screenshots
                if (item.ocrText.isNotBlank()) {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = colors.primarySurface,
                        border = BorderStroke(1.dp, colors.border),
                    ) {
                        Column(modifier = Modifier.fillMaxWidth().padding(14.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Filled.AutoAwesome, null, tint = colors.accent, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Extracted OCR Text", style = MaterialTheme.typography.titleSmall, color = colors.primaryText, modifier = Modifier.weight(1f))
                                TextButton(onClick = {
                                    clipboard.setText(AnnotatedString(item.ocrText))
                                    onNotify("OCR text copied")
                                }) {
                                    Text("Copy")
                                }
                            }
                            Text(
                                text = item.ocrText,
                                style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                                color = colors.secondaryText,
                            )
                        }
                    }
                }

                // Reminders Section
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = colors.primarySurface,
                    border = BorderStroke(1.dp, colors.border),
                ) {
                    Column(modifier = Modifier.fillMaxWidth().padding(14.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.Alarm, null, tint = colors.accent, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Reminders", style = MaterialTheme.typography.titleSmall, color = colors.primaryText, modifier = Modifier.weight(1f))
                            TextButton(onClick = {
                                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                                    ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
                                ) {
                                    notificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                } else {
                                    showReminderDialog = true
                                }
                            }) {
                                Text("+ Add")
                            }
                        }
                        if (reminders.isEmpty()) {
                            Text("No reminders scheduled for this item.", style = MaterialTheme.typography.bodySmall, color = colors.secondaryText)
                        } else {
                            reminders.forEach { rem ->
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = Formatters.fullDate(rem.triggerAtMillis),
                                            style = MaterialTheme.typography.labelMedium,
                                            color = if (rem.isCompleted) colors.disabledText else colors.primaryText,
                                        )
                                        if (rem.note.isNotBlank()) {
                                            Text(rem.note, style = MaterialTheme.typography.bodySmall, color = colors.secondaryText)
                                        }
                                    }
                                    TextButton(onClick = { onToggleReminderDone(rem.id, !rem.isCompleted) }) {
                                        Text(if (rem.isCompleted) "Done" else "Complete")
                                    }
                                    IconButton(onClick = { onDeleteReminder(rem.id) }) {
                                        Icon(Icons.Filled.Delete, contentDescription = "Delete reminder", tint = TintCoral, modifier = Modifier.size(18.dp))
                                    }
                                }
                            }
                        }
                    }
                }

                // Similar Content Suggestions ("These items might belong together")
                if (similarItems.isNotEmpty()) {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = colors.primarySurface,
                        border = BorderStroke(1.dp, colors.border),
                    ) {
                        Column(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("These items might belong together", style = MaterialTheme.typography.titleSmall, color = colors.primaryText)
                            similarItems.forEach { suggestion ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { onOpenRelatedItem(suggestion.item.id) }
                                        .padding(vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    ItemThumbnail(item = suggestion.item, modifier = Modifier.size(42.dp), cornerRadius = 8.dp)
                                    Spacer(Modifier.width(10.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(suggestion.item.title, style = MaterialTheme.typography.labelLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        Text(suggestion.reason, style = MaterialTheme.typography.bodySmall, color = colors.secondaryText)
                                    }
                                }
                            }
                        }
                    }
                }

                Spacer(Modifier.height(12.dp))
            }
        }

        // Bottom Action Bar matching Image 2 Screen 6 (Open, Share, Add to, Favorite, More)
        var showBottomMoreMenu by remember { mutableStateOf(false) }
        Surface(
            color = colors.primarySurface,
            border = BorderStroke(1.dp, colors.border),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
            ) {
                DetailActionButton(
                    icon = Icons.AutoMirrored.Filled.OpenInNew,
                    label = "Open",
                    onClick = {
                        val targetUri = item.url ?: item.mediaUri
                        if (targetUri != null) {
                            runCatching {
                                val intent = Intent(Intent.ACTION_VIEW, Uri.parse(targetUri)).apply {
                                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                }
                                context.startActivity(intent)
                            }.onFailure { onNotify("No app available to open this item") }
                        } else {
                            onNotify("No external URL or media URI attached")
                        }
                    },
                )
                DetailActionButton(
                    icon = Icons.Filled.Share,
                    label = "Share",
                    onClick = {
                        val intent = Intent(Intent.ACTION_SEND).apply {
                            type = "text/plain"
                            putExtra(Intent.EXTRA_TEXT, item.url ?: item.title)
                        }
                        context.startActivity(Intent.createChooser(intent, "Share"))
                    },
                )
                DetailActionButton(
                    icon = Icons.Filled.Add,
                    label = "Add to",
                    onClick = { showCollectionsDialog = true },
                )
                DetailActionButton(
                    icon = if (item.isFavorite) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                    label = "Favorite",
                    tint = if (item.isFavorite) TintCoral else colors.primaryText,
                    onClick = { onToggleFavorite(item.id) },
                )
                Box {
                    DetailActionButton(
                        icon = Icons.Filled.MoreVert,
                        label = "More",
                        tint = colors.primaryText,
                        onClick = { showBottomMoreMenu = true },
                    )
                    DropdownMenu(
                        expanded = showBottomMoreMenu,
                        onDismissRequest = { showBottomMoreMenu = false },
                    ) {
                        DropdownMenuItem(
                            text = { Text(if (item.isPinned) "Unpin from Home" else "Pin to Home") },
                            onClick = { showBottomMoreMenu = false; onTogglePinned(item.id) },
                        )
                        DropdownMenuItem(
                            text = { Text("Schedule Reminder") },
                            onClick = {
                                showBottomMoreMenu = false
                                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                                    ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
                                ) {
                                    notificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                } else {
                                    showReminderDialog = true
                                }
                            },
                        )
                        DropdownMenuItem(
                            text = { Text(if (item.isArchived) "Unarchive" else "Archive") },
                            onClick = { showBottomMoreMenu = false; onToggleArchive(item.id) },
                        )
                        if (item.itemType != ItemType.LINK) {
                            DropdownMenuItem(
                                text = { Text("Re-run Classification & OCR") },
                                onClick = { showBottomMoreMenu = false; onRerunClassification(item.id) },
                            )
                        }
                        DropdownMenuItem(
                            text = { Text("Delete", color = TintCoral) },
                            onClick = {
                                showBottomMoreMenu = false
                                onDeleteItem(item.id)
                                onBack()
                            },
                        )
                    }
                }
            }
        }
    }

    if (showEditDialog) {
        EditItemDetailsDialog(
            item = item,
            onSave = { title, desc, notes, category, tags ->
                onUpdateDetails(
                    item.id,
                    title,
                    desc,
                    notes,
                    category,
                    category != item.category,
                    tags,
                    item.collectionIds,
                )
                showEditDialog = false
            },
            onDismiss = { showEditDialog = false },
        )
    }

    if (showCollectionsDialog) {
        val editableCols = uiState.collections.filter { !it.isSmart && it.id != "sys_favorites" && it.id != "sys_archived" }
        var selectedCols by remember(item) { mutableStateOf(item.collectionIds.toSet()) }
        AlertDialog(
            onDismissRequest = { showCollectionsDialog = false },
            title = { Text("Collections") },
            text = {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    editableCols.forEach { col ->
                        val active = col.id in selectedCols
                        FilterChip(
                            selected = active,
                            onClick = {
                                selectedCols = if (active && selectedCols.size > 1) selectedCols - col.id else selectedCols + col.id
                            },
                            label = { Text(col.name) },
                        )
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    onUpdateDetails(
                        item.id, item.title, item.description, item.notes, item.category, false, item.tags, selectedCols.toList(),
                    )
                    showCollectionsDialog = false
                }) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { showCollectionsDialog = false }) { Text("Cancel") } },
        )
    }

    if (showReminderDialog) {
        AddReminderDialog(
            defaultTitle = item.title,
            onSave = { note, triggerAt ->
                onAddReminder(item.id, item.title, note, triggerAt)
                showReminderDialog = false
            },
            onDismiss = { showReminderDialog = false },
        )
    }
}

@Composable
private fun DetailActionButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    tint: Color = MonoTheme.colors.primaryText,
    onClick: () -> Unit,
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 4.dp),
    ) {
        Icon(icon, contentDescription = label, tint = tint, modifier = Modifier.size(22.dp))
        Spacer(Modifier.height(3.dp))
        Text(label, style = MaterialTheme.typography.labelSmall, color = MonoTheme.colors.secondaryText)
    }
}

@Composable
private fun EditItemDetailsDialog(
    item: SavedItem,
    onSave: (String, String, String, String, List<String>) -> Unit,
    onDismiss: () -> Unit,
) {
    var title by remember { mutableStateOf(item.title) }
    var description by remember { mutableStateOf(item.description) }
    var notes by remember { mutableStateOf(item.notes) }
    var category by remember { mutableStateOf(item.category) }
    var tagsText by remember { mutableStateOf(item.tags.joinToString(", ")) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Edit Details") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Title") })
                OutlinedTextField(value = description, onValueChange = { description = it }, label = { Text("Description") }, maxLines = 3)
                OutlinedTextField(value = notes, onValueChange = { notes = it }, label = { Text("Personal Notes") }, minLines = 2, maxLines = 4)
                OutlinedTextField(value = tagsText, onValueChange = { tagsText = it }, label = { Text("Tags (comma separated)") })
                Text("Category", style = MaterialTheme.typography.labelMedium)
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    ScreenshotCategories.all.forEach { cat ->
                        FilterChip(selected = category == cat, onClick = { category = cat }, label = { Text(cat) })
                    }
                }
            }
        },
        confirmButton = {
            Button(onClick = {
                val parsedTags = tagsText.split(",").map { it.trim() }.filter { it.isNotBlank() }
                onSave(title, description, notes, category, parsedTags)
            }) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}

@Composable
private fun AddReminderDialog(
    defaultTitle: String,
    onSave: (note: String, triggerAtMillis: Long) -> Unit,
    onDismiss: () -> Unit,
) {
    var note by remember { mutableStateOf("") }
    var selectedOffsetHours by remember { mutableLongStateOf(24L) }

    val presets = listOf(
        1L to "In 1 hour",
        4L to "Later today",
        24L to "Tomorrow",
        72L to "In 3 days",
        168L to "Next week",
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Schedule Reminder") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(defaultTitle, style = MaterialTheme.typography.labelLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    presets.forEach { (hours, label) ->
                        FilterChip(
                            selected = selectedOffsetHours == hours,
                            onClick = { selectedOffsetHours = hours },
                            label = { Text(label) },
                        )
                    }
                }
                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text("Reminder description (e.g. Watch tonight)") },
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = {
            Button(onClick = {
                val trigger = System.currentTimeMillis() + TimeUnit.HOURS.toMillis(selectedOffsetHours)
                onSave(note, trigger)
            }) { Text("Set Reminder") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}
