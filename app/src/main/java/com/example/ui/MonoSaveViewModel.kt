package com.example.ui

import android.app.Application
import android.content.ClipboardManager
import android.content.Context
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.MonoSaveApplication
import com.example.data.backup.BackupPreview
import com.example.data.local.ReminderEntity
import com.example.data.local.SearchHistoryEntity
import com.example.data.local.TagEntity
import com.example.data.local.UserPreferences
import com.example.domain.intelligence.SimilarityEngine
import com.example.domain.intelligence.UrlRecognizer
import com.example.domain.model.AvailabilityStatus
import com.example.domain.model.BuiltInCollections
import com.example.domain.model.CollectionInfo
import com.example.domain.model.DuplicateGroup
import com.example.domain.model.ItemType
import com.example.domain.model.LibraryStats
import com.example.domain.model.LibraryViewMode
import com.example.domain.model.PlatformType
import com.example.domain.model.QuickSaveMode
import com.example.domain.model.SavedItem
import com.example.domain.model.SimilaritySuggestion
import com.example.domain.model.SmartRule
import com.example.ui.theme.AppThemeMode
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class QuickSaveDraft(
    val urlText: String = "",
    val title: String = "",
    val notes: String = "",
    val category: String = "",
    val selectedCollectionIds: Set<String> = setOf(BuiltInCollections.INBOX),
    val tagsText: String = "",
    val clipboardSuggestionUrl: String? = null,
    val recognizedPlatform: PlatformType? = null,
    val errorMessage: String? = null,
    val isSaving: Boolean = false,
)

data class SearchUiState(
    val query: String = "",
    val selectedType: ItemType? = null,
    val selectedPlatform: PlatformType? = null,
    val selectedCategory: String? = null,
    val selectedCollectionId: String? = null,
    val includeArchived: Boolean = false,
    val results: List<SavedItem> = emptyList(),
    val isSearching: Boolean = false,
)

data class MonoSaveUiState(
    val items: List<SavedItem> = emptyList(),
    val collections: List<CollectionInfo> = emptyList(),
    val tags: List<TagEntity> = emptyList(),
    val reminders: List<ReminderEntity> = emptyList(),
    val searchHistory: List<SearchHistoryEntity> = emptyList(),
    val stats: LibraryStats? = null,
    val prefs: UserPreferences = UserPreferences(),
    val duplicateGroups: List<DuplicateGroup> = emptyList(),
    val isVaultUnlocked: Boolean = false,
    val isAppLocked: Boolean = false,
    val isScanningMedia: Boolean = false,
    val statusMessage: String? = null,
)

class MonoSaveViewModel(application: Application) : AndroidViewModel(application) {
    private val app = application as MonoSaveApplication
    private val repository = app.repository
    private val prefsManager = app.preferencesManager
    private val cryptoManager = app.vaultCryptoManager
    private val backupManager = app.backupExportManager

    private val _isScanningMedia = MutableStateFlow(false)
    private val _statusMessage = MutableStateFlow<String?>(null)
    private val _isAppLocked = MutableStateFlow(false)
    private var lastBackgroundedAt: Long = 0L

    private val _quickSaveSheetVisible = MutableStateFlow(false)
    val quickSaveSheetVisible: StateFlow<Boolean> = _quickSaveSheetVisible.asStateFlow()

    private val _quickSaveDraft = MutableStateFlow(QuickSaveDraft())
    val quickSaveDraft: StateFlow<QuickSaveDraft> = _quickSaveDraft.asStateFlow()

    private val _searchState = MutableStateFlow(SearchUiState())
    val searchState: StateFlow<SearchUiState> = _searchState.asStateFlow()

    private val _pendingBackupPreview = MutableStateFlow<Pair<Uri, BackupPreview>?>(null)
    val pendingBackupPreview: StateFlow<Pair<Uri, BackupPreview>?> = _pendingBackupPreview.asStateFlow()

