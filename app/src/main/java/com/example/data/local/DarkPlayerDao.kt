package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface DarkPlayerDao {
    // Favorites
    @Query("SELECT trackId FROM favorites ORDER BY addedAt DESC")
    fun observeFavoriteIds(): Flow<List<Long>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertFavorite(entity: FavoriteEntity)

    @Query("DELETE FROM favorites WHERE trackId = :trackId")
    suspend fun deleteFavorite(trackId: Long)

    @Query("SELECT * FROM favorites")
    suspend fun getAllFavorites(): List<FavoriteEntity>

    // Playlists
    @Query("SELECT * FROM playlists ORDER BY createdAt DESC")
    fun observePlaylists(): Flow<List<PlaylistEntity>>

    @Query("SELECT * FROM playlist_tracks ORDER BY playlistId ASC, position ASC")
    fun observeAllPlaylistTracks(): Flow<List<PlaylistTrackEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPlaylist(entity: PlaylistEntity): Long

    @Query("UPDATE playlists SET name = :name WHERE id = :playlistId")
    suspend fun renamePlaylist(playlistId: Long, name: String)

    @Query("DELETE FROM playlists WHERE id = :playlistId")
    suspend fun deletePlaylist(playlistId: Long)

    @Query("DELETE FROM playlist_tracks WHERE playlistId = :playlistId")
    suspend fun clearPlaylistTracks(playlistId: Long)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPlaylistTrack(entity: PlaylistTrackEntity)

    @Query("DELETE FROM playlist_tracks WHERE playlistId = :playlistId AND trackId = :trackId")
    suspend fun removeTrackFromPlaylist(playlistId: Long, trackId: Long)

    @Query("SELECT COALESCE(MAX(position), -1) FROM playlist_tracks WHERE playlistId = :playlistId")
    suspend fun getMaxPositionForPlaylist(playlistId: Long): Int

    @Query("SELECT * FROM playlists")
    suspend fun getAllPlaylists(): List<PlaylistEntity>

    @Query("SELECT * FROM playlist_tracks ORDER BY position ASC")
    suspend fun getAllPlaylistTracks(): List<PlaylistTrackEntity>

    // Stats & Listening Events
    @Query("SELECT * FROM track_stats")
    fun observeTrackStats(): Flow<List<TrackStatsEntity>>

    @Query("SELECT * FROM track_stats")
    suspend fun getAllTrackStats(): List<TrackStatsEntity>

    @Query("SELECT * FROM track_stats WHERE trackId = :trackId")
    suspend fun getTrackStats(trackId: Long): TrackStatsEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertTrackStats(entity: TrackStatsEntity)

    @Query("SELECT * FROM listening_events WHERE playedAt >= :sinceTimestamp ORDER BY playedAt DESC")
    fun observeListeningEventsSince(sinceTimestamp: Long): Flow<List<ListeningEventEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertListeningEvent(event: ListeningEventEntity)

    // Hidden Folders
    @Query("SELECT folderPath FROM hidden_folders")
    fun observeHiddenFolders(): Flow<List<String>>

    @Query("SELECT folderPath FROM hidden_folders")
    suspend fun getAllHiddenFolders(): List<String>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertHiddenFolder(entity: HiddenFolderEntity)

    @Query("DELETE FROM hidden_folders WHERE folderPath = :folderPath")
    suspend fun deleteHiddenFolder(folderPath: String)

    // Search History
    @Query("SELECT query FROM search_history ORDER BY searchedAt DESC LIMIT 12")
    fun observeSearchHistory(): Flow<List<String>>

    @Query("SELECT * FROM search_history ORDER BY searchedAt DESC")
    suspend fun getAllSearchHistory(): List<SearchHistoryEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSearchHistory(entity: SearchHistoryEntity)

    @Query("DELETE FROM search_history WHERE query = :query")
    suspend fun deleteSearchHistory(query: String)

    @Query("DELETE FROM search_history")
    suspend fun clearSearchHistory()

    // Track Metadata Overrides
    @Query("SELECT * FROM track_overrides")
    fun observeTrackOverrides(): Flow<List<TrackOverrideEntity>>

    @Query("SELECT * FROM track_overrides")
    suspend fun getAllTrackOverrides(): List<TrackOverrideEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertTrackOverride(entity: TrackOverrideEntity)

    // Custom EQ Presets
    @Query("SELECT * FROM custom_eq_presets ORDER BY name ASC")
    fun observeCustomEqPresets(): Flow<List<CustomEqPresetEntity>>

    @Query("SELECT * FROM custom_eq_presets")
    suspend fun getAllCustomEqPresets(): List<CustomEqPresetEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCustomEqPreset(entity: CustomEqPresetEntity): Long

    @Query("DELETE FROM custom_eq_presets WHERE id = :id")
    suspend fun deleteCustomEqPreset(id: Long)

    // Smart EQ Auto-Assignment Rules
    @Query("SELECT * FROM eq_auto_rules")
    fun observeEqAutoRules(): Flow<List<EqAutoRuleEntity>>

    @Query("SELECT * FROM eq_auto_rules")
    suspend fun getAllEqAutoRules(): List<EqAutoRuleEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertEqAutoRule(entity: EqAutoRuleEntity): Long

    @Query("DELETE FROM eq_auto_rules WHERE id = :id")
    suspend fun deleteEqAutoRule(id: Long)

    // Custom SAF Folders
    @Query("SELECT * FROM saf_folders ORDER BY addedAt DESC")
    fun observeSafFolders(): Flow<List<SafFolderEntity>>

    @Query("SELECT * FROM saf_folders")
    suspend fun getAllSafFolders(): List<SafFolderEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSafFolder(entity: SafFolderEntity)

    @Query("DELETE FROM saf_folders WHERE treeUri = :treeUri")
    suspend fun deleteSafFolder(treeUri: String)

    // Incremental Cached Tracks Index (Room v3)
    @Query("SELECT * FROM cached_tracks ORDER BY dateAddedSec DESC")
    suspend fun getAllCachedTracks(): List<CachedTrackEntity>

    @Query("SELECT COUNT(*) FROM cached_tracks")
    suspend fun getCachedTrackCount(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCachedTracks(entities: List<CachedTrackEntity>)

    @Query("DELETE FROM cached_tracks WHERE id IN (:ids)")
    suspend fun deleteCachedTracksByIds(ids: List<Long>)

    @Query("DELETE FROM cached_tracks")
    suspend fun clearCachedTracks()

    // Custom Skin Slots (Room v4)
    @Query("SELECT * FROM skin_slots ORDER BY slot ASC")
    fun observeSkinSlots(): Flow<List<SkinSlotEntity>>

    @Query("SELECT * FROM skin_slots WHERE slot = :slot LIMIT 1")
    suspend fun getSkinSlot(slot: Int): SkinSlotEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSkinSlot(entity: SkinSlotEntity)

    @Query("DELETE FROM skin_slots WHERE slot = :slot")
    suspend fun deleteSkinSlot(slot: Int)

    // Auto-Downloaded Artwork Cache (Room v4)
    @Query("SELECT * FROM fetched_artwork WHERE cacheKey = :key LIMIT 1")
    suspend fun getFetchedArtwork(key: String): FetchedArtworkEntity?

    @Query("SELECT * FROM fetched_artwork")
    suspend fun getAllFetchedArtwork(): List<FetchedArtworkEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertFetchedArtwork(entity: FetchedArtworkEntity)

    @Query("DELETE FROM fetched_artwork")
    suspend fun clearFetchedArtwork()

    // CUE Sheet Virtual Tracks (Room v4)
    @Query("SELECT * FROM cue_tracks ORDER BY cueFilePath ASC, trackNumber ASC")
    fun observeCueTracks(): Flow<List<CueTrackEntity>>

    @Query("SELECT * FROM cue_tracks ORDER BY cueFilePath ASC, trackNumber ASC")
    suspend fun getAllCueTracks(): List<CueTrackEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCueTracks(entities: List<CueTrackEntity>)

    @Query("DELETE FROM cue_tracks WHERE cueFilePath = :cuePath")
    suspend fun deleteCueTracksByFile(cuePath: String)

    @Query("DELETE FROM cue_tracks")
    suspend fun clearCueTracks()

    // Offline Music Wrapped Play Sessions (Room v5)
    @Query("SELECT * FROM play_sessions WHERE startedAtEpochMs BETWEEN :startMs AND :endMs ORDER BY startedAtEpochMs DESC")
    suspend fun getPlaySessionsInRange(startMs: Long, endMs: Long): List<PlaySessionEntity>

    @Query("SELECT * FROM play_sessions ORDER BY startedAtEpochMs DESC")
    suspend fun getAllPlaySessions(): List<PlaySessionEntity>

    @Query("SELECT * FROM play_sessions ORDER BY startedAtEpochMs DESC")
    fun observeAllPlaySessions(): Flow<List<PlaySessionEntity>>

    @Query("SELECT MIN(startedAtEpochMs) FROM play_sessions")
    suspend fun getEarliestPlaySessionMs(): Long?

    @Query("SELECT COUNT(*) FROM play_sessions")
    suspend fun getPlaySessionCount(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPlaySession(session: PlaySessionEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPlaySessions(sessions: List<PlaySessionEntity>)

    @Query("DELETE FROM play_sessions WHERE startedAtEpochMs BETWEEN :startMs AND :endMs")
    suspend fun deletePlaySessionsInRange(startMs: Long, endMs: Long)

    @Query("DELETE FROM play_sessions")
    suspend fun clearAllPlaySessions()

    // Batch 3 & 4: Bookmarks, Ratings, Trash Bin, Focus Sessions & Music Alarms (Room v6)
    @Query("SELECT * FROM track_bookmarks WHERE trackId = :trackId ORDER BY positionMs ASC")
    fun observeBookmarksForTrack(trackId: Long): Flow<List<TrackBookmarkEntity>>

    @Query("SELECT * FROM track_bookmarks ORDER BY trackId ASC, positionMs ASC")
    suspend fun getAllBookmarks(): List<TrackBookmarkEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertBookmark(entity: TrackBookmarkEntity): Long

    @Query("DELETE FROM track_bookmarks WHERE id = :id")
    suspend fun deleteBookmark(id: Long)

    @Query("SELECT * FROM track_ratings")
    fun observeAllRatings(): Flow<List<TrackRatingEntity>>

    @Query("SELECT * FROM track_ratings")
    suspend fun getAllRatings(): List<TrackRatingEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertRating(entity: TrackRatingEntity)

    @Query("SELECT * FROM trash_bin ORDER BY deletedAt DESC")
    fun observeTrashBin(): Flow<List<TrashBinEntity>>

    @Query("SELECT * FROM trash_bin ORDER BY deletedAt DESC")
    suspend fun getAllTrashBin(): List<TrashBinEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTrashEntry(entity: TrashBinEntity)

    @Query("DELETE FROM trash_bin WHERE trackId = :trackId")
    suspend fun restoreFromTrash(trackId: Long)

    @Query("DELETE FROM trash_bin")
    suspend fun emptyTrashBin()

    @Query("SELECT * FROM focus_sessions ORDER BY completedAt DESC LIMIT 30")
    fun observeFocusSessions(): Flow<List<FocusSessionEntity>>

    @Query("SELECT * FROM focus_sessions ORDER BY completedAt DESC")
    suspend fun getAllFocusSessions(): List<FocusSessionEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertFocusSession(entity: FocusSessionEntity)

    @Query("SELECT * FROM music_alarms ORDER BY hour ASC, minute ASC")
    fun observeMusicAlarms(): Flow<List<MusicAlarmEntity>>

    @Query("SELECT * FROM music_alarms ORDER BY hour ASC, minute ASC")
    suspend fun getAllMusicAlarms(): List<MusicAlarmEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertMusicAlarm(entity: MusicAlarmEntity): Long

    @Query("DELETE FROM music_alarms WHERE id = :id")
    suspend fun deleteMusicAlarm(id: Long)
}
