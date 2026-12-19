package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "favorites")
data class FavoriteEntity(
    @PrimaryKey val trackId: Long,
    val addedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "playlists")
data class PlaylistEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "playlist_tracks",
    primaryKeys = ["playlistId", "trackId"]
)
data class PlaylistTrackEntity(
    val playlistId: Long,
    val trackId: Long,
    val position: Int,
    val addedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "track_stats")
data class TrackStatsEntity(
    @PrimaryKey val trackId: Long,
    val playCount: Int = 0,
    val lastPlayedAt: Long = 0L
)

@Entity(tableName = "listening_events")
data class ListeningEventEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val trackId: Long,
    val artist: String,
    val playedAt: Long,
    val durationListenedMs: Long
)

@Entity(tableName = "hidden_folders")
data class HiddenFolderEntity(
    @PrimaryKey val folderPath: String,
    val hiddenAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "search_history")
data class SearchHistoryEntity(
    @PrimaryKey val query: String,
    val searchedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "track_overrides")
data class TrackOverrideEntity(
    @PrimaryKey val trackId: Long,
    val title: String? = null,
    val artist: String? = null,
    val album: String? = null,
    val genre: String? = null
)

@Entity(tableName = "custom_eq_presets")
data class CustomEqPresetEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val mode: String,
    val bands10Csv: String,
    val bands31Csv: String,
    val parametricJson: String,
    val preampDb: Float = 0f,
    val bassDb: Float = 0f,
    val trebleDb: Float = 0f,
    val stereoWidth: Float = 0f,
    val balance: Float = 0f,
    val monoDownmix: Boolean = false
)

@Entity(tableName = "eq_auto_rules")
data class EqAutoRuleEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val ruleType: String, // DEVICE, GENRE, ALBUM, TRACK
    val matchKey: String,
    val presetId: Long
)

@Entity(tableName = "saf_folders")
data class SafFolderEntity(
    @PrimaryKey val treeUri: String,
    val displayName: String,
    val addedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "cached_tracks")
data class CachedTrackEntity(
    @PrimaryKey val id: Long,
    val contentUri: String,
    val title: String,
    val artist: String,
    val album: String,
    val albumId: Long,
    val albumArtUri: String?,
    val genre: String,
    val folderPath: String,
    val folderName: String,
    val filePath: String,
    val durationMs: Long,
    val dateAddedSec: Long,
    val dateModifiedSec: Long,
    val year: Int,
    val sizeBytes: Long,
    val mimeType: String,
    val bitrateKbps: Int = 0,
    val sampleRateHz: Int = 0,
    val bitDepth: Int = 16,
    val replayGainDb: Float = 0f,
    val isSaf: Boolean = false
)

@Entity(tableName = "skin_slots")
data class SkinSlotEntity(
    @PrimaryKey val slot: Int, // 1..3
    val name: String,
    val jsonPayload: String,
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "fetched_artwork")
data class FetchedArtworkEntity(
    @PrimaryKey val cacheKey: String,
    val queryTitle: String,
    val localPath: String,
    val sourceApi: String,
    val fetchedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "cue_tracks")
data class CueTrackEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val cueFilePath: String,
    val audioFilePath: String,
    val trackNumber: Int,
    val title: String,
    val artist: String,
    val album: String,
    val startMs: Long,
    val endMs: Long
)

@Entity(
    tableName = "play_sessions",
    indices = [
        androidx.room.Index(value = ["startedAtEpochMs"]),
        androidx.room.Index(value = ["artist"]),
        androidx.room.Index(value = ["genre"]),
        androidx.room.Index(value = ["format"]),
        androidx.room.Index(value = ["outputRoute"])
    ]
)
data class PlaySessionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val trackId: Long,
    val trackUri: String,
    val title: String,
    val artist: String,
    val album: String,
    val genre: String,
    val format: String,
    val bitrateKbps: Int = 0,
    val folderPath: String = "",
    val artworkUri: String? = null,
    val startedAtEpochMs: Long,
    val listenedMs: Long,
    val trackDurationMs: Long = 0L,
    val playbackSpeed: Float = 1.0f,
    val completedCount: Int = 0,
    val seekCount: Int = 0,
    val skipCount: Int = 0,
    val outputRoute: String = "Speaker"
)

@Entity(tableName = "track_bookmarks")
data class TrackBookmarkEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val trackId: Long,
    val positionMs: Long,
    val note: String,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "track_ratings")
data class TrackRatingEntity(
    @PrimaryKey val trackId: Long,
    val halfStars: Int, // 1..10 (0.5★..5.0★)
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "trash_bin")
data class TrashBinEntity(
    @PrimaryKey val trackId: Long,
    val title: String,
    val artist: String,
    val filePath: String,
    val deletedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "focus_sessions")
data class FocusSessionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val workMin: Int,
    val breakMin: Int,
    val completedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "music_alarms")
data class MusicAlarmEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val hour: Int,
    val minute: Int,
    val enabled: Boolean = true,
    val label: String = "Morning Music",
    val trackId: Long = 0L
)