    val uiState: StateFlow<MonoSaveUiState> = combine(
        repository.allItemsFlow,
        repository.allCollectionsFlow,
        repository.allTagsFlow,
        repository.allRemindersFlow,
        repository.searchHistoryFlow,
        repository.libraryStatsFlow,
        prefsManager.preferencesFlow,
        repository.isVaultUnlocked,
        _isScanningMedia,
        _statusMessage,
        _isAppLocked,
    ) { values ->
        @Suppress("UNCHECKED_CAST")
        val items = values[0] as List<SavedItem>
        @Suppress("UNCHECKED_CAST")
        val collections = values[1] as List<CollectionInfo>
        @Suppress("UNCHECKED_CAST")
        val tags = values[2] as List<TagEntity>
        @Suppress("UNCHECKED_CAST")
        val reminders = values[3] as List<ReminderEntity>
        @Suppress("UNCHECKED_CAST")
        val history = values[4] as List<SearchHistoryEntity>
        val stats = values[5] as LibraryStats
        val prefs = values[6] as UserPreferences
        val vaultUnlocked = values[7] as Boolean
        val scanning = values[8] as Boolean
        val msg = values[9] as String?
        val appLocked = values[10] as Boolean

        MonoSaveUiState(
            items = items,
            collections = collections,
            tags = tags,
            reminders = reminders,
            searchHistory = history,
            stats = stats,
            prefs = prefs,
            duplicateGroups = SimilarityEngine.detectDuplicates(items),
            isVaultUnlocked = vaultUnlocked,
            isAppLocked = appLocked && prefs.appLockEnabled && prefs.pinHash != null,
            isScanningMedia = scanning,
            statusMessage = msg,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = MonoSaveUiState(),
    )

    init {
        viewModelScope.launch {
            prefsManager.preferencesFlow.collect { prefs ->
                if (prefs.appLockEnabled && prefs.pinHash != null && !repository.isVaultUnlocked.value) {
                    _isAppLocked.value = true
                }
            }
        }
        viewModelScope.launch {
            combine(repository.allItemsFlow, _searchState) { items, search ->
                items to search
            }.collect { (items, search) ->
                executeSearch(items, search)
            }
        }
    }

    fun onAppBackgrounded() {
        lastBackgroundedAt = System.currentTimeMillis()
    }

    fun onAppForegrounded() {
        val prefs = uiState.value.prefs
        val timeoutMs = prefs.autoLockSeconds * 1000L
        if (lastBackgroundedAt > 0L && (System.currentTimeMillis() - lastBackgroundedAt) >= timeoutMs) {
            if (prefs.appLockEnabled && prefs.pinHash != null) {
                _isAppLocked.value = true
                repository.setVaultUnlocked(false)
            } else if (repository.isVaultUnlocked.value) {
                repository.setVaultUnlocked(false)
            }
        }
    }

    fun clearStatusMessage() {
        _statusMessage.value = null
    }

    fun showMessage(msg: String) {
        _statusMessage.value = msg
    }

    fun openQuickSave(prefillText: String? = null) {
        val clipboardUrl = readClipboardUrlIfSafe()
        val initialRaw = prefillText?.takeIf { it.isNotBlank() } ?: ""
        val recognized = if (initialRaw.isNotBlank()) UrlRecognizer.recognize(initialRaw) else null

        val mode = uiState.value.prefs.quickSaveMode
        if (prefillText != null && recognized != null && mode == QuickSaveMode.INBOX_IMMEDIATE) {
            viewModelScope.launch {
                val res = repository.saveLink(
                    rawUrl = recognized.originalUrl,
                    collectionIds = listOf(BuiltInCollections.INBOX),
                )
                _statusMessage.value = res.fold(
                    onSuccess = { "Saved to Inbox (${recognized.platform.displayName})" },
                    onFailure = { it.message ?: "Failed to save link" },
                )
            }
            return
        }

        _quickSaveDraft.value = QuickSaveDraft(
            urlText = recognized?.originalUrl ?: initialRaw,
            recognizedPlatform = recognized?.platform,
            category = recognized?.suggestedCategory.orEmpty(),
            selectedCollectionIds = setOf(recognized?.suggestedCollectionId ?: BuiltInCollections.INBOX),
            clipboardSuggestionUrl = clipboardUrl?.takeIf { it != recognized?.originalUrl },
        )
        _quickSaveSheetVisible.value = true
    }

    fun closeQuickSave() {
        _quickSaveSheetVisible.value = false
    }

    fun updateQuickSaveDraft(transform: (QuickSaveDraft) -> QuickSaveDraft) {
        _quickSaveDraft.update { current ->
            val next = transform(current)
            val rec = UrlRecognizer.recognize(next.urlText)
            next.copy(recognizedPlatform = rec?.platform, errorMessage = null)
        }
    }

    fun applyClipboardSuggestion() {
        val url = _quickSaveDraft.value.clipboardSuggestionUrl ?: return
        val rec = UrlRecognizer.recognize(url)
        _quickSaveDraft.update {
            it.copy(
                urlText = url,
                recognizedPlatform = rec?.platform,
                category = rec?.suggestedCategory ?: it.category,
                selectedCollectionIds = setOf(rec?.suggestedCollectionId ?: BuiltInCollections.INBOX),
                clipboardSuggestionUrl = null,
                errorMessage = null,
            )
        }
    }

    fun submitQuickSave() {
        val draft = _quickSaveDraft.value
        val recognized = UrlRecognizer.recognize(draft.urlText)
        if (recognized == null) {
            _quickSaveDraft.update { it.copy(errorMessage = "Enter a valid website or social link") }
            return
        }
        viewModelScope.launch {
            _quickSaveDraft.update { it.copy(isSaving = true) }
            val tags = draft.tagsText.split(",").map { it.trim() }.filter { it.isNotBlank() }
            val result = repository.saveLink(
                rawUrl = recognized.originalUrl,
                customTitle = draft.title.takeIf { it.isNotBlank() },
                customNotes = draft.notes,
                categoryOverride = draft.category.takeIf { it.isNotBlank() },
                collectionIds = draft.selectedCollectionIds.toList(),
                tags = tags,
            )
            result.fold(
                onSuccess = {
                    _quickSaveSheetVisible.value = false
                    _quickSaveDraft.value = QuickSaveDraft()
                    _statusMessage.value = "Saved ${recognized.platform.displayName} link"
                },
                onFailure = { err ->
                    _quickSaveDraft.update { it.copy(isSaving = false, errorMessage = err.message) }
                },
            )
        }
    }

    fun importSharedImages(uris: List<Uri>) {
        if (uris.isEmpty()) return
        viewModelScope.launch {
            _isScanningMedia.value = true
            val count = repository.importMediaUris(uris, sourceFolder = "Shared Media")
            _isScanningMedia.value = false
            _statusMessage.value = if (count > 0) "Imported $count media item(s)" else "Media already in library"
        }
    }

    fun scanLinkedFolders() {
        val prefs = uiState.value.prefs
        if (prefs.linkedFolderUris.isEmpty()) {
            _statusMessage.value = "Link a Screenshots or Recordings folder first"
            return
        }
        viewModelScope.launch {
            _isScanningMedia.value = true
            val count = repository.scanLinkedFolders(
                folderUris = prefs.linkedFolderUris,
                ocrEnabled = prefs.ocrEnabled,
                autoCategorize = prefs.autoCategorizeEnabled,
            )
            _isScanningMedia.value = false
            _statusMessage.value = if (count > 0) {
                "Added & analyzed $count new capture(s)"
            } else {
                "No new screenshots or recordings found"
            }
        }
    }

    fun addLinkedFolder(uri: Uri) {
        viewModelScope.launch {
            prefsManager.addLinkedFolderUri(uri.toString())
            scanLinkedFolders()
        }
    }

    fun removeLinkedFolder(uriStr: String) {
        viewModelScope.launch { prefsManager.removeLinkedFolderUri(uriStr) }
    }

    fun getItemsForCollection(collection: CollectionInfo): List<SavedItem> {
        return repository.itemsInCollection(collection, uiState.value.items)
    }

    fun getSimilarItems(item: SavedItem): List<SimilaritySuggestion> {
        return SimilarityEngine.findSimilarItems(item, uiState.value.items)
    }

    fun observeItem(itemId: String) = repository.observeItem(itemId)

    fun markItemViewed(itemId: String) {
        viewModelScope.launch { repository.markViewed(itemId) }
    }

    fun toggleFavorite(itemId: String) {
        viewModelScope.launch { repository.toggleFavorite(itemId) }
    }

    fun togglePinned(itemId: String) {
        viewModelScope.launch { repository.togglePinned(itemId) }
    }

    fun toggleArchived(itemId: String) {
        viewModelScope.launch {
            repository.toggleArchived(itemId)
            _statusMessage.value = "Updated archive status"
        }
    }

    fun toggleReadOrWatched(itemId: String) {
        viewModelScope.launch { repository.toggleReadOrWatched(itemId) }
    }

    fun deleteItem(itemId: String) {
        viewModelScope.launch {
            repository.deleteItem(itemId)
            _statusMessage.value = "Item deleted"
        }
    }

    fun updateItemDetails(
        itemId: String,
        title: String,
        description: String,
        notes: String,
        category: String,
        manualCategoryChanged: Boolean,
        tags: List<String>,
        collectionIds: List<String>,
    ) {
        viewModelScope.launch {
            repository.updateItemDetails(
                itemId = itemId,
                title = title,
                description = description,
                notes = notes,
                category = category,
                manualCategoryChanged = manualCategoryChanged,
                tags = tags,
                collectionIds = collectionIds,
            )
            _statusMessage.value = "Saved changes"
        }
    }

    fun checkAvailability(itemId: String) {
        viewModelScope.launch {
            val status = repository.checkLinkAvailability(itemId)
            _statusMessage.value = "Link status: ${status.label}"
        }
    }

    fun rerunClassification(itemId: String) {
        viewModelScope.launch {
            _isScanningMedia.value = true
            repository.rerunClassification(itemId)
            _isScanningMedia.value = false
            _statusMessage.value = "Re-analyzed screenshot"
        }
    }

    fun bulkMoveToCollection(itemIds: List<String>, collectionId: String) {
        viewModelScope.launch {
            repository.bulkMoveToCollection(itemIds, collectionId)
            _statusMessage.value = "Moved ${itemIds.size} item(s)"
        }
    }

    fun bulkArchive(itemIds: List<String>, archive: Boolean) {
        viewModelScope.launch {
            repository.bulkArchive(itemIds, archive)
            _statusMessage.value = if (archive) "Archived ${itemIds.size} item(s)" else "Restored ${itemIds.size} item(s)"
        }
    }

    fun bulkDelete(itemIds: List<String>) {
        viewModelScope.launch {
            repository.bulkDelete(itemIds)
            _statusMessage.value = "Deleted ${itemIds.size} item(s)"
        }
    }

    fun createOrUpdateCollection(
        id: String? = null,
        name: String,
        description: String,
        iconKey: String,
        colorKey: String,
        parentCollectionId: String? = null,
        isPrivate: Boolean = false,
        smartRule: SmartRule? = null,
    ) {
        if (name.isBlank()) return
        viewModelScope.launch {
            repository.createOrUpdateCollection(
                id = id,
                name = name,
                description = description,
                iconKey = iconKey,
                colorKey = colorKey,
                parentCollectionId = parentCollectionId,
                isPrivate = isPrivate,
                smartRule = smartRule,
            )
            _statusMessage.value = if (id == null) "Created \"$name\"" else "Updated \"$name\""
        }
    }

    fun deleteCustomCollection(collectionId: String) {
        viewModelScope.launch {
            repository.deleteCustomCollection(collectionId)
            _statusMessage.value = "Collection removed"
        }
    }

    // Search
    fun updateSearchQuery(query: String) {
        _searchState.update { it.copy(query = query) }
    }

    fun submitSearchQuery(query: String) {
        _searchState.update { it.copy(query = query) }
        viewModelScope.launch { repository.recordSearchQuery(query) }
    }

    fun updateSearchFilters(
        type: ItemType? = _searchState.value.selectedType,
        platform: PlatformType? = _searchState.value.selectedPlatform,
        category: String? = _searchState.value.selectedCategory,
        collectionId: String? = _searchState.value.selectedCollectionId,
        includeArchived: Boolean = _searchState.value.includeArchived,
    ) {
        _searchState.update {
            it.copy(
                selectedType = type,
                selectedPlatform = platform,
                selectedCategory = category,
                selectedCollectionId = collectionId,
                includeArchived = includeArchived,
            )
        }
    }

    fun clearSearchFilters() {
        _searchState.update {
            SearchUiState(query = it.query)
        }
    }

    fun removeSearchHistory(query: String) {
        viewModelScope.launch { repository.removeSearchHistory(query) }
    }

    fun clearSearchHistory() {
        viewModelScope.launch { repository.clearSearchHistory() }
    }

    private suspend fun executeSearch(allItems: List<SavedItem>, state: SearchUiState) {
        val ftsIds = if (state.query.isNotBlank()) {
            repository.searchFtsIds(state.query).toSet()
        } else {
            emptySet()
        }
        val queryLower = state.query.trim().lowercase()
        val filtered = allItems.filter { item ->
            if (!state.includeArchived && item.isArchived) return@filter false
            if (state.selectedType != null && item.itemType != state.selectedType) return@filter false
            if (state.selectedPlatform != null && item.platform != state.selectedPlatform) return@filter false
            if (state.selectedCategory != null && !item.category.equals(state.selectedCategory, ignoreCase = true)) {
                return@filter false
            }
            if (state.selectedCollectionId != null && state.selectedCollectionId !in item.collectionIds) {
                return@filter false
            }
            if (queryLower.isNotBlank()) {
                if (item.isLockedRedacted) return@filter false
                val inFts = item.id in ftsIds
                val inSubstring = item.title.lowercase().contains(queryLower) ||
                    item.url?.lowercase()?.contains(queryLower) == true ||
                    item.domain?.lowercase()?.contains(queryLower) == true ||
                    item.ocrText.lowercase().contains(queryLower) ||
                    item.notes.lowercase().contains(queryLower) ||
                    item.tags.any { it.lowercase().contains(queryLower) } ||
                    item.category.lowercase().contains(queryLower)
                if (!inFts && !inSubstring) return@filter false
            }
            true
        }
        _searchState.update { it.copy(results = filtered) }
    }

    // Reminders
    fun addReminder(itemId: String, title: String, note: String, triggerAtMillis: Long) {
        viewModelScope.launch {
            repository.createReminder(itemId, title, note, triggerAtMillis)
            _statusMessage.value = "Reminder scheduled"
        }
    }

    fun toggleReminderCompleted(reminderId: String, completed: Boolean) {
        viewModelScope.launch { repository.toggleReminderCompleted(reminderId, completed) }
    }

    fun deleteReminder(reminderId: String) {
        viewModelScope.launch { repository.deleteReminder(reminderId) }
    }

    // Security & Vault
    fun setPin(pin: String) {
        viewModelScope.launch {
            val (hash, salt) = cryptoManager.hashPin(pin)
            prefsManager.savePinCredentials(hash, salt)
            repository.setVaultUnlocked(true)
            _isAppLocked.value = false
            _statusMessage.value = "Security PIN configured"
        }
    }

    fun clearPin() {
        viewModelScope.launch {
            prefsManager.clearPinCredentials()
            _isAppLocked.value = false
            _statusMessage.value = "PIN lock removed"
        }
    }

    fun verifyPinAndUnlock(pin: String): Boolean {
        val prefs = uiState.value.prefs
        val ok = cryptoManager.verifyPin(pin, prefs.pinHash, prefs.pinSalt)
        if (ok) {
            repository.setVaultUnlocked(true)
            _isAppLocked.value = false
        }
        return ok
    }

    fun unlockWithBiometric() {
        repository.setVaultUnlocked(true)
        _isAppLocked.value = false
    }

    fun lockVaultNow() {
        repository.setVaultUnlocked(false)
        if (uiState.value.prefs.appLockEnabled && uiState.value.prefs.pinHash != null) {
            _isAppLocked.value = true
        }
    }

    // Preferences
    fun setThemeMode(mode: AppThemeMode) { viewModelScope.launch { prefsManager.setThemeMode(mode) } }
    fun setQuickSaveMode(mode: QuickSaveMode) { viewModelScope.launch { prefsManager.setQuickSaveMode(mode) } }
    fun setDefaultViewMode(mode: LibraryViewMode) { viewModelScope.launch { prefsManager.setDefaultViewMode(mode) } }
    fun setOcrEnabled(enabled: Boolean) { viewModelScope.launch { prefsManager.setOcrEnabled(enabled) } }
    fun setAutoCategorizeEnabled(enabled: Boolean) { viewModelScope.launch { prefsManager.setAutoCategorizeEnabled(enabled) } }
    fun setViewingHistoryEnabled(enabled: Boolean) { viewModelScope.launch { prefsManager.setViewingHistoryEnabled(enabled) } }
    fun setScheduledScanEnabled(enabled: Boolean) {
        viewModelScope.launch {
            prefsManager.setScheduledScanEnabled(enabled)
            repository.updateScheduledScanWorker(enabled)
        }
    }
    fun toggleHomeSection(key: String) { viewModelScope.launch { prefsManager.toggleHomeSection(key) } }
    fun setAppLockEnabled(enabled: Boolean) { viewModelScope.launch { prefsManager.setAppLockEnabled(enabled) } }
    fun setBiometricEnabled(enabled: Boolean) { viewModelScope.launch { prefsManager.setBiometricEnabled(enabled) } }
    fun setAutoLockSeconds(seconds: Int) { viewModelScope.launch { prefsManager.setAutoLockSeconds(seconds) } }
    fun clearViewingHistory() {
        viewModelScope.launch {
            repository.clearViewingHistory()
            _statusMessage.value = "Viewing history cleared"
        }
    }
    fun removeFromViewingHistory(itemId: String) {
        viewModelScope.launch { repository.removeFromViewingHistory(itemId) }
    }
    fun clearThumbnailCache() {
        viewModelScope.launch {
            val freed = repository.clearThumbnailCache()
            _statusMessage.value = "Cleared ${freed / 1024} KB of cached thumbnails"
        }
    }

    // Backup & Export
    fun createZipBackup(uri: Uri) {
        viewModelScope.launch {
            val result = backupManager.createZipBackup(uri)
            _statusMessage.value = result.fold(
                onSuccess = { "Backed up $it item(s) to ZIP archive" },
                onFailure = { "Backup failed: ${it.message}" },
            )
        }
    }

    fun inspectBackupZip(uri: Uri) {
        viewModelScope.launch {
            val res = backupManager.inspectBackup(uri)
            res.fold(
                onSuccess = { preview -> _pendingBackupPreview.value = uri to preview },
                onFailure = { err -> _statusMessage.value = "Invalid backup: ${err.message}" },
            )
        }
    }

    fun dismissBackupPreview() {
        _pendingBackupPreview.value = null
    }

    fun confirmRestoreBackup(overwriteDuplicates: Boolean) {
        val (uri, _) = _pendingBackupPreview.value ?: return
        _pendingBackupPreview.value = null
        viewModelScope.launch {
            val res = backupManager.restoreBackup(uri, overwriteDuplicates)
            _statusMessage.value = res.fold(
                onSuccess = { "Restored $it item(s) from backup" },
                onFailure = { "Restore failed: ${it.message}" },
            )
        }
    }

    fun exportJson(uri: Uri) {
        viewModelScope.launch {
            val res = backupManager.exportJson(uri)
            _statusMessage.value = res.fold(
                onSuccess = { "Exported $it items to JSON" },
                onFailure = { "Export failed: ${it.message}" },
            )
        }
    }

    fun exportCsv(uri: Uri) {
        viewModelScope.launch {
            val res = backupManager.exportCsv(uri)
            _statusMessage.value = res.fold(
                onSuccess = { "Exported $it items to CSV" },
                onFailure = { "Export failed: ${it.message}" },
            )
        }
    }

    fun exportHtml(uri: Uri) {
        viewModelScope.launch {
            val res = backupManager.exportHtmlBookmarks(uri)
            _statusMessage.value = res.fold(
                onSuccess = { "Exported $it links to HTML" },
                onFailure = { "Export failed: ${it.message}" },
            )
        }
    }

    private fun readClipboardUrlIfSafe(): String? {
        return runCatching {
            val clipboard = app.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager ?: return null
            if (!clipboard.hasPrimaryClip()) return null
            val text = clipboard.primaryClip?.getItemAt(0)?.coerceToText(app)?.toString() ?: return null
            val extracted = UrlRecognizer.extractFirstUrl(text) ?: return null
            if (UrlRecognizer.isValidHttpUrl(extracted)) extracted else null
        }.getOrNull()
    }
}
