package com.example.data.repository

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import androidx.documentfile.provider.DocumentFile
import androidx.work.Data
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import com.example.data.local.CollectionEntity
import com.example.data.local.ItemCollectionCrossRef
import com.example.data.local.MonoSaveDao
import com.example.data.local.PreferencesManager
import com.example.data.local.ReminderEntity
import com.example.data.local.SavedItemEntity
import com.example.data.local.SavedItemFtsEntity
import com.example.data.local.SearchHistoryEntity
import com.example.data.local.TagEntity
import com.example.domain.intelligence.LinkMetadataFetcher
import com.example.domain.intelligence.ScreenshotAnalyzer
import com.example.domain.intelligence.UrlRecognizer
import com.example.domain.model.AvailabilityStatus
import com.example.domain.model.BuiltInCollections
import com.example.domain.model.CategoryBreakdown
import com.example.domain.model.CollectionInfo
import com.example.domain.model.DayActivity
import com.example.domain.model.ItemType
import com.example.domain.model.LibraryStats
import com.example.domain.model.PlatformBreakdown
import com.example.domain.model.PlatformType
import com.example.domain.model.SavedItem
import com.example.domain.model.SmartRule
import com.example.domain.security.PrivateItemPayload
import com.example.domain.security.VaultCryptoManager
import com.example.worker.ReminderWorker
import com.example.worker.ScreenshotScanWorker
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.File
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.UUID
import java.util.concurrent.TimeUnit

