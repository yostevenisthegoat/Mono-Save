package com.example.data.backup

import android.content.Context
import android.net.Uri
import com.example.data.local.CollectionEntity
import com.example.data.local.ItemCollectionCrossRef
import com.example.data.local.ItemTagCrossRef
import com.example.data.local.MonoSaveDao
import com.example.data.local.ReminderEntity
import com.example.data.local.SavedItemEntity
import com.example.data.local.SavedItemFtsEntity
import com.example.data.local.TagEntity
import com.example.domain.model.AvailabilityStatus
import com.example.domain.model.BuiltInCollections
import com.example.domain.model.ItemType
import com.example.domain.model.PlatformType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

@Serializable
data class BackupSavedItemDto(
    val id: String,
    val itemType: String,
    val url: String? = null,
    val normalizedUrl: String? = null,
    val domain: String? = null,
    val platform: String,
    val title: String,
    val description: String = "",
    val notes: String = "",
    val thumbnailFileName: String? = null,
    val mediaUri: String? = null,
    val fileHash: String? = null,
    val perceptualHash: String? = null,
    val ocrText: String = "",
    val category: String = "Unsorted",
    val categoryConfidence: Float = 0f,
    val isManuallyCategorized: Boolean = false,
    val isFavorite: Boolean = false,
    val isPinned: Boolean = false,
    val isArchived: Boolean = false,
    val isReadOrWatched: Boolean = false,
    val availabilityStatus: String = "NOT_CHECKED",
    val lastCheckedAt: Long? = null,
    val durationMs: Long = 0L,
    val fileSizeBytes: Long = 0L,
    val sourceFolder: String? = null,
    val isPrivate: Boolean = false,
    val encryptedPayload: String? = null,
    val createdAt: Long = 0L,
    val lastViewedAt: Long? = null,
)

@Serializable
data class BackupCollectionDto(
    val id: String,
    val name: String,
    val description: String = "",
    val iconKey: String = "folder",
    val colorKey: String = "lavender",
    val parentCollectionId: String? = null,
    val isSystem: Boolean = false,
    val isSmart: Boolean = false,
    val smartRuleJson: String? = null,
    val isPrivate: Boolean = false,
    val sortOrder: Int = 100,
    val createdAt: Long = 0L,
)

@Serializable
data class BackupItemCollectionDto(
    val itemId: String,
    val collectionId: String,
    val addedAt: Long,
)

@Serializable
data class BackupTagDto(
    val itemId: String,
    val tagName: String,
)

@Serializable
data class BackupReminderDto(
    val id: String,
    val itemId: String,
    val title: String,
    val note: String = "",
    val triggerAtMillis: Long,
    val isCompleted: Boolean = false,
    val createdAt: Long = 0L,
)

@Serializable
data class MonoSaveBackupManifest(
    val schemaVersion: Int = 1,
    val appVersion: String = "1.0.0",
    val exportedAt: Long = System.currentTimeMillis(),
    val items: List<BackupSavedItemDto> = emptyList(),
    val collections: List<BackupCollectionDto> = emptyList(),
    val itemCollections: List<BackupItemCollectionDto> = emptyList(),
    val itemTags: List<BackupTagDto> = emptyList(),
    val reminders: List<BackupReminderDto> = emptyList(),
)

data class BackupPreview(
    val schemaVersion: Int,
    val exportedAt: Long,
    val itemCount: Int,
    val collectionCount: Int,
    val reminderCount: Int,
    val duplicateCount: Int,
    val isCompatible: Boolean,
)

