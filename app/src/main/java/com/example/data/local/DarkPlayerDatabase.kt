package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        FavoriteEntity::class,
        PlaylistEntity::class,
        PlaylistTrackEntity::class,
        TrackStatsEntity::class,
        ListeningEventEntity::class,
        HiddenFolderEntity::class,
        SearchHistoryEntity::class,
        TrackOverrideEntity::class,
        CustomEqPresetEntity::class,
        EqAutoRuleEntity::class,
        SafFolderEntity::class,
        CachedTrackEntity::class,
        SkinSlotEntity::class,
        FetchedArtworkEntity::class,
        CueTrackEntity::class
    ],
    version = 4,
    exportSchema = false
)
abstract class DarkPlayerDatabase : RoomDatabase() {
    abstract fun dao(): DarkPlayerDao

    companion object {
        @Volatile
        private var INSTANCE: DarkPlayerDatabase? = null

        fun getInstance(context: Context): DarkPlayerDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    DarkPlayerDatabase::class.java,
                    "dark_player.db"
                )
                    .fallbackToDestructiveMigration(dropAllTables = true)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