class MonoSaveRepository(
    private val context: Context,
    private val dao: MonoSaveDao,
    private val preferencesManager: PreferencesManager,
    private val vaultCryptoManager: VaultCryptoManager,
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val metadataFetcher = LinkMetadataFetcher(context)
    private val screenshotAnalyzer = ScreenshotAnalyzer(context)
    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }

    private val _isVaultUnlocked = MutableStateFlow(false)
    val isVaultUnlocked: StateFlow<Boolean> = _isVaultUnlocked.asStateFlow()

    init {
        scope.launch {
            dao.insertCollectionsIgnore(BuiltInCollections.systemDefaults())
        }
    }

    fun setVaultUnlocked(unlocked: Boolean) {
        _isVaultUnlocked.value = unlocked
    }

    val allItemsFlow: Flow<List<SavedItem>> = combine(
        dao.observeAllItems(),
        dao.observeAllItemTagRefs(),
        dao.observeAllItemCollectionRefs(),
        _isVaultUnlocked,
    ) { entities, tagRefs, colRefs, vaultUnlocked ->
        val tagsByItem = tagRefs.groupBy { it.itemId }.mapValues { entry -> entry.value.map { it.tagName } }
        val colsByItem = colRefs.groupBy { it.itemId }.mapValues { entry -> entry.value.map { it.collectionId } }

        entities.map { entity ->
            mapToDomain(
                entity = entity,
                tags = tagsByItem[entity.id].orEmpty(),
                collectionIds = colsByItem[entity.id].orEmpty(),
                vaultUnlocked = vaultUnlocked,
            )
        }
    }

    val allCollectionsFlow: Flow<List<CollectionInfo>> = combine(
        dao.observeAllCollections(),
        allItemsFlow,
    ) { collections, items ->
        collections.map { col ->
            val smartRule = col.smartRuleJson?.let {
                runCatching { json.decodeFromString<SmartRule>(it) }.getOrNull()
            }
            val count = computeCollectionCount(col, smartRule, items)
            CollectionInfo(
                id = col.id,
                name = col.name,
                description = col.description,
                iconKey = col.iconKey,
                colorKey = col.colorKey,
                coverPath = col.coverPath,
                parentCollectionId = col.parentCollectionId,
                isSystem = col.isSystem,
                isSmart = col.isSmart,
                smartRule = smartRule,
                isPrivate = col.isPrivate,
                sortOrder = col.sortOrder,
                createdAt = col.createdAt,
                itemCount = count,
            )
        }
    }

    val allTagsFlow: Flow<List<TagEntity>> = dao.observeAllTags()
    val allRemindersFlow: Flow<List<ReminderEntity>> = dao.observeAllReminders()
    val searchHistoryFlow: Flow<List<SearchHistoryEntity>> = dao.observeSearchHistory()

    val libraryStatsFlow: Flow<LibraryStats> = combine(
        allItemsFlow,
        allCollectionsFlow,
        allTagsFlow,
        allRemindersFlow,
    ) { items, collections, tags, reminders ->
        val activeItems = items.filter { !it.isArchived }
        val links = activeItems.count { it.itemType == ItemType.LINK }
        val screenshots = activeItems.count { it.itemType == ItemType.SCREENSHOT }
        val recordings = activeItems.count { it.itemType == ItemType.SCREEN_RECORDING }
        val favorites = activeItems.count { it.isFavorite }
        val archived = items.count { it.isArchived }
        val activeReminders = reminders.count { !it.isCompleted }

        val dailyActivity = computeWeeklyActivity(items)
        val nonEmptyCategories = activeItems.filter { !it.isLockedRedacted }
        val totalCatCount = nonEmptyCategories.size.coerceAtLeast(1)
        val topCategories = nonEmptyCategories
            .groupBy { it.category }
            .entries
            .sortedByDescending { it.value.size }
            .take(6)
            .map { (cat, list) ->
                CategoryBreakdown(
                    category = cat,
                    count = list.size,
                    percentage = ((list.size * 100f) / totalCatCount).toInt(),
                )
            }

        val topPlatforms = activeItems
            .filter { it.itemType == ItemType.LINK }
            .groupBy { it.platform }
            .entries
            .sortedByDescending { it.value.size }
            .take(5)
            .map { PlatformBreakdown(it.key, it.value.size) }

        LibraryStats(
            totalLinks = links,
            totalScreenshots = screenshots,
            totalRecordings = recordings,
            totalCollections = collections.size,
            totalFavorites = favorites,
            totalArchived = archived,
            totalTags = tags.size,
            activeReminders = activeReminders,
            storageUsedBytes = calculateAppStorageBytes(),
            dailyActivity = dailyActivity,
            topCategories = topCategories,
            topPlatforms = topPlatforms,
        )
    }

    fun observeItem(itemId: String): Flow<SavedItem?> = combine(
        dao.observeItemById(itemId),
        dao.observeAllItemTagRefs(),
        dao.observeAllItemCollectionRefs(),
        _isVaultUnlocked,
    ) { entity, tagRefs, colRefs, vaultUnlocked ->
        entity?.let {
            mapToDomain(
                entity = it,
                tags = tagRefs.filter { r -> r.itemId == it.id }.map { r -> r.tagName },
                collectionIds = colRefs.filter { r -> r.itemId == it.id }.map { r -> r.collectionId },
                vaultUnlocked = vaultUnlocked,
            )
        }
    }

    fun itemsInCollection(collection: CollectionInfo, allItems: List<SavedItem>): List<SavedItem> {
        if (collection.isSmart && collection.smartRule != null) {
            return allItems.filter { !it.isArchived && matchesSmartRule(it, collection.smartRule) }
        }
        return when (collection.id) {
            BuiltInCollections.FAVORITES -> allItems.filter { it.isFavorite && !it.isArchived }
            BuiltInCollections.ARCHIVED -> allItems.filter { it.isArchived }
            BuiltInCollections.SCREENSHOTS -> allItems.filter {
                (it.itemType == ItemType.SCREENSHOT || it.itemType == ItemType.SCREEN_RECORDING) && !it.isArchived
            }
            else -> allItems.filter { collection.id in it.collectionIds && !it.isArchived }
        }
    }

    private fun computeCollectionCount(
        col: CollectionEntity,
        smartRule: SmartRule?,
        items: List<SavedItem>,
    ): Int {
        if (col.isSmart && smartRule != null) {
            return items.count { !it.isArchived && matchesSmartRule(it, smartRule) }
        }
        return when (col.id) {
            BuiltInCollections.FAVORITES -> items.count { it.isFavorite && !it.isArchived }
            BuiltInCollections.ARCHIVED -> items.count { it.isArchived }
            BuiltInCollections.SCREENSHOTS -> items.count {
                (it.itemType == ItemType.SCREENSHOT || it.itemType == ItemType.SCREEN_RECORDING) && !it.isArchived
            }
            else -> items.count { col.id in it.collectionIds && !it.isArchived }
        }
    }

    private fun matchesSmartRule(item: SavedItem, rule: SmartRule): Boolean {
        if (item.isLockedRedacted) return false
        if (rule.itemType != null && item.itemType != rule.itemType) return false
        if (rule.platform != null && item.platform != rule.platform) return false
        if (rule.category != null && !item.category.equals(rule.category, ignoreCase = true)) return false
        if (rule.favoritesOnly && !item.isFavorite) return false
        if (rule.unsortedOnly && !item.category.equals("Unsorted", ignoreCase = true)) return false
        if (rule.recentlyViewedOnly && item.lastViewedAt == null) return false
        if (rule.recentDays != null) {
            val cutoff = System.currentTimeMillis() - TimeUnit.DAYS.toMillis(rule.recentDays.toLong())
            if (item.createdAt < cutoff) return false
        }
        if (!rule.keyword.isNullOrBlank()) {
            val kw = rule.keyword.lowercase(Locale.ROOT)
            val blob = "${item.title} ${item.description} ${item.notes} ${item.ocrText} ${item.tags.joinToString(" ")}".lowercase(Locale.ROOT)
            if (!blob.contains(kw)) return false
        }
        return true
    }

    suspend fun saveLink(
        rawUrl: String,
        customTitle: String? = null,
        customNotes: String = "",
        categoryOverride: String? = null,
        collectionIds: List<String>? = null,
        tags: List<String> = emptyList(),
        fetchRemoteMetadata: Boolean = true,
    ): Result<SavedItem> = withContext(Dispatchers.IO) {
        runCatching {
            val recognized = UrlRecognizer.recognize(rawUrl)
                ?: throw IllegalArgumentException("Please enter a valid http/https URL.")

            val itemId = UUID.randomUUID().toString()
            val targetCols = collectionIds?.takeIf { it.isNotEmpty() }
                ?: listOf(recognized.suggestedCollectionId)

            val isPrivateCol = targetCols.any { colId ->
                dao.getCollectionById(colId)?.isPrivate == true
            }

            val fallbackTitle = customTitle?.takeIf { it.isNotBlank() }
                ?: "${recognized.platform.displayName} • ${recognized.domain}"

            val entity = SavedItemEntity(
                id = itemId,
                itemType = ItemType.LINK,
                url = recognized.originalUrl,
                normalizedUrl = recognized.normalizedUrl,
                domain = recognized.domain,
                platform = recognized.platform,
                title = fallbackTitle,
                description = "",
                notes = customNotes,
                category = categoryOverride ?: recognized.suggestedCategory,
                categoryConfidence = 0.8f,
                isManuallyCategorized = categoryOverride != null,
                availabilityStatus = AvailabilityStatus.NOT_CHECKED,
                isPrivate = isPrivateCol,
                createdAt = System.currentTimeMillis(),
            )

            persistEntityWithRelations(entity, targetCols, tags)

            if (fetchRemoteMetadata) {
                scope.launch {
                    val fetched = metadataFetcher.fetchMetadata(recognized.normalizedUrl, itemId)
                    val latest = dao.getItemById(itemId) ?: return@launch
                    val updatedTitle = if (customTitle.isNullOrBlank() && !fetched.title.isNullOrBlank()) {
                        fetched.title
                    } else {
                        latest.title
                    }
                    val updated = latest.copy(
                        title = updatedTitle,
                        description = fetched.description ?: latest.description,
                        thumbnailPath = fetched.thumbnailPath ?: latest.thumbnailPath,
                        availabilityStatus = fetched.status,
                        lastCheckedAt = System.currentTimeMillis(),
                    )
                    val currentTags = dao.getTagsForItem(itemId)
                    persistEntityWithRelations(updated, dao.getCollectionIdsForItem(itemId), currentTags)
                }
            }

            mapToDomain(entity, tags, targetCols, _isVaultUnlocked.value)
        }
    }

    suspend fun importMediaUris(
        uris: List<Uri>,
        sourceFolder: String? = null,
    ): Int = withContext(Dispatchers.IO) {
        val prefs = preferencesManager.preferencesFlow.first()
        var imported = 0
        for (uri in uris) {
            val uriStr = uri.toString()
            if (dao.findByMediaUri(uriStr) != null) continue

            val mimeType = context.contentResolver.getType(uri).orEmpty()
            val displayName = resolveDisplayName(uri)
            val isVideo = mimeType.startsWith("video/") ||
                displayName.endsWith(".mp4", ignoreCase = true) ||
                displayName.endsWith(".mkv", ignoreCase = true)

            val itemId = UUID.randomUUID().toString()
            val analysis = if (isVideo) {
                screenshotAnalyzer.analyzeVideoUri(uri, itemId, displayName)
            } else {
                screenshotAnalyzer.analyzeImageUri(
                    uri = uri,
                    itemId = itemId,
                    ocrEnabled = prefs.ocrEnabled,
                    autoCategorizeEnabled = prefs.autoCategorizeEnabled,
                )
            }

            val itemType = if (isVideo) ItemType.SCREEN_RECORDING else ItemType.SCREENSHOT
            val entity = SavedItemEntity(
                id = itemId,
                itemType = itemType,
                platform = PlatformType.DEVICE,
                title = displayName.substringBeforeLast('.').ifBlank {
                    if (isVideo) "Screen Recording" else "Screenshot"
                },
                description = if (isVideo) "Screen recording from device" else "",
                thumbnailPath = analysis.thumbnailPath,
                mediaUri = uriStr,
                fileHash = analysis.fileHash,
                perceptualHash = analysis.perceptualHash,
                ocrText = analysis.ocrText,
                category = analysis.category,
                categoryConfidence = analysis.confidence,
                isManuallyCategorized = false,
                availabilityStatus = AvailabilityStatus.AVAILABLE,
                durationMs = analysis.durationMs,
                fileSizeBytes = analysis.fileSizeBytes,
                sourceFolder = sourceFolder ?: "Device Media",
                createdAt = System.currentTimeMillis(),
            )
            persistEntityWithRelations(
                entity = entity,
                collectionIds = listOf(BuiltInCollections.SCREENSHOTS),
                tags = analysis.suggestedTags,
            )
            imported++
        }
        imported
    }

    suspend fun scanLinkedFolders(
        folderUris: Set<String>,
        ocrEnabled: Boolean,
        autoCategorize: Boolean,
    ): Int = withContext(Dispatchers.IO) {
        val discovered = mutableListOf<Pair<Uri, String>>()
        for (folderUriStr in folderUris) {
            val treeUri = runCatching { Uri.parse(folderUriStr) }.getOrNull() ?: continue
            val rootDoc = DocumentFile.fromTreeUri(context, treeUri) ?: continue
            val folderName = rootDoc.name ?: "Linked Folder"
            rootDoc.listFiles().forEach { doc ->
                val mime = doc.type.orEmpty()
                if (doc.isFile && (mime.startsWith("image/") || mime.startsWith("video/"))) {
                    discovered += doc.uri to folderName
                }
            }
        }
        var count = 0
        discovered.groupBy { it.second }.forEach { (folderName, pairs) ->
            count += importMediaUris(pairs.map { it.first }, sourceFolder = folderName)
        }
        count
    }

    suspend fun rerunClassification(itemId: String) = withContext(Dispatchers.IO) {
        val entity = dao.getItemById(itemId) ?: return@withContext
        val uriStr = entity.mediaUri ?: return@withContext
        val uri = Uri.parse(uriStr)
        val prefs = preferencesManager.preferencesFlow.first()
        val analysis = if (entity.itemType == ItemType.SCREEN_RECORDING) {
            screenshotAnalyzer.analyzeVideoUri(uri, entity.id, entity.title)
        } else {
            screenshotAnalyzer.analyzeImageUri(
                uri = uri,
                itemId = entity.id,
                ocrEnabled = prefs.ocrEnabled,
                autoCategorizeEnabled = true,
            )
        }
        val updated = entity.copy(
            ocrText = analysis.ocrText.ifBlank { entity.ocrText },
            category = analysis.category,
            categoryConfidence = analysis.confidence,
            isManuallyCategorized = false,
            thumbnailPath = analysis.thumbnailPath ?: entity.thumbnailPath,
        )
        val cols = dao.getCollectionIdsForItem(entity.id)
        val tags = (dao.getTagsForItem(entity.id) + analysis.suggestedTags).distinct()
        persistEntityWithRelations(updated, cols, tags)
    }

    suspend fun updateItemDetails(
        itemId: String,
        title: String,
        description: String,
        notes: String,
        category: String,
        manualCategoryChanged: Boolean,
        tags: List<String>,
        collectionIds: List<String>,
    ) = withContext(Dispatchers.IO) {
        val current = dao.getItemById(itemId) ?: return@withContext
        val isPrivateNow = collectionIds.any { dao.getCollectionById(it)?.isPrivate == true }
        val updated = current.copy(
            title = title.trim().ifBlank { current.title },
            description = description.trim(),
            notes = notes.trim(),
            category = category,
            isManuallyCategorized = current.isManuallyCategorized || manualCategoryChanged,
            isPrivate = isPrivateNow,
        )
        persistEntityWithRelations(updated, collectionIds, tags)
    }

    suspend fun toggleFavorite(itemId: String) = withContext(Dispatchers.IO) {
        val item = dao.getItemById(itemId) ?: return@withContext
        dao.updateItem(item.copy(isFavorite = !item.isFavorite))
    }

    suspend fun togglePinned(itemId: String) = withContext(Dispatchers.IO) {
        val item = dao.getItemById(itemId) ?: return@withContext
        dao.updateItem(item.copy(isPinned = !item.isPinned))
    }

    suspend fun toggleArchived(itemId: String) = withContext(Dispatchers.IO) {
        val item = dao.getItemById(itemId) ?: return@withContext
        dao.updateItem(item.copy(isArchived = !item.isArchived))
    }

    suspend fun toggleReadOrWatched(itemId: String) = withContext(Dispatchers.IO) {
        val item = dao.getItemById(itemId) ?: return@withContext
        dao.updateItem(item.copy(isReadOrWatched = !item.isReadOrWatched))
    }

    suspend fun markViewed(itemId: String) = withContext(Dispatchers.IO) {
        val prefs = preferencesManager.preferencesFlow.first()
        if (!prefs.viewingHistoryEnabled) return@withContext
        val item = dao.getItemById(itemId) ?: return@withContext
        dao.updateItem(item.copy(lastViewedAt = System.currentTimeMillis()))
    }

    suspend fun clearViewingHistory() = dao.clearViewingHistory()
    suspend fun removeFromViewingHistory(itemId: String) = dao.clearViewingHistoryItem(itemId)

    suspend fun checkLinkAvailability(itemId: String): AvailabilityStatus = withContext(Dispatchers.IO) {
        val item = dao.getItemById(itemId) ?: return@withContext AvailabilityStatus.NOT_CHECKED
        val url = item.normalizedUrl ?: item.url ?: return@withContext AvailabilityStatus.NOT_CHECKED
        val status = metadataFetcher.checkAvailability(url)
        dao.updateItem(item.copy(availabilityStatus = status, lastCheckedAt = System.currentTimeMillis()))
        status
    }

    suspend fun deleteItem(itemId: String) = withContext(Dispatchers.IO) {
        dao.getItemById(itemId)?.thumbnailPath?.let { path ->
            runCatching { File(path).delete() }
        }
        dao.deleteFtsByItemId(itemId)
        dao.deleteItemById(itemId)
    }

    suspend fun bulkMoveToCollection(itemIds: List<String>, targetCollectionId: String) = withContext(Dispatchers.IO) {
        val targetCol = dao.getCollectionById(targetCollectionId) ?: return@withContext
        itemIds.forEach { id ->
            dao.insertItemCollectionRef(ItemCollectionCrossRef(id, targetCollectionId))
            if (targetCol.isPrivate) {
                val entity = dao.getItemById(id) ?: return@forEach
                val tags = dao.getTagsForItem(id)
                val cols = (dao.getCollectionIdsForItem(id) + targetCollectionId).distinct()
                persistEntityWithRelations(entity.copy(isPrivate = true), cols, tags)
            }
        }
    }

    suspend fun bulkArchive(itemIds: List<String>, archive: Boolean) {
        dao.setArchivedBulk(itemIds, archive)
    }

    suspend fun bulkDelete(itemIds: List<String>) = withContext(Dispatchers.IO) {
        itemIds.forEach { id ->
            dao.getItemById(id)?.thumbnailPath?.let { path -> runCatching { File(path).delete() } }
            dao.deleteFtsByItemId(id)
        }
        dao.deleteItemsByIds(itemIds)
    }

    suspend fun createOrUpdateCollection(
        id: String? = null,
        name: String,
        description: String,
        iconKey: String,
        colorKey: String,
        parentCollectionId: String? = null,
        isPrivate: Boolean = false,
        smartRule: SmartRule? = null,
    ) = withContext(Dispatchers.IO) {
        val colId = id ?: UUID.randomUUID().toString()
        val existing = id?.let { dao.getCollectionById(it) }
        val entity = CollectionEntity(
            id = colId,
            name = name.trim(),
            description = description.trim(),
            iconKey = iconKey,
            colorKey = colorKey,
            coverPath = existing?.coverPath,
            parentCollectionId = parentCollectionId,
            isSystem = existing?.isSystem ?: false,
            isSmart = smartRule != null,
            smartRuleJson = smartRule?.let { json.encodeToString(it) },
            isPrivate = isPrivate,
            sortOrder = existing?.sortOrder ?: 100,
            createdAt = existing?.createdAt ?: System.currentTimeMillis(),
        )
        dao.insertCollection(entity)
    }

    suspend fun deleteCustomCollection(collectionId: String) {
        dao.deleteCustomCollection(collectionId)
    }

    suspend fun searchFtsIds(query: String): List<String> = withContext(Dispatchers.IO) {
        val sanitized = query
            .trim()
            .split(Regex("\\s+"))
            .map { token -> token.replace(Regex("[^a-zA-Z0-9_]"), "") }
            .filter { it.isNotBlank() }
        if (sanitized.isEmpty()) return@withContext emptyList()
        val ftsQuery = sanitized.joinToString(" ") { "$it*" }
        runCatching { dao.searchFtsItemIds(ftsQuery) }.getOrDefault(emptyList())
    }

    suspend fun recordSearchQuery(query: String) {
        val trimmed = query.trim()
        if (trimmed.isNotBlank()) {
            dao.insertSearchHistory(SearchHistoryEntity(trimmed, System.currentTimeMillis()))
        }
    }

    suspend fun removeSearchHistory(query: String) = dao.deleteSearchHistory(query)
    suspend fun clearSearchHistory() = dao.clearSearchHistory()

    suspend fun createReminder(
        itemId: String,
        title: String,
        note: String,
        triggerAtMillis: Long,
    ) = withContext(Dispatchers.IO) {
        val reminderId = UUID.randomUUID().toString()
        val delayMs = (triggerAtMillis - System.currentTimeMillis()).coerceAtLeast(10_000L)
        val data = Data.Builder()
            .putString(ReminderWorker.KEY_REMINDER_ID, reminderId)
            .putString(ReminderWorker.KEY_ITEM_ID, itemId)
            .putString(ReminderWorker.KEY_TITLE, title)
            .putString(ReminderWorker.KEY_NOTE, note)
            .build()

        val request = OneTimeWorkRequestBuilder<ReminderWorker>()
            .setInitialDelay(delayMs, TimeUnit.MILLISECONDS)
            .setInputData(data)
            .addTag("reminder_$reminderId")
            .build()

        WorkManager.getInstance(context).enqueueUniqueWork(
            "reminder_$reminderId",
            ExistingWorkPolicy.REPLACE,
            request,
        )

        dao.insertReminder(
            ReminderEntity(
                id = reminderId,
                itemId = itemId,
                title = title,
                note = note,
                triggerAtMillis = triggerAtMillis,
                isCompleted = false,
                workRequestId = request.id.toString(),
            ),
        )
    }

    suspend fun toggleReminderCompleted(reminderId: String, completed: Boolean) {
        dao.setReminderCompleted(reminderId, completed)
    }

    suspend fun deleteReminder(reminderId: String) {
        WorkManager.getInstance(context).cancelUniqueWork("reminder_$reminderId")
        dao.deleteReminder(reminderId)
    }

    fun updateScheduledScanWorker(enabled: Boolean) {
        val wm = WorkManager.getInstance(context)
        if (enabled) {
            val request = PeriodicWorkRequestBuilder<ScreenshotScanWorker>(6, TimeUnit.HOURS).build()
            wm.enqueueUniquePeriodicWork(
                "mono_save_folder_scan",
                ExistingPeriodicWorkPolicy.UPDATE,
                request,
            )
        } else {
            wm.cancelUniqueWork("mono_save_folder_scan")
        }
    }

    suspend fun clearThumbnailCache(): Long = withContext(Dispatchers.IO) {
        val dir = File(context.filesDir, "thumbnails")
        var freed = 0L
        dir.listFiles()?.forEach { file ->
            freed += file.length()
            file.delete()
        }
        freed
    }

    private suspend fun persistEntityWithRelations(
        entity: SavedItemEntity,
        collectionIds: List<String>,
        tags: List<String>,
    ) {
        val finalEntity = if (entity.isPrivate) {
            val payload = PrivateItemPayload(
                title = entity.title,
                description = entity.description,
                url = entity.url,
                notes = entity.notes,
                ocrText = entity.ocrText,
                thumbnailPath = entity.thumbnailPath,
            )
            val cipher = vaultCryptoManager.encryptPayload(payload)
            entity.copy(
                title = "Locked Private Item",
                description = "",
                url = null,
                notes = "",
                ocrText = "",
                thumbnailPath = null,
                encryptedPayload = cipher,
            )
        } else {
            entity.copy(encryptedPayload = null)
        }

        dao.insertItem(finalEntity)
        dao.clearItemCollections(finalEntity.id)
        collectionIds.distinct().forEach { colId ->
            dao.insertItemCollectionRef(ItemCollectionCrossRef(finalEntity.id, colId))
        }
        dao.replaceItemTags(finalEntity.id, tags)

        dao.deleteFtsByItemId(finalEntity.id)
        if (!finalEntity.isPrivate) {
            dao.insertFts(
                SavedItemFtsEntity(
                    itemId = finalEntity.id,
                    title = finalEntity.title,
                    url = finalEntity.url.orEmpty(),
                    domain = finalEntity.domain.orEmpty(),
                    description = finalEntity.description,
                    notes = finalEntity.notes,
                    category = finalEntity.category,
                    ocrText = finalEntity.ocrText,
                    tagsText = tags.joinToString(" "),
                ),
            )
        }
    }

    private fun mapToDomain(
        entity: SavedItemEntity,
        tags: List<String>,
        collectionIds: List<String>,
        vaultUnlocked: Boolean,
    ): SavedItem {
        if (!entity.isPrivate) {
            return SavedItem(
                id = entity.id,
                itemType = entity.itemType,
                url = entity.url,
                normalizedUrl = entity.normalizedUrl,
                domain = entity.domain,
                platform = entity.platform,
                title = entity.title,
                description = entity.description,
                notes = entity.notes,
                thumbnailPath = entity.thumbnailPath,
                mediaUri = entity.mediaUri,
                fileHash = entity.fileHash,
                perceptualHash = entity.perceptualHash,
                ocrText = entity.ocrText,
                category = entity.category,
                categoryConfidence = entity.categoryConfidence,
                isManuallyCategorized = entity.isManuallyCategorized,
                isFavorite = entity.isFavorite,
                isPinned = entity.isPinned,
                isArchived = entity.isArchived,
                isReadOrWatched = entity.isReadOrWatched,
                availabilityStatus = entity.availabilityStatus,
                lastCheckedAt = entity.lastCheckedAt,
                durationMs = entity.durationMs,
                fileSizeBytes = entity.fileSizeBytes,
                sourceFolder = entity.sourceFolder,
                isPrivate = false,
                isLockedRedacted = false,
                createdAt = entity.createdAt,
                lastViewedAt = entity.lastViewedAt,
                tags = tags,
                collectionIds = collectionIds,
            )
        }

        val decrypted = if (vaultUnlocked && !entity.encryptedPayload.isNullOrBlank()) {
            vaultCryptoManager.decryptPayload(entity.encryptedPayload)
        } else {
            null
        }

        return SavedItem(
            id = entity.id,
            itemType = entity.itemType,
            url = decrypted?.url,
            normalizedUrl = if (decrypted != null) entity.normalizedUrl else null,
            domain = if (decrypted != null) entity.domain else "private",
            platform = entity.platform,
            title = decrypted?.title ?: "Private Item (Locked)",
            description = decrypted?.description ?: "Unlock with PIN or biometrics to view",
            notes = decrypted?.notes ?: "",
            thumbnailPath = decrypted?.thumbnailPath,
            mediaUri = if (decrypted != null) entity.mediaUri else null,
            fileHash = entity.fileHash,
            perceptualHash = entity.perceptualHash,
            ocrText = decrypted?.ocrText ?: "",
            category = entity.category,
            categoryConfidence = entity.categoryConfidence,
            isManuallyCategorized = entity.isManuallyCategorized,
            isFavorite = entity.isFavorite,
            isPinned = entity.isPinned,
            isArchived = entity.isArchived,
            isReadOrWatched = entity.isReadOrWatched,
            availabilityStatus = entity.availabilityStatus,
            lastCheckedAt = entity.lastCheckedAt,
            durationMs = entity.durationMs,
            fileSizeBytes = entity.fileSizeBytes,
            sourceFolder = entity.sourceFolder,
            isPrivate = true,
            isLockedRedacted = decrypted == null,
            createdAt = entity.createdAt,
            lastViewedAt = entity.lastViewedAt,
            tags = if (decrypted != null) tags else emptyList(),
            collectionIds = collectionIds,
        )
    }

    private fun resolveDisplayName(uri: Uri): String {
        runCatching {
            context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
                if (c.moveToFirst()) {
                    val idx = c.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    if (idx >= 0) return c.getString(idx)
                }
            }
        }
        return uri.lastPathSegment?.substringAfterLast('/') ?: "Capture"
    }

    private fun computeWeeklyActivity(items: List<SavedItem>): List<DayActivity> {
        val cal = Calendar.getInstance()
        val fmt = SimpleDateFormat("EEE", Locale.US)
        val result = mutableListOf<DayActivity>()
        for (offset in 6 downTo 0) {
            val dayCal = Calendar.getInstance().apply {
                timeInMillis = cal.timeInMillis
                add(Calendar.DAY_OF_YEAR, -offset)
                set(Calendar.HOUR_OF_DAY, 0)
                set(Calendar.MINUTE, 0)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }
            val start = dayCal.timeInMillis
            val end = start + TimeUnit.DAYS.toMillis(1)
            val count = items.count { it.createdAt in start until end }
            result += DayActivity(fmt.format(Date(start)), count)
        }
        return result
    }

    private fun calculateAppStorageBytes(): Long {
        var total = 0L
        val thumbDir = File(context.filesDir, "thumbnails")
        thumbDir.listFiles()?.forEach { total += it.length() }
        val dbFile = context.getDatabasePath("mono_save.db")
        if (dbFile.exists()) total += dbFile.length()
        return total
    }
}
