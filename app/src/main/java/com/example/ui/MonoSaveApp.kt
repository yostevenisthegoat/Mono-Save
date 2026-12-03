package com.example.ui

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Article
import androidx.compose.material.icons.filled.Archive
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.CollectionsBookmark
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.PlayCircleFilled
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.CollectionsBookmark
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import com.example.MonoSaveApplication
import com.example.domain.model.BuiltInCollections
import com.example.domain.model.CollectionInfo
import com.example.ui.components.CollectionEditorDialog
import com.example.ui.components.Formatters
import com.example.ui.components.MonoBrandMark
import com.example.ui.components.QuickSaveBottomSheet
import com.example.ui.navigation.CollectionDetailRoute
import com.example.ui.navigation.CollectionsRoute
import com.example.ui.navigation.HomeRoute
import com.example.ui.navigation.ItemDetailRoute
import com.example.ui.navigation.ScreenshotsRoute
import com.example.ui.navigation.SearchRoute
import com.example.ui.navigation.SettingsDetailRoute
import com.example.ui.navigation.SettingsRoute
import com.example.ui.navigation.StatisticsRoute
import com.example.ui.navigation.TimelineRoute
import com.example.ui.navigation.TopDestination
import com.example.ui.screens.CollectionDetailScreen
import com.example.ui.screens.CollectionsScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.ItemDetailScreen
import com.example.ui.screens.ScreenshotsScreen
import com.example.ui.screens.SearchScreen
import com.example.ui.screens.SettingsDetailScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.StatisticsScreen
import com.example.ui.screens.TimelineScreen
import com.example.ui.screens.VaultUnlockGate
import com.example.ui.theme.MonoSaveTheme
import com.example.ui.theme.MonoTheme