class BackupExportManager(
    private val context: Context,
    private val dao: MonoSaveDao,
) {
    private val json = Json { prettyPrint = true; ignoreUnknownKeys = true; encodeDefaults = true }

    suspend fun createZipBackup(destinationUri: Uri): Result<Int> = withContext(Dispatchers.IO) {
        runCatching {
            val items = dao.getAllItemsOnce()
            val collections = dao.getAllCollectionsOnce()
            val itemCollections = dao.getAllItemCollectionRefsOnce()
            val itemTags = dao.getAllItemTagRefsOnce()
            val reminders = dao.getAllRemindersOnce()

            val manifest = MonoSaveBackupManifest(
                schemaVersion = 1,
                exportedAt = System.currentTimeMillis(),
                items = items.map { item ->
                    val thumbName = item.thumbnailPath?.let { File(it).takeIf(File::exists)?.name }
                    BackupSavedItemDto(
                        id = item.id,
                        itemType = item.itemType.name,
                        url = item.url,
                        normalizedUrl = item.normalizedUrl,
                        domain = item.domain,
                        platform = item.platform.name,
                        title = item.title,
                        description = item.description,
                        notes = item.notes,
                        thumbnailFileName = thumbName,
                        mediaUri = item.mediaUri,
                        fileHash = item.fileHash,
                        perceptualHash = item.perceptualHash,
                        ocrText = item.ocrText,
                        category = item.category,
                        categoryConfidence = item.categoryConfidence,
                        isManuallyCategorized = item.isManuallyCategorized,
                        isFavorite = item.isFavorite,
                        isPinned = item.isPinned,
                        isArchived = item.isArchived,
                        isReadOrWatched = item.isReadOrWatched,
                        availabilityStatus = item.availabilityStatus.name,
                        lastCheckedAt = item.lastCheckedAt,
                        durationMs = item.durationMs,
                        fileSizeBytes = item.fileSizeBytes,
                        sourceFolder = item.sourceFolder,
                        isPrivate = item.isPrivate,
                        encryptedPayload = item.encryptedPayload,
                        createdAt = item.createdAt,
                        lastViewedAt = item.lastViewedAt,
                    )
                },
                collections = collections.map { c ->
                    BackupCollectionDto(
                        id = c.id,
                        name = c.name,
                        description = c.description,
                        iconKey = c.iconKey,
                        colorKey = c.colorKey,
                        parentCollectionId = c.parentCollectionId,
                        isSystem = c.isSystem,
                        isSmart = c.isSmart,
                        smartRuleJson = c.smartRuleJson,
                        isPrivate = c.isPrivate,
                        sortOrder = c.sortOrder,
                        createdAt = c.createdAt,
                    )
                },
                itemCollections = itemCollections.map {
                    BackupItemCollectionDto(it.itemId, it.collectionId, it.addedAt)
                },
                itemTags = itemTags.map { BackupTagDto(it.itemId, it.tagName) },
                reminders = reminders.map {
                    BackupReminderDto(it.id, it.itemId, it.title, it.note, it.triggerAtMillis, it.isCompleted, it.createdAt)
                },
            )

            context.contentResolver.openOutputStream(destinationUri)?.use { os ->
                ZipOutputStream(os).use { zos ->
                    zos.putNextEntry(ZipEntry("manifest.json"))
                    zos.write(json.encodeToString(manifest).toByteArray(Charsets.UTF_8))
                    zos.closeEntry()

                    val addedThumbs = mutableSetOf<String>()
                    items.forEach { item ->
                        val path = item.thumbnailPath ?: return@forEach
                        val file = File(path)
                        if (file.exists() && addedThumbs.add(file.name)) {
                            zos.putNextEntry(ZipEntry("thumbnails/${file.name}"))
                            file.inputStream().use { it.copyTo(zos) }
                            zos.closeEntry()
                        }
                    }
                }
            } ?: error("Unable to open backup destination")

            items.size
        }
    }

    suspend fun inspectBackup(sourceUri: Uri): Result<BackupPreview> = withContext(Dispatchers.IO) {
        runCatching {
            val manifest = readManifestFromZip(sourceUri)
            val existingIds = dao.getAllItemsOnce().map { it.id }.toSet()
            val duplicateCount = manifest.items.count { it.id in existingIds }
            BackupPreview(
                schemaVersion = manifest.schemaVersion,
                exportedAt = manifest.exportedAt,
                itemCount = manifest.items.size,
                collectionCount = manifest.collections.size,
                reminderCount = manifest.reminders.size,
                duplicateCount = duplicateCount,
                isCompatible = manifest.schemaVersion in 1..1,
            )
        }
    }

    suspend fun restoreBackup(sourceUri: Uri, overwriteExisting: Boolean): Result<Int> = withContext(Dispatchers.IO) {
        runCatching {
            val manifest = readManifestFromZip(sourceUri)
            require(manifest.schemaVersion == 1) { "Unsupported backup schema version: ${manifest.schemaVersion}" }

            // Extract thumbnails first
            val thumbDir = File(context.filesDir, "thumbnails").apply { mkdirs() }
            context.contentResolver.openInputStream(sourceUri)?.use { input ->
                ZipInputStream(input).use { zis ->
                    var entry = zis.nextEntry
                    while (entry != null) {
                        if (!entry.isDirectory && entry.name.startsWith("thumbnails/")) {
                            val cleanName = File(entry.name).name
                            val outFile = File(thumbDir, cleanName)
                            outFile.outputStream().use { zis.copyTo(it) }
                        }
                        zis.closeEntry()
                        entry = zis.nextEntry
                    }
                }
            }

            dao.insertCollectionsIgnore(BuiltInCollections.systemDefaults())
            manifest.collections.forEach { c ->
                if (!c.isSystem) {
                    dao.insertCollection(
                        CollectionEntity(
                            id = c.id,
                            name = c.name,
                            description = c.description,
                            iconKey = c.iconKey,
                            colorKey = c.colorKey,
                            parentCollectionId = c.parentCollectionId,
                            isSystem = false,
                            isSmart = c.isSmart,
                            smartRuleJson = c.smartRuleJson,
                            isPrivate = c.isPrivate,
                            sortOrder = c.sortOrder,
                            createdAt = c.createdAt,
                        ),
                    )
                }
            }

            val existingIds = dao.getAllItemsOnce().map { it.id }.toSet()
            var importedCount = 0
            manifest.items.forEach { dto ->
                if (!overwriteExisting && dto.id in existingIds) return@forEach
                val restoredThumb = dto.thumbnailFileName?.let { File(thumbDir, it).takeIf(File::exists)?.absolutePath }
                val entity = SavedItemEntity(
                    id = dto.id,
                    itemType = runCatching { ItemType.valueOf(dto.itemType) }.getOrDefault(ItemType.LINK),
                    url = dto.url,
                    normalizedUrl = dto.normalizedUrl,
                    domain = dto.domain,
                    platform = runCatching { PlatformType.valueOf(dto.platform) }.getOrDefault(PlatformType.WEBSITE),
                    title = dto.title,
                    description = dto.description,
                    notes = dto.notes,
                    thumbnailPath = restoredThumb,
                    mediaUri = dto.mediaUri,
                    fileHash = dto.fileHash,
                    perceptualHash = dto.perceptualHash,
                    ocrText = dto.ocrText,
                    category = dto.category,
                    categoryConfidence = dto.categoryConfidence,
                    isManuallyCategorized = dto.isManuallyCategorized,
                    isFavorite = dto.isFavorite,
                    isPinned = dto.isPinned,
                    isArchived = dto.isArchived,
                    isReadOrWatched = dto.isReadOrWatched,
                    availabilityStatus = runCatching { AvailabilityStatus.valueOf(dto.availabilityStatus) }
                        .getOrDefault(AvailabilityStatus.NOT_CHECKED),
                    lastCheckedAt = dto.lastCheckedAt,
                    durationMs = dto.durationMs,
                    fileSizeBytes = dto.fileSizeBytes,
                    sourceFolder = dto.sourceFolder,
                    isPrivate = dto.isPrivate,
                    encryptedPayload = dto.encryptedPayload,
                    createdAt = dto.createdAt,
                    lastViewedAt = dto.lastViewedAt,
                )
                dao.insertItem(entity)
                val itemTagNames = manifest.itemTags.filter { it.itemId == dto.id }.map { it.tagName }
                if (!entity.isPrivate) {
                    dao.deleteFtsByItemId(entity.id)
                    dao.insertFts(
                        SavedItemFtsEntity(
                            itemId = entity.id,
                            title = entity.title,
                            url = entity.url.orEmpty(),
                            domain = entity.domain.orEmpty(),
                            description = entity.description,
                            notes = entity.notes,
                            category = entity.category,
                            ocrText = entity.ocrText,
                            tagsText = itemTagNames.joinToString(" "),
                        ),
                    )
                }
                importedCount++
            }

            manifest.itemCollections.forEach { ref ->
                runCatching {
                    dao.insertItemCollectionRef(ItemCollectionCrossRef(ref.itemId, ref.collectionId, ref.addedAt))
                }
            }
            manifest.itemTags.forEach { tagRef ->
                runCatching {
                    dao.insertTag(TagEntity(name = tagRef.tagName))
                    dao.insertItemTagRef(ItemTagCrossRef(tagRef.itemId, tagRef.tagName))
                }
            }
            manifest.reminders.forEach { r ->
                runCatching {
                    dao.insertReminder(
                        ReminderEntity(
                            id = r.id,
                            itemId = r.itemId,
                            title = r.title,
                            note = r.note,
                            triggerAtMillis = r.triggerAtMillis,
                            isCompleted = r.isCompleted,
                            createdAt = r.createdAt,
                        ),
                    )
                }
            }

            importedCount
        }
    }

    suspend fun exportJson(destinationUri: Uri): Result<Int> = withContext(Dispatchers.IO) {
        runCatching {
            val items = dao.getAllItemsOnce().filter { !it.isPrivate }
            val collections = dao.getAllCollectionsOnce()
            val refs = dao.getAllItemCollectionRefsOnce()
            val tagRefs = dao.getAllItemTagRefsOnce()
            val manifest = MonoSaveBackupManifest(
                schemaVersion = 1,
                items = items.map {
                    BackupSavedItemDto(
                        id = it.id,
                        itemType = it.itemType.name,
                        url = it.url,
                        normalizedUrl = it.normalizedUrl,
                        domain = it.domain,
                        platform = it.platform.name,
                        title = it.title,
                        description = it.description,
                        notes = it.notes,
                        category = it.category,
                        ocrText = it.ocrText,
                        isFavorite = it.isFavorite,
                        isArchived = it.isArchived,
                        createdAt = it.createdAt,
                    )
                },
                collections = collections.filter { !it.isPrivate }.map {
                    BackupCollectionDto(it.id, it.name, it.description, it.iconKey, it.colorKey, isSystem = it.isSystem, isSmart = it.isSmart)
                },
                itemCollections = refs.map { BackupItemCollectionDto(it.itemId, it.collectionId, it.addedAt) },
                itemTags = tagRefs.map { BackupTagDto(it.itemId, it.tagName) },
            )
            context.contentResolver.openOutputStream(destinationUri)?.use { os ->
                os.write(json.encodeToString(manifest).toByteArray(Charsets.UTF_8))
            } ?: error("Unable to open JSON export destination")
            items.size
        }
    }

    suspend fun exportCsv(destinationUri: Uri): Result<Int> = withContext(Dispatchers.IO) {
        runCatching {
            val items = dao.getAllItemsOnce().filter { !it.isPrivate }
            val tagMap = dao.getAllItemTagRefsOnce().groupBy { it.itemId }
            val dateFmt = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US)

            val sb = StringBuilder()
            sb.appendLine("Title,Type,Platform,Domain,URL,Category,Tags,Favorite,Archived,Notes,SavedAt")
            items.forEach { item ->
                val tags = tagMap[item.id]?.joinToString(";") { it.tagName }.orEmpty()
                val row = listOf(
                    item.title,
                    item.itemType.name,
                    item.platform.displayName,
                    item.domain.orEmpty(),
                    item.url.orEmpty(),
                    item.category,
                    tags,
                    item.isFavorite.toString(),
                    item.isArchived.toString(),
                    item.notes,
                    dateFmt.format(Date(item.createdAt)),
                ).joinToString(",") { csvEscape(it) }
                sb.appendLine(row)
            }
            context.contentResolver.openOutputStream(destinationUri)?.use { os ->
                os.write(sb.toString().toByteArray(Charsets.UTF_8))
            } ?: error("Unable to open CSV export destination")
            items.size
        }
    }

    suspend fun exportHtmlBookmarks(destinationUri: Uri): Result<Int> = withContext(Dispatchers.IO) {
        runCatching {
            val links = dao.getAllItemsOnce().filter { it.itemType == ItemType.LINK && !it.isPrivate && !it.url.isNullOrBlank() }
            val sb = StringBuilder()
            sb.appendLine("<!DOCTYPE NETSCAPE-Bookmark-file-1>")
            sb.appendLine("<META HTTP-EQUIV=\"Content-Type\" CONTENT=\"text/html; charset=UTF-8\">")
            sb.appendLine("<TITLE>Mono Save Bookmarks</TITLE>")
            sb.appendLine("<H1>Mono Save Bookmarks</H1>")
            sb.appendLine("<DL><p>")
            links.forEach { item ->
                val epochSec = item.createdAt / 1000L
                val safeTitle = htmlEscape(item.title)
                val safeUrl = htmlEscape(item.url.orEmpty())
                sb.appendLine("    <DT><A HREF=\"$safeUrl\" ADD_DATE=\"$epochSec\">$safeTitle</A>")
                if (item.notes.isNotBlank() || item.description.isNotBlank()) {
                    sb.appendLine("    <DD>${htmlEscape(item.notes.ifBlank { item.description })}")
                }
            }
            sb.appendLine("</DL><p>")
            context.contentResolver.openOutputStream(destinationUri)?.use { os ->
                os.write(sb.toString().toByteArray(Charsets.UTF_8))
            } ?: error("Unable to open HTML export destination")
            links.size
        }
    }

    private fun readManifestFromZip(uri: Uri): MonoSaveBackupManifest {
        context.contentResolver.openInputStream(uri)?.use { input ->
            ZipInputStream(input).use { zis ->
                var entry = zis.nextEntry
                while (entry != null) {
                    if (entry.name == "manifest.json") {
                        val content = zis.readBytes().toString(Charsets.UTF_8)
                        return json.decodeFromString<MonoSaveBackupManifest>(content)
                    }
                    zis.closeEntry()
                    entry = zis.nextEntry
                }
            }
        }
        error("Backup archive is missing manifest.json")
    }

    private fun csvEscape(value: String): String {
        val clean = value.replace("\r\n", " ").replace("\n", " ")
        return if (clean.contains(',') || clean.contains('"')) {
            "\"${clean.replace("\"", "\"\"")}\""
        } else {
            clean
        }
    }

    private fun htmlEscape(value: String): String =
        value.replace("&", "&amp;")
            .replace("<", "&lt;")
            .replace(">", "&gt;")
            .replace("\"", "&quot;")
}
