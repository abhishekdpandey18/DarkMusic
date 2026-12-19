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
        CueTrackEntity::class,
        PlaySessionEntity::class,
        TrackBookmarkEntity::class,
        TrackRatingEntity::class,
        TrashBinEntity::class,
        FocusSessionEntity::class,
        MusicAlarmEntity::class
    ],
    version = 6,
    exportSchema = false
)
abstract class DarkPlayerDatabase : RoomDatabase() {
    abstract fun dao(): DarkPlayerDao

    companion object {
        @Volatile
        private var INSTANCE: DarkPlayerDatabase? = null

        private val MIGRATION_4_5 = object : androidx.room.migration.Migration(4, 5) {
            override fun migrate(db: androidx.sqlite.db.SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `play_sessions` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `trackId` INTEGER NOT NULL,
                        `trackUri` TEXT NOT NULL,
                        `title` TEXT NOT NULL,
                        `artist` TEXT NOT NULL,
                        `album` TEXT NOT NULL,
                        `genre` TEXT NOT NULL,
                        `format` TEXT NOT NULL,
                        `bitrateKbps` INTEGER NOT NULL,
                        `folderPath` TEXT NOT NULL,
                        `artworkUri` TEXT,
                        `startedAtEpochMs` INTEGER NOT NULL,
                        `listenedMs` INTEGER NOT NULL,
                        `trackDurationMs` INTEGER NOT NULL,
                        `playbackSpeed` REAL NOT NULL,
                        `completedCount` INTEGER NOT NULL,
                        `seekCount` INTEGER NOT NULL,
                        `skipCount` INTEGER NOT NULL,
                        `outputRoute` TEXT NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_play_sessions_startedAtEpochMs` ON `play_sessions` (`startedAtEpochMs`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_play_sessions_artist` ON `play_sessions` (`artist`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_play_sessions_genre` ON `play_sessions` (`genre`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_play_sessions_format` ON `play_sessions` (`format`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_play_sessions_outputRoute` ON `play_sessions` (`outputRoute`)")
            }
        }

        private val MIGRATION_5_6 = object : androidx.room.migration.Migration(5, 6) {
            override fun migrate(db: androidx.sqlite.db.SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `track_bookmarks` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `trackId` INTEGER NOT NULL,
                        `positionMs` INTEGER NOT NULL,
                        `note` TEXT NOT NULL,
                        `createdAt` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `track_ratings` (
                        `trackId` INTEGER PRIMARY KEY NOT NULL,
                        `halfStars` INTEGER NOT NULL,
                        `updatedAt` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `trash_bin` (
                        `trackId` INTEGER PRIMARY KEY NOT NULL,
                        `title` TEXT NOT NULL,
                        `artist` TEXT NOT NULL,
                        `filePath` TEXT NOT NULL,
                        `deletedAt` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `focus_sessions` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `workMin` INTEGER NOT NULL,
                        `breakMin` INTEGER NOT NULL,
                        `completedAt` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `music_alarms` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `hour` INTEGER NOT NULL,
                        `minute` INTEGER NOT NULL,
                        `enabled` INTEGER NOT NULL,
                        `label` TEXT NOT NULL,
                        `trackId` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
            }
        }

        fun getInstance(context: Context): DarkPlayerDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    DarkPlayerDatabase::class.java,
                    "dark_player.db"
                )
                    .addMigrations(MIGRATION_4_5, MIGRATION_5_6)
                    .fallbackToDestructiveMigration(dropAllTables = true)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