@Composable
fun MonoSaveApp(
    viewModel: MonoSaveViewModel,
    pendingOpenItemId: String?,
    onConsumedOpenItemId: () -> Unit,
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val quickSaveVisible by viewModel.quickSaveSheetVisible.collectAsStateWithLifecycle()
    val quickSaveDraft by viewModel.quickSaveDraft.collectAsStateWithLifecycle()
    val searchState by viewModel.searchState.collectAsStateWithLifecycle()
    val pendingBackupPreview by viewModel.pendingBackupPreview.collectAsStateWithLifecycle()

    val context = LocalContext.current
    val activity = context as? FragmentActivity
    val cryptoManager = (context.applicationContext as MonoSaveApplication).vaultCryptoManager

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(uiState.statusMessage) {
        val msg = uiState.statusMessage ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(msg)
        viewModel.clearStatusMessage()
    }

    // Activity Result Launchers (Zero-permission Photo Picker + SAF Folder + SAF Backup/Export)
    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(maxItems = 25),
    ) { uris ->
        if (uris.isNotEmpty()) {
            viewModel.importSharedImages(uris)
        }
    }

    val folderPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree(),
    ) { uri: Uri? ->
        if (uri != null) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION,
                )
            }
            viewModel.addLinkedFolder(uri)
        }
    }

    val createBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/zip"),
    ) { uri ->
        if (uri != null) viewModel.createZipBackup(uri)
    }

    val restoreBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri != null) viewModel.inspectBackupZip(uri)
    }

    val exportJsonLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json"),
    ) { uri -> if (uri != null) viewModel.exportJson(uri) }

    val exportCsvLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/csv"),
    ) { uri -> if (uri != null) viewModel.exportCsv(uri) }

    val exportHtmlLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/html"),
    ) { uri -> if (uri != null) viewModel.exportHtml(uri) }

    var showCollectionEditor by remember { mutableStateOf(false) }
    var editingCollection by remember { mutableStateOf<CollectionInfo?>(null) }

    val triggerBiometric: () -> Unit = {
        if (activity != null && cryptoManager.canUseBiometrics(activity)) {
            cryptoManager.authenticateBiometric(
                activity = activity,
                title = "Unlock Mono Save",
                subtitle = "Authenticate to access protected content",
                onSuccess = { viewModel.unlockWithBiometric() },
                onError = { err -> viewModel.showMessage(err) },
            )
        } else {
            viewModel.showMessage("Biometric authentication unavailable on this device")
        }
    }

    MonoSaveTheme(themeMode = uiState.prefs.themeMode) {
        val colors = MonoTheme.colors

        if (uiState.isAppLocked) {
            Surface(modifier = Modifier.fillMaxSize(), color = colors.background) {
                Box(modifier = Modifier.statusBarsPadding().navigationBarsPadding()) {
                    VaultUnlockGate(
                        hasPin = uiState.prefs.pinHash != null,
                        biometricEnabled = uiState.prefs.biometricEnabled,
                        onVerifyPin = { viewModel.verifyPinAndUnlock(it) },
                        onRequestBiometric = triggerBiometric,
                    )
                }
            }
            return@MonoSaveTheme
        }

        val navController = rememberNavController()
        val backStackEntry by navController.currentBackStackEntryAsState()
        val currentDestination = backStackEntry?.destination

        LaunchedEffect(pendingOpenItemId) {
            if (!pendingOpenItemId.isNullOrBlank()) {
                navController.navigate(ItemDetailRoute(pendingOpenItemId))
                onConsumedOpenItemId()
            }
        }

        val currentTopDest = when {
            currentDestination?.hasRoute<HomeRoute>() == true -> TopDestination.HOME
            currentDestination?.hasRoute<CollectionsRoute>() == true -> TopDestination.COLLECTIONS
            currentDestination?.hasRoute<CollectionDetailRoute>() == true -> TopDestination.COLLECTIONS
            currentDestination?.hasRoute<TimelineRoute>() == true -> TopDestination.TIMELINE
            currentDestination?.hasRoute<ScreenshotsRoute>() == true -> TopDestination.SCREENSHOTS
            currentDestination?.hasRoute<SettingsRoute>() == true -> TopDestination.SETTINGS
            currentDestination?.hasRoute<SettingsDetailRoute>() == true -> TopDestination.SETTINGS
            else -> null
        }

        val showTopLevelNav = currentDestination?.hasRoute<ItemDetailRoute>() != true &&
            currentDestination?.hasRoute<SearchRoute>() != true &&
            currentDestination?.hasRoute<StatisticsRoute>() != true &&
            currentDestination?.hasRoute<SettingsDetailRoute>() != true

        fun navigateTopLevel(dest: TopDestination) {
            val targetRoute: Any = when (dest) {
                TopDestination.HOME -> HomeRoute
                TopDestination.COLLECTIONS -> CollectionsRoute
                TopDestination.TIMELINE -> TimelineRoute
                TopDestination.SCREENSHOTS -> ScreenshotsRoute
                TopDestination.SETTINGS -> SettingsRoute
            }
            navController.navigate(targetRoute) {
                popUpTo(navController.graph.findStartDestination().id) {
                    saveState = true
                }
                launchSingleTop = true
                restoreState = true
            }
        }

        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .background(colors.background),
        ) {
            val isTabletRail = maxWidth >= 840.dp

            Scaffold(
                containerColor = colors.background,
                contentWindowInsets = WindowInsets(0, 0, 0, 0),
                snackbarHost = { SnackbarHost(snackbarHostState) },
                bottomBar = {
                    if (!isTabletRail && showTopLevelNav) {
                        MonoBottomNavBar(
                            current = currentTopDest ?: TopDestination.HOME,
                            onSelect = ::navigateTopLevel,
                        )
                    }
                },
            ) { innerPadding ->
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                        .statusBarsPadding(),
                ) {
                    if (isTabletRail && showTopLevelNav) {
                        MonoTabletSidebar(
                            current = currentTopDest ?: TopDestination.HOME,
                            uiState = uiState,
                            onSelect = ::navigateTopLevel,
                            onOpenCollection = { colId -> navController.navigate(CollectionDetailRoute(colId)) },
                            onOpenLicenses = { navController.navigate(SettingsDetailRoute("about")) },
                        )
                    }

                    NavHost(
                        navController = navController,
                        startDestination = HomeRoute,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .let { mod ->
                                if (isTabletRail || !showTopLevelNav) mod.navigationBarsPadding() else mod
                            },
                    ) {
                        composable<HomeRoute> {
                            HomeScreen(
                                uiState = uiState,
                                onOpenQuickSave = { viewModel.openQuickSave() },
                                onOpenSearch = { q -> navController.navigate(SearchRoute(q)) },
                                onOpenItem = { id -> navController.navigate(ItemDetailRoute(id)) },
                                onOpenCollection = { colId -> navController.navigate(CollectionDetailRoute(colId)) },
                                onOpenCollectionsTab = { navigateTopLevel(TopDestination.COLLECTIONS) },
                                onOpenScreenshotsTab = { navigateTopLevel(TopDestination.SCREENSHOTS) },
                                onOpenStatistics = { navController.navigate(StatisticsRoute) },
                                onCreateCollectionClick = {
                                    editingCollection = null
                                    showCollectionEditor = true
                                },
                                onPickScreenshots = {
                                    photoPickerLauncher.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageAndVideo),
                                    )
                                },
                                onToggleFavorite = viewModel::toggleFavorite,
                                onToggleArchive = viewModel::toggleArchived,
                                onDeleteItem = viewModel::deleteItem,
                            )
                        }

                        composable<CollectionsRoute> {
                            CollectionsScreen(
                                uiState = uiState,
                                onOpenCollection = { colId -> navController.navigate(CollectionDetailRoute(colId)) },
                                onCreateCollection = {
                                    editingCollection = null
                                    showCollectionEditor = true
                                },
                                onEditCollection = { col ->
                                    editingCollection = col
                                    showCollectionEditor = true
                                },
                                onDeleteCollection = viewModel::deleteCustomCollection,
                            )
                        }

                        composable<CollectionDetailRoute> { entry ->
                            val route = entry.toRoute<CollectionDetailRoute>()
                            val col = uiState.collections.find { it.id == route.collectionId }
                            val items = col?.let { viewModel.getItemsForCollection(it) }.orEmpty()
                            CollectionDetailScreen(
                                collectionId = route.collectionId,
                                uiState = uiState,
                                items = items,
                                onBack = { navController.popBackStack() },
                                onOpenItem = { id -> navController.navigate(ItemDetailRoute(id)) },
                                onOpenCollection = { colId -> navController.navigate(CollectionDetailRoute(colId)) },
                                onToggleFavorite = viewModel::toggleFavorite,
                                onToggleArchive = viewModel::toggleArchived,
                                onDeleteItem = viewModel::deleteItem,
                                onBulkMove = viewModel::bulkMoveToCollection,
                                onBulkArchive = viewModel::bulkArchive,
                                onBulkDelete = viewModel::bulkDelete,
                                onVerifyPin = viewModel::verifyPinAndUnlock,
                                onRequestBiometricUnlock = triggerBiometric,
                            )
                        }

                        composable<TimelineRoute> {
                            TimelineScreen(
                                uiState = uiState,
                                onOpenItem = { id -> navController.navigate(ItemDetailRoute(id)) },
                                onToggleFavorite = viewModel::toggleFavorite,
                                onToggleArchive = viewModel::toggleArchived,
                                onDeleteItem = viewModel::deleteItem,
                            )
                        }

                        composable<ScreenshotsRoute> {
                            ScreenshotsScreen(
                                uiState = uiState,
                                onOpenItem = { id -> navController.navigate(ItemDetailRoute(id)) },
                                onOpenSearch = { q -> navController.navigate(SearchRoute(q)) },
                                onPickPhotosAndVideos = {
                                    photoPickerLauncher.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageAndVideo),
                                    )
                                },
                                onLinkFolder = { folderPickerLauncher.launch(null) },
                                onScanFolders = viewModel::scanLinkedFolders,
                                onBulkDeleteDuplicates = viewModel::bulkDelete,
                            )
                        }

                        composable<SettingsRoute> {
                            SettingsScreen(
                                uiState = uiState,
                                onOpenSection = { key -> navController.navigate(SettingsDetailRoute(key)) },
                                onOpenStatistics = { navController.navigate(StatisticsRoute) },
                            )
                        }

                        composable<SettingsDetailRoute> { entry ->
                            val route = entry.toRoute<SettingsDetailRoute>()
                            SettingsDetailScreen(
                                sectionKey = route.sectionKey,
                                uiState = uiState,
                                pendingBackupPreview = pendingBackupPreview,
                                onBack = { navController.popBackStack() },
                                onSetThemeMode = viewModel::setThemeMode,
                                onSetQuickSaveMode = viewModel::setQuickSaveMode,
                                onSetDefaultViewMode = viewModel::setDefaultViewMode,
                                onToggleHomeSection = viewModel::toggleHomeSection,
                                onSetViewingHistoryEnabled = viewModel::setViewingHistoryEnabled,
                                onClearViewingHistory = viewModel::clearViewingHistory,
                                onSetOcrEnabled = viewModel::setOcrEnabled,
                                onSetAutoCategorizeEnabled = viewModel::setAutoCategorizeEnabled,
                                onSetScheduledScanEnabled = viewModel::setScheduledScanEnabled,
                                onLinkFolder = { folderPickerLauncher.launch(null) },
                                onRemoveLinkedFolder = viewModel::removeLinkedFolder,
                                onPickMedia = {
                                    photoPickerLauncher.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageAndVideo),
                                    )
                                },
                                onClearThumbnailCache = viewModel::clearThumbnailCache,
                                onSetPin = viewModel::setPin,
                                onClearPin = viewModel::clearPin,
                                onSetAppLockEnabled = viewModel::setAppLockEnabled,
                                onSetBiometricEnabled = viewModel::setBiometricEnabled,
                                onSetAutoLockSeconds = viewModel::setAutoLockSeconds,
                                onLockVaultNow = viewModel::lockVaultNow,
                                onStartBackupZip = { createBackupLauncher.launch("mono-save-backup.zip") },
                                onPickRestoreZip = { restoreBackupLauncher.launch(arrayOf("application/zip", "application/octet-stream")) },
                                onConfirmRestore = viewModel::confirmRestoreBackup,
                                onDismissBackupPreview = viewModel::dismissBackupPreview,
                                onExportJson = { exportJsonLauncher.launch("mono-save-export.json") },
                                onExportCsv = { exportCsvLauncher.launch("mono-save-export.csv") },
                                onExportHtml = { exportHtmlLauncher.launch("mono-save-bookmarks.html") },
                            )
                        }

                        composable<SearchRoute> { entry ->
                            val route = entry.toRoute<SearchRoute>()
                            SearchScreen(
                                initialQuery = route.initialQuery,
                                uiState = uiState,
                                searchState = searchState,
                                onQueryChange = viewModel::updateSearchQuery,
                                onSubmitQuery = viewModel::submitSearchQuery,
                                onUpdateFilters = viewModel::updateSearchFilters,
                                onClearFilters = viewModel::clearSearchFilters,
                                onRemoveHistory = viewModel::removeSearchHistory,
                                onClearHistory = viewModel::clearSearchHistory,
                                onOpenItem = { id -> navController.navigate(ItemDetailRoute(id)) },
                                onOpenCollection = { colId -> navController.navigate(CollectionDetailRoute(colId)) },
                                onToggleFavorite = viewModel::toggleFavorite,
                                onToggleArchive = viewModel::toggleArchived,
                                onDeleteItem = viewModel::deleteItem,
                                onBack = { navController.popBackStack() },
                            )
                        }

                        composable<ItemDetailRoute> { entry ->
                            val route = entry.toRoute<ItemDetailRoute>()
                            val observedItem by viewModel.observeItem(route.itemId).collectAsStateWithLifecycle(initialValue = null)
                            val similar = remember(observedItem, uiState.items) {
                                observedItem?.let { viewModel.getSimilarItems(it) }.orEmpty()
                            }
                            val itemReminders = remember(uiState.reminders, route.itemId) {
                                uiState.reminders.filter { it.itemId == route.itemId }
                            }
                            ItemDetailScreen(
                                item = observedItem,
                                uiState = uiState,
                                similarItems = similar,
                                reminders = itemReminders,
                                onBack = { navController.popBackStack() },
                                onMarkViewed = viewModel::markItemViewed,
                                onOpenRelatedItem = { id -> navController.navigate(ItemDetailRoute(id)) },
                                onToggleFavorite = viewModel::toggleFavorite,
                                onTogglePinned = viewModel::togglePinned,
                                onToggleArchive = viewModel::toggleArchived,
                                onToggleReadOrWatched = viewModel::toggleReadOrWatched,
                                onDeleteItem = viewModel::deleteItem,
                                onUpdateDetails = viewModel::updateItemDetails,
                                onCheckAvailability = viewModel::checkAvailability,
                                onRerunClassification = viewModel::rerunClassification,
                                onAddReminder = viewModel::addReminder,
                                onToggleReminderDone = viewModel::toggleReminderCompleted,
                                onDeleteReminder = viewModel::deleteReminder,
                                onVerifyPin = viewModel::verifyPinAndUnlock,
                                onRequestBiometricUnlock = triggerBiometric,
                                onNotify = viewModel::showMessage,
                            )
                        }

                        composable<StatisticsRoute> {
                            StatisticsScreen(
                                uiState = uiState,
                                onBack = { navController.popBackStack() },
                            )
                        }
                    }
                }
            }

            if (quickSaveVisible) {
                QuickSaveBottomSheet(
                    draft = quickSaveDraft,
                    collections = uiState.collections,
                    onUpdateDraft = viewModel::updateQuickSaveDraft,
                    onApplyClipboard = viewModel::applyClipboardSuggestion,
                    onSubmit = viewModel::submitQuickSave,
                    onDismiss = viewModel::closeQuickSave,
                )
            }

            if (showCollectionEditor) {
                CollectionEditorDialog(
                    initial = editingCollection,
                    availableParents = uiState.collections.filter { !it.isSmart && !it.isSystem },
                    hasPinConfigured = uiState.prefs.pinHash != null,
                    onSave = { name, desc, iconKey, colorKey, parentId, isPrivate, smartRule ->
                        viewModel.createOrUpdateCollection(
                            id = editingCollection?.id,
                            name = name,
                            description = desc,
                            iconKey = iconKey,
                            colorKey = colorKey,
                            parentCollectionId = parentId,
                            isPrivate = isPrivate,
                            smartRule = smartRule,
                        )
                        showCollectionEditor = false
                    },
                    onDismiss = { showCollectionEditor = false },
                )
            }
        }
    }
}

