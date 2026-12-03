package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverter
import androidx.room.TypeConverters
import com.example.domain.model.AvailabilityStatus
import com.example.domain.model.BuiltInCollections
import com.example.domain.model.ItemType
import com.example.domain.model.PlatformType
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class MonoSaveTypeConverters {
    @TypeConverter
    fun fromItemType(value: ItemType): String = value.name

    @TypeConverter
    fun toItemType(value: String): ItemType =
        runCatching { ItemType.valueOf(value) }.getOrDefault(ItemType.LINK)

    @TypeConverter
    fun fromPlatformType(value: PlatformType): String = value.name

    @TypeConverter
    fun toPlatformType(value: String): PlatformType =
        runCatching { PlatformType.valueOf(value) }.getOrDefault(PlatformType.WEBSITE)

    @TypeConverter
    fun fromAvailabilityStatus(value: AvailabilityStatus): String = value.name

    @TypeConverter
    fun toAvailabilityStatus(value: String): AvailabilityStatus =
        runCatching { AvailabilityStatus.valueOf(value) }.getOrDefault(AvailabilityStatus.NOT_CHECKED)
}

@Database(
    entities = [
        SavedItemEntity::class,
        SavedItemFtsEntity::class,
        CollectionEntity::class,
        ItemCollectionCrossRef::class,
        TagEntity::class,
        ItemTagCrossRef::class,
        ReminderEntity::class,
        SearchHistoryEntity::class,
    ],
    version = 1,
    exportSchema = false,
)
@TypeConverters(MonoSaveTypeConverters::class)
abstract class MonoSaveDatabase : RoomDatabase() {
    abstract fun monoSaveDao(): MonoSaveDao

    companion object {
        @Volatile
        private var INSTANCE: MonoSaveDatabase? = null

        fun getInstance(context: Context): MonoSaveDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: buildDatabase(context.applicationContext).also { INSTANCE = it }
            }
        }

        private fun buildDatabase(context: Context): MonoSaveDatabase {
            lateinit var db: MonoSaveDatabase
            db = Room.databaseBuilder(
                context,
                MonoSaveDatabase::class.java,
                "mono_save.db",
            )
                .addCallback(object : Callback() {
                    override fun onCreate(sqliteDb: androidx.sqlite.db.SupportSQLiteDatabase) {
                        super.onCreate(sqliteDb)
                        CoroutineScope(Dispatchers.IO).launch {
                            db.monoSaveDao().insertCollectionsIgnore(BuiltInCollections.systemDefaults())
                        }
                    }
                })
                .build()
            return db
        }
    }
}
