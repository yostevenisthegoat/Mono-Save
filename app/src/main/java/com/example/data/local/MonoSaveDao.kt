package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface MonoSaveDao {

    @Query("SELECT * FROM saved_items ORDER BY createdAt DESC")
    fun observeAllItems(): Flow<List<SavedItemEntity>>

    @Query("SELECT * FROM saved_items ORDER BY createdAt DESC")
    suspend fun getAllItemsOnce(): List<SavedItemEntity>

    @Query("SELECT * FROM saved_items WHERE id = :id")
    fun observeItemById(id: String): Flow<SavedItemEntity?>

    @Query("SELECT * FROM saved_items WHERE id = :id")
    suspend fun getItemById(id: String): SavedItemEntity?

    @Query("SELECT * FROM saved_items WHERE normalizedUrl = :normalizedUrl LIMIT 1")
    suspend fun findByNormalizedUrl(normalizedUrl: String): SavedItemEntity?

    @Query("SELECT * FROM saved_items WHERE mediaUri = :mediaUri LIMIT 1")
    suspend fun findByMediaUri(mediaUri: String): SavedItemEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertItem(item: SavedItemEntity)

    @Update
    suspend fun updateItem(item: SavedItemEntity)

    @Query("DELETE FROM saved_items WHERE id = :id")
    suspend fun deleteItemById(id: String)

    @Query("DELETE FROM saved_items WHERE id IN (:ids)")
    suspend fun deleteItemsByIds(ids: List<String>)

    @Query("UPDATE saved_items SET isArchived = :archived WHERE id IN (:ids)")
    suspend fun setArchivedBulk(ids: List<String>, archived: Boolean)

    @Query("UPDATE saved_items SET lastViewedAt = NULL")
    suspend fun clearViewingHistory()

    @Query("UPDATE saved_items SET lastViewedAt = NULL WHERE id = :itemId")
    suspend fun clearViewingHistoryItem(itemId: String)

    // FTS4 Index Management
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertFts(fts: SavedItemFtsEntity)

    @Query("DELETE FROM saved_items_fts WHERE itemId = :itemId")
    suspend fun deleteFtsByItemId(itemId: String)

    @Query("SELECT itemId FROM saved_items_fts WHERE saved_items_fts MATCH :matchQuery")
    suspend fun searchFtsItemIds(matchQuery: String): List<String>

    // Collections
    @Query("SELECT * FROM collections ORDER BY sortOrder ASC, createdAt ASC")
    fun observeAllCollections(): Flow<List<CollectionEntity>>

    @Query("SELECT * FROM collections ORDER BY sortOrder ASC, createdAt ASC")
    suspend fun getAllCollectionsOnce(): List<CollectionEntity>

    @Query("SELECT * FROM collections WHERE id = :id")
    suspend fun getCollectionById(id: String): CollectionEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCollection(collection: CollectionEntity)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertCollectionsIgnore(collections: List<CollectionEntity>)

    @Update
    suspend fun updateCollection(collection: CollectionEntity)

    @Query("DELETE FROM collections WHERE id = :id AND isSystem = 0")
    suspend fun deleteCustomCollection(id: String)

    // Item-Collection CrossRefs
    @Query("SELECT * FROM item_collection_cross_ref")
    fun observeAllItemCollectionRefs(): Flow<List<ItemCollectionCrossRef>>

    @Query("SELECT * FROM item_collection_cross_ref")
    suspend fun getAllItemCollectionRefsOnce(): List<ItemCollectionCrossRef>

    @Query("SELECT collectionId FROM item_collection_cross_ref WHERE itemId = :itemId")
    suspend fun getCollectionIdsForItem(itemId: String): List<String>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertItemCollectionRef(ref: ItemCollectionCrossRef)

    @Query("DELETE FROM item_collection_cross_ref WHERE itemId = :itemId AND collectionId = :collectionId")
    suspend fun deleteItemCollectionRef(itemId: String, collectionId: String)

    @Query("DELETE FROM item_collection_cross_ref WHERE itemId = :itemId")
    suspend fun clearItemCollections(itemId: String)

    // Tags
    @Query("SELECT * FROM tags ORDER BY usageCount DESC, name ASC")
    fun observeAllTags(): Flow<List<TagEntity>>

    @Query("SELECT * FROM tags ORDER BY usageCount DESC, name ASC")
    suspend fun getAllTagsOnce(): List<TagEntity>

    @Query("SELECT * FROM item_tag_cross_ref")
    fun observeAllItemTagRefs(): Flow<List<ItemTagCrossRef>>

    @Query("SELECT * FROM item_tag_cross_ref")
    suspend fun getAllItemTagRefsOnce(): List<ItemTagCrossRef>

    @Query("SELECT tagName FROM item_tag_cross_ref WHERE itemId = :itemId")
    suspend fun getTagsForItem(itemId: String): List<String>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTag(tag: TagEntity)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertItemTagRef(ref: ItemTagCrossRef)

    @Query("DELETE FROM item_tag_cross_ref WHERE itemId = :itemId")
    suspend fun clearTagsForItem(itemId: String)

    @Query("DELETE FROM tags WHERE name = :name")
    suspend fun deleteTag(name: String)

    // Reminders
    @Query("SELECT * FROM reminders ORDER BY isCompleted ASC, triggerAtMillis ASC")
    fun observeAllReminders(): Flow<List<ReminderEntity>>

    @Query("SELECT * FROM reminders ORDER BY isCompleted ASC, triggerAtMillis ASC")
    suspend fun getAllRemindersOnce(): List<ReminderEntity>

    @Query("SELECT * FROM reminders WHERE itemId = :itemId ORDER BY triggerAtMillis ASC")
    fun observeRemindersForItem(itemId: String): Flow<List<ReminderEntity>>

    @Query("SELECT * FROM reminders WHERE id = :id")
    suspend fun getReminderById(id: String): ReminderEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertReminder(reminder: ReminderEntity)

    @Query("UPDATE reminders SET isCompleted = :completed WHERE id = :id")
    suspend fun setReminderCompleted(id: String, completed: Boolean)

    @Query("DELETE FROM reminders WHERE id = :id")
    suspend fun deleteReminder(id: String)

    // Search History
    @Query("SELECT * FROM search_history ORDER BY searchedAt DESC LIMIT 12")
    fun observeSearchHistory(): Flow<List<SearchHistoryEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSearchHistory(entry: SearchHistoryEntity)

    @Query("DELETE FROM search_history WHERE `query` = :query")
    suspend fun deleteSearchHistory(query: String)

    @Query("DELETE FROM search_history")
    suspend fun clearSearchHistory()

    @Transaction
    suspend fun replaceItemTags(itemId: String, tags: List<String>) {
        clearTagsForItem(itemId)
        val cleanTags = tags.map { it.trim() }.filter { it.isNotBlank() }.distinctBy { it.lowercase() }
        val now = System.currentTimeMillis()
        cleanTags.forEach { tag ->
            insertTag(TagEntity(name = tag, usageCount = 1, createdAt = now))
            insertItemTagRef(ItemTagCrossRef(itemId = itemId, tagName = tag))
        }
    }
}