@Composable
private fun MonoBottomNavBar(
    current: TopDestination,
    onSelect: (TopDestination) -> Unit,
) {
    val colors = MonoTheme.colors
    Surface(
        color = colors.primarySurface,
        border = BorderStroke(1.dp, colors.border),
    ) {
        NavigationBar(
            containerColor = colors.primarySurface,
            tonalElevation = 0.dp,
            modifier = Modifier.navigationBarsPadding(),
        ) {
            TopDestination.entries.forEach { dest ->
                val selected = current == dest
                val (activeIcon, inactiveIcon) = when (dest) {
                    TopDestination.HOME -> Icons.Filled.Home to Icons.Outlined.Home
                    TopDestination.COLLECTIONS -> Icons.Filled.CollectionsBookmark to Icons.Outlined.CollectionsBookmark
                    TopDestination.TIMELINE -> Icons.Filled.History to Icons.Outlined.History
                    TopDestination.SCREENSHOTS -> Icons.Filled.Image to Icons.Outlined.Image
                    TopDestination.SETTINGS -> Icons.Filled.Settings to Icons.Outlined.Settings
                }
                NavigationBarItem(
                    selected = selected,
                    onClick = { onSelect(dest) },
                    icon = {
                        Icon(
                            imageVector = if (selected) activeIcon else inactiveIcon,
                            contentDescription = dest.label,
                        )
                    },
                    label = {
                        Text(
                            text = dest.label,
                            style = MaterialTheme.typography.labelSmall,
                            maxLines = 1,
                            softWrap = false,
                        )
                    },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = colors.accentBright,
                        selectedTextColor = colors.accent,
                        indicatorColor = colors.accentContainer,
                        unselectedIconColor = colors.secondaryText,
                        unselectedTextColor = colors.secondaryText,
                    ),
                    modifier = Modifier.testTag(dest.testTag),
                )
            }
        }
    }
}

@Composable
private fun MonoTabletSidebar(
    current: TopDestination,
    uiState: MonoSaveUiState,
    onSelect: (TopDestination) -> Unit,
    onOpenCollection: (String) -> Unit,
    onOpenLicenses: () -> Unit,
) {
    val colors = MonoTheme.colors
    val favCount = uiState.collections.find { it.id == BuiltInCollections.FAVORITES }?.itemCount ?: 0
    val readCount = uiState.collections.find { it.id == BuiltInCollections.READ_LATER }?.itemCount ?: 0
    val watchCount = uiState.collections.find { it.id == BuiltInCollections.WATCH_LATER }?.itemCount ?: 0
    val archCount = uiState.collections.find { it.id == BuiltInCollections.ARCHIVED }?.itemCount ?: 0
    val usedBytes = uiState.stats?.storageUsedBytes ?: 0L

    Surface(
        color = colors.primarySurface,
        border = BorderStroke(1.dp, colors.border),
        modifier = Modifier
            .width(248.dp)
            .fillMaxHeight(),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                MonoBrandMark(size = 34.dp)
                Spacer(Modifier.width(12.dp))
                Text("Mono Save", style = MaterialTheme.typography.titleLarge, color = colors.primaryText)
            }
            Spacer(Modifier.height(22.dp))

            TopDestination.entries.forEach { dest ->
                val selected = current == dest
                val icon = when (dest) {
                    TopDestination.HOME -> Icons.Filled.Home
                    TopDestination.COLLECTIONS -> Icons.Filled.Folder
                    TopDestination.TIMELINE -> Icons.Filled.History
                    TopDestination.SCREENSHOTS -> Icons.Filled.Image
                    TopDestination.SETTINGS -> Icons.Filled.Settings
                }
                Surface(
                    onClick = { onSelect(dest) },
                    shape = RoundedCornerShape(50),
                    color = if (selected) colors.accent else colors.primarySurface,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 2.dp)
                        .testTag(dest.testTag),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = if (selected) colors.onAccent else colors.primaryText,
                            modifier = Modifier.size(20.dp),
                        )
                        Spacer(Modifier.width(12.dp))
                        Text(
                            text = dest.label,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            color = if (selected) colors.onAccent else colors.primaryText,
                        )
                    }
                }
            }

            Spacer(Modifier.height(14.dp))
            HorizontalDivider(color = colors.border)
            Spacer(Modifier.height(14.dp))

            Text("Quick Access", style = MaterialTheme.typography.labelMedium, color = colors.secondaryText)
            Spacer(Modifier.height(8.dp))
            SidebarQuickRow(Icons.Filled.Star, "Favorites", favCount) { onOpenCollection(BuiltInCollections.FAVORITES) }
            SidebarQuickRow(Icons.AutoMirrored.Filled.Article, "Read Later", readCount) { onOpenCollection(BuiltInCollections.READ_LATER) }
            SidebarQuickRow(Icons.Filled.PlayCircleFilled, "Watch Later", watchCount) { onOpenCollection(BuiltInCollections.WATCH_LATER) }
            SidebarQuickRow(Icons.Filled.Archive, "Archive", archCount) { onOpenCollection(BuiltInCollections.ARCHIVED) }

            Spacer(Modifier.weight(1f))
            Spacer(Modifier.height(16.dp))

            // Library Storage Ring Card (matches Image 1 bottom-left)
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = colors.secondarySurface,
                border = BorderStroke(1.dp, colors.border),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(contentAlignment = Alignment.Center, modifier = Modifier.size(44.dp)) {
                        val ratio = ((usedBytes.toFloat()) / (512f * 1024f * 1024f)).coerceIn(0.04f, 1f)
                        CircularProgressIndicator(
                            progress = { ratio },
                            color = colors.accent,
                            trackColor = colors.elevatedSurface,
                            strokeWidth = 4.dp,
                            modifier = Modifier.size(42.dp),
                        )
                        Text(
                            text = "${(ratio * 100).toInt()}%",
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.primaryText,
                        )
                    }
                    Spacer(Modifier.width(10.dp))
                    Column {
                        Text("Library Storage", style = MaterialTheme.typography.labelLarge, color = colors.primaryText)
                        Text(Formatters.fileSize(usedBytes), style = MaterialTheme.typography.bodySmall, color = colors.secondaryText)
                    }
                }
            }

            Spacer(Modifier.height(8.dp))
            Surface(
                onClick = onOpenLicenses,
                shape = RoundedCornerShape(16.dp),
                color = colors.secondarySurface,
                border = BorderStroke(1.dp, colors.border),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(Icons.Filled.Code, null, tint = colors.primaryText, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(10.dp))
                    Column {
                        Text("Offline & Private", style = MaterialTheme.typography.labelLarge, color = colors.primaryText)
                        Text("Zero accounts • Local DB", style = MaterialTheme.typography.bodySmall, color = colors.secondaryText)
                    }
                }
            }
        }
    }
}

@Composable
private fun SidebarQuickRow(
    icon: ImageVector,
    label: String,
    count: Int,
    onClick: () -> Unit,
) {
    val colors = MonoTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, null, tint = colors.secondaryText, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(10.dp))
        Text(label, style = MaterialTheme.typography.bodyMedium, color = colors.primaryText, modifier = Modifier.weight(1f))
        Text("$count", style = MaterialTheme.typography.labelMedium, color = colors.secondaryText)
    }
}
