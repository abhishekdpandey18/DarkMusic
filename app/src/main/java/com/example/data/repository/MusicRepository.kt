package com.example.data.repository

import android.net.Uri
import com.example.data.local.CachedTrackEntity
import com.example.data.local.CueTrackEntity
import com.example.data.local.CustomEqPresetEntity
import com.example.data.local.DarkPlayerDao
import com.example.data.local.DspJsonCodec
import com.example.data.local.EqAutoRuleEntity
import com.example.data.local.FavoriteEntity
import com.example.data.local.FetchedArtworkEntity
import com.example.data.local.HiddenFolderEntity
import com.example.data.local.ListeningEventEntity
import com.example.data.local.PlaylistEntity
import com.example.data.local.PlaylistTrackEntity
import com.example.data.local.SafFolderEntity
import com.example.data.local.SearchHistoryEntity
import com.example.data.local.SkinSlotEntity
import com.example.data.local.TrackOverrideEntity
import com.example.data.local.TrackStatsEntity
import com.example.data.media.DemoMusicCatalog
import com.example.data.media.LyricsParser
import com.example.data.media.MediaStoreScanner
import com.example.data.media.SafAudioScanner
import com.example.domain.model.BUILT_IN_DSP_PRESETS
import com.example.domain.model.DspConfig
import com.example.domain.model.EqAutoRule
import com.example.domain.model.EqAutoRuleType
import com.example.domain.model.EqMode
import com.example.domain.model.ListeningStats
import com.example.domain.model.LyricLine
import com.example.domain.model.SavedEqPreset
import com.example.domain.model.SkinSlotInfo
import com.example.domain.model.Track
import com.example.domain.model.UserPlaylist
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import java.util.Calendar

class MusicRepository(
    private val dao: DarkPlayerDao,
    private val scanner: MediaStoreScanner,
    private val safScanner: SafAudioScanner,
    private val lyricsParser: LyricsParser,
    private val demoTracks: List<Track> = emptyList()
) {
    private val _rawTracks = MutableStateFlow<List<Track>>(emptyList())
    val rawTracks: StateFlow<List<Track>> = _rawTracks.asStateFlow()

    private val _showDemoTracks = MutableStateFlow(true)

    fun setShowDemoTracks(enabled: Boolean) {
        _showDemoTracks.value = enabled
    }

    fun getAllRawTracksIncludingDemo(): List<Track> =
        if (_showDemoTracks.value) demoTracks + _rawTracks.value else _rawTracks.value

    private val _isScanning = MutableStateFlow(false)
    val isScanning: StateFlow<Boolean> = _isScanning.asStateFlow()

    val favoriteIds: Flow<Set<Long>> = dao.observeFavoriteIds().map { it.toSet() }
    val hiddenFolders: Flow<Set<String>> = dao.observeHiddenFolders().map { it.toSet() }
    val searchHistory: Flow<List<String>> = dao.observeSearchHistory()
    val safFolders: Flow<List<SafFolderEntity>> = dao.observeSafFolders()
    val cueTracks: Flow<List<CueTrackEntity>> = dao.observeCueTracks()
    val skinSlots: Flow<List<SkinSlotInfo>> = dao.observeSkinSlots().map { list ->
        list.map { SkinSlotInfo(slot = it.slot, name = it.name, updatedAt = it.updatedAt) }
    }
    private val fetchedArtworkByKey = MutableStateFlow<Map<String, String>>(emptyMap())

    val customEqPresets: Flow<List<SavedEqPreset>> = dao.observeCustomEqPresets().map { entities ->
        entities.map { e ->
            SavedEqPreset(
                id = e.id,
                name = e.name,
                mode = EqMode.entries.firstOrNull { it.name == e.mode } ?: EqMode.GRAPHIC_10,
                bands10Db = DspJsonCodec.decodeFloatList(e.bands10Csv, 10),
                bands31Db = DspJsonCodec.decodeFloatList(e.bands31Csv, 31),
                parametricBands = DspJsonCodec.decodeParametricBands(e.parametricJson),
                preampDb = e.preampDb,
                bassDb = e.bassDb,
                trebleDb = e.trebleDb,
                stereoWidth = e.stereoWidth,
                balance = e.balance,
                monoDownmix = e.monoDownmix
            )
        }
    }

    val allEqPresets: Flow<List<SavedEqPreset>> = customEqPresets.map { custom ->
        BUILT_IN_DSP_PRESETS + custom
    }

    val eqAutoRules: Flow<List<EqAutoRule>> = dao.observeEqAutoRules().map { list ->
        list.mapNotNull { e ->
            val type = EqAutoRuleType.entries.firstOrNull { it.name == e.ruleType } ?: return@mapNotNull null
            EqAutoRule(id = e.id, ruleType = type, matchKey = e.matchKey, presetId = e.presetId)
        }
    }

    val allTracksEnriched: Flow<List<Track>> = combine(
        combine(_rawTracks, _showDemoTracks) { raw, showDemo ->
            if (showDemo) demoTracks + raw else raw
        },
        favoriteIds,
        dao.observeTrackStats(),
        dao.observeTrackOverrides(),
        fetchedArtworkByKey
    ) { raw, favs, statsList, overridesList, fetchedArt ->
        val statsMap = statsList.associateBy { it.trackId }
        val overrideMap = overridesList.associateBy { it.trackId }
        raw.map { track ->
            val st = statsMap[track.id]
            val ov = overrideMap[track.id]
            val artArtist = (ov?.artist?.takeIf { it.isNotBlank() } ?: track.artist).trim().lowercase()
            val artAlbum = (ov?.album?.takeIf { it.isNotBlank() } ?: track.album).trim().lowercase()
            val fetchedPath = fetchedArt["$artArtist|$artAlbum"]
            val effectiveArt = track.albumArtUri ?: fetchedPath?.let { path -> Uri.fromFile(java.io.File(path)) }
            track.copy(
                title = ov?.title?.takeIf { it.isNotBlank() } ?: track.title,
                artist = ov?.artist?.takeIf { it.isNotBlank() } ?: track.artist,
                album = ov?.album?.takeIf { it.isNotBlank() } ?: track.album,
                genre = ov?.genre?.takeIf { it.isNotBlank() } ?: track.genre,
                albumArtUri = effectiveArt,
                isFavorite = track.id in favs,
                playCount = st?.playCount ?: 0,
                lastPlayedAt = st?.lastPlayedAt ?: 0L
            )
        }
    }

    val playlists: Flow<List<UserPlaylist>> = combine(
        dao.observePlaylists(),
        dao.observeAllPlaylistTracks()
    ) { playlistEntities, playlistTracks ->
        val grouped = playlistTracks.groupBy { it.playlistId }
        playlistEntities.map { pl ->
            UserPlaylist(
                id = pl.id,
                name = pl.name,
                createdAt = pl.createdAt,
                trackIds = grouped[pl.id].orEmpty().sortedBy { it.position }.map { it.trackId }
            )
        }
    }

    private val startOfMonthMs: Long
        get() {
            val cal = Calendar.getInstance()
            cal.set(Calendar.DAY_OF_MONTH, 1)
            cal.set(Calendar.HOUR_OF_DAY, 0)
            cal.set(Calendar.MINUTE, 0)
            cal.set(Calendar.SECOND, 0)
            cal.set(Calendar.MILLISECOND, 0)
            return cal.timeInMillis
        }

    val monthlyStats: Flow<ListeningStats> = combine(
        dao.observeListeningEventsSince(startOfMonthMs),
        allTracksEnriched
    ) { events, tracks ->
        val trackMap = tracks.associateBy { it.id }
        val totalMs = events.sumOf { it.durationListenedMs }
        val topArtists = events
            .groupingBy { it.artist.ifBlank { "Unknown Artist" } }
            .eachCount()
            .entries
            .sortedByDescending { it.value }
            .take(5)
            .map { it.key to it.value }
        val topTracks = events
            .groupingBy { it.trackId }
            .eachCount()
            .entries
            .sortedByDescending { it.value }
            .mapNotNull { entry -> trackMap[entry.key]?.let { it to entry.value } }
            .take(5)
        ListeningStats(
            totalMinutesThisMonth = totalMs / 60_000L,
            totalTracksPlayedThisMonth = events.size,
            topArtists = topArtists,
            topTracks = topTracks
        )
    }

    /** Instantly hydrates the UI track list from Room on cold launch before background delta sync runs. */
    suspend fun hydrateFromCacheIfEmpty(): Int {
        if (_rawTracks.value.isNotEmpty()) return _rawTracks.value.size
        val cached = dao.getAllCachedTracks()
        if (cached.isNotEmpty()) {
            _rawTracks.value = cached.map { it.toDomainTrack() }
        }
        return cached.size
    }

    suspend fun getCachedTrackCount(): Int = dao.getCachedTrackCount()

    suspend fun refreshLibrary(forceFullRescan: Boolean = false): List<Track> {
        _isScanning.value = true
        return try {
            if (forceFullRescan) {
                dao.clearCachedTracks()
            }
            val mediaTracks = scanner.scanAudioTracks()
            val safUris = dao.getAllSafFolders().map { it.treeUri }
            val safTracks = if (safUris.isNotEmpty()) {
                safScanner.scanTreeUris(safUris, mediaTracks.map { it.id }.toSet())
            } else emptyList()
            val combined = mediaTracks + safTracks

            // Incremental delta sync against Room cached_tracks index
            val existingById = if (forceFullRescan) emptyMap() else dao.getAllCachedTracks().associateBy { it.id }
            val combinedIds = combined.mapTo(HashSet(combined.size)) { it.id }

            val toUpsert = combined.filter { track ->
                val old = existingById[track.id]
                old == null ||
                    old.dateModifiedSec != track.dateModifiedSec ||
                    old.sizeBytes != track.sizeBytes ||
                    old.durationMs != track.durationMs
            }.map { track ->
                val old = existingById[track.id]
                track.toCachedEntity(
                    isSaf = track.id >= 9_000_000_000L,
                    preserveBitrate = if (track.bitrateKbps == 0) old?.bitrateKbps ?: 0 else track.bitrateKbps,
                    preserveSampleRate = if (track.sampleRateHz == 0) old?.sampleRateHz ?: 0 else track.sampleRateHz,
                    preserveReplayGain = if (track.replayGainDb == 0f) old?.replayGainDb ?: 0f else track.replayGainDb
                )
            }

            if (toUpsert.isNotEmpty()) {
                toUpsert.chunked(250).forEach { dao.upsertCachedTracks(it) }
            }

            val deletedIds = existingById.keys.filterNot { it in combinedIds }
            if (deletedIds.isNotEmpty()) {
                deletedIds.chunked(400).forEach { dao.deleteCachedTracksByIds(it) }
            }

            // Preserve any enriched technical details already cached in Room
            val merged = if (existingById.isEmpty()) combined else combined.map { track ->
                val old = existingById[track.id]
                if (old != null && old.dateModifiedSec == track.dateModifiedSec && old.sizeBytes == track.sizeBytes) {
                    track.copy(
                        bitrateKbps = if (track.bitrateKbps > 0) track.bitrateKbps else old.bitrateKbps,
                        sampleRateHz = if (track.sampleRateHz > 0) track.sampleRateHz else old.sampleRateHz,
                        bitDepth = old.bitDepth,
                        replayGainDb = if (track.replayGainDb != 0f) track.replayGainDb else old.replayGainDb
                    )
                } else track
            }

            _rawTracks.value = merged
            merged
        } finally {
            _isScanning.value = false
        }
    }

    private fun CachedTrackEntity.toDomainTrack(): Track = Track(
        id = id,
        contentUri = Uri.parse(contentUri),
        title = title,
        artist = artist,
        album = album,
        albumId = albumId,
        albumArtUri = albumArtUri?.let(Uri::parse),
        genre = genre,
        folderPath = folderPath,
        folderName = folderName,
        filePath = filePath,
        durationMs = durationMs,
        dateAddedSec = dateAddedSec,
        dateModifiedSec = dateModifiedSec,
        year = year,
        sizeBytes = sizeBytes,
        mimeType = mimeType,
        bitrateKbps = bitrateKbps,
        sampleRateHz = sampleRateHz,
        bitDepth = bitDepth,
        replayGainDb = replayGainDb
    )

    private fun Track.toCachedEntity(
        isSaf: Boolean,
        preserveBitrate: Int,
        preserveSampleRate: Int,
        preserveReplayGain: Float
    ): CachedTrackEntity = CachedTrackEntity(
        id = id,
        contentUri = contentUri.toString(),
        title = title,
        artist = artist,
        album = album,
        albumId = albumId,
        albumArtUri = albumArtUri?.toString(),
        genre = genre,
        folderPath = folderPath,
        folderName = folderName,
        filePath = filePath,
        durationMs = durationMs,
        dateAddedSec = dateAddedSec,
        dateModifiedSec = dateModifiedSec,
        year = year,
        sizeBytes = sizeBytes,
        mimeType = mimeType,
        bitrateKbps = preserveBitrate,
        sampleRateHz = preserveSampleRate,
        bitDepth = bitDepth,
        replayGainDb = preserveReplayGain,
        isSaf = isSaf
    )

    suspend fun addSafFolder(treeUri: String, displayName: String) {
        dao.insertSafFolder(SafFolderEntity(treeUri = treeUri, displayName = displayName))
        refreshLibrary()
    }

    suspend fun removeSafFolder(treeUri: String) {
        dao.deleteSafFolder(treeUri)
        refreshLibrary()
    }

    suspend fun enrichTechnicalDetails(track: Track): Track =
        if (track.isDemo) track else scanner.enrichTechnicalDetails(track)

    suspend fun loadLyrics(track: Track): List<LyricLine> =
        if (track.isDemo) DemoMusicCatalog.demoLyricsFor(track.id) else lyricsParser.loadLyricsForTrack(track)

    suspend fun toggleFavorite(trackId: Long, currentlyFavorite: Boolean) {
        if (currentlyFavorite) dao.deleteFavorite(trackId)
        else dao.insertFavorite(FavoriteEntity(trackId = trackId))
    }

    suspend fun createPlaylist(name: String, initialTrackIds: List<Long> = emptyList()): Long {
        val cleanName = name.trim().ifBlank { "New Playlist" }
        val id = dao.insertPlaylist(PlaylistEntity(name = cleanName))
        initialTrackIds.forEachIndexed { idx, trackId ->
            dao.insertPlaylistTrack(PlaylistTrackEntity(playlistId = id, trackId = trackId, position = idx))
        }
        return id
    }

    suspend fun renamePlaylist(playlistId: Long, newName: String) {
        if (newName.isNotBlank()) dao.renamePlaylist(playlistId, newName.trim())
    }

    suspend fun deletePlaylist(playlistId: Long) {
        dao.clearPlaylistTracks(playlistId)
        dao.deletePlaylist(playlistId)
    }

    suspend fun addTrackToPlaylist(playlistId: Long, trackId: Long) {
        val nextPos = dao.getMaxPositionForPlaylist(playlistId) + 1
        dao.insertPlaylistTrack(PlaylistTrackEntity(playlistId = playlistId, trackId = trackId, position = nextPos))
    }

    suspend fun removeTrackFromPlaylist(playlistId: Long, trackId: Long) {
        dao.removeTrackFromPlaylist(playlistId, trackId)
    }

    suspend fun recordTrackPlayed(track: Track, durationListenedMs: Long = track.durationMs) {
        val existing = dao.getTrackStats(track.id)
        val now = System.currentTimeMillis()
        dao.upsertTrackStats(
            TrackStatsEntity(
                trackId = track.id,
                playCount = (existing?.playCount ?: 0) + 1,
                lastPlayedAt = now
            )
        )
        dao.insertListeningEvent(
            ListeningEventEntity(
                trackId = track.id,
                artist = track.artist,
                playedAt = now,
                durationListenedMs = durationListenedMs.coerceAtLeast(15_000L)
            )
        )
    }

    suspend fun toggleFolderHidden(folderPath: String, hide: Boolean) {
        if (hide) dao.insertHiddenFolder(HiddenFolderEntity(folderPath))
        else dao.deleteHiddenFolder(folderPath)
    }

    suspend fun saveSearchQuery(query: String) {
        val clean = query.trim()
        if (clean.isNotBlank()) dao.insertSearchHistory(SearchHistoryEntity(clean))
    }

    suspend fun deleteSearchQuery(query: String) = dao.deleteSearchHistory(query)

    suspend fun clearSearchHistory() = dao.clearSearchHistory()

    suspend fun saveTrackOverride(
        trackId: Long,
        title: String,
        artist: String,
        album: String,
        genre: String
    ) {
        dao.upsertTrackOverride(
            TrackOverrideEntity(
                trackId = trackId,
                title = title.trim(),
                artist = artist.trim(),
                album = album.trim(),
                genre = genre.trim()
            )
        )
    }

    suspend fun saveCustomEqPreset(name: String, dsp: DspConfig): Long {
        return dao.insertCustomEqPreset(
            CustomEqPresetEntity(
                name = name.trim().ifBlank { "Custom Preset" },
                mode = dsp.eqMode.name,
                bands10Csv = DspJsonCodec.encodeFloatList(dsp.bands10Db),
                bands31Csv = DspJsonCodec.encodeFloatList(dsp.bands31Db),
                parametricJson = DspJsonCodec.encodeParametricBands(dsp.parametricBands),
                preampDb = dsp.preampDb,
                bassDb = dsp.bassDb,
                trebleDb = dsp.trebleDb,
                stereoWidth = dsp.stereoWidth,
                balance = dsp.balance,
                monoDownmix = dsp.monoDownmix
            )
        )
    }

    suspend fun deleteCustomEqPreset(id: Long) = dao.deleteCustomEqPreset(id)

    suspend fun saveEqAutoRule(ruleType: EqAutoRuleType, matchKey: String, presetId: Long) {
        if (matchKey.isBlank()) return
        dao.insertEqAutoRule(EqAutoRuleEntity(ruleType = ruleType.name, matchKey = matchKey.trim(), presetId = presetId))
    }

    suspend fun deleteEqAutoRule(id: Long) = dao.deleteEqAutoRule(id)

    /** Resolves highest-priority matching auto-EQ preset: TRACK > ALBUM > GENRE > DEVICE. */
    suspend fun resolveAutoPreset(track: Track?, outputDeviceName: String): SavedEqPreset? {
        val rules = eqAutoRules.first()
        if (rules.isEmpty()) return null
        val presets = allEqPresets.first().associateBy { it.id }

        val match = (track?.let { t ->
            rules.firstOrNull { it.ruleType == EqAutoRuleType.TRACK && it.matchKey == t.id.toString() }
                ?: rules.firstOrNull { it.ruleType == EqAutoRuleType.ALBUM && it.matchKey.equals(t.album, ignoreCase = true) }
                ?: rules.firstOrNull { it.ruleType == EqAutoRuleType.GENRE && it.matchKey.equals(t.genre, ignoreCase = true) }
        }) ?: rules.firstOrNull { it.ruleType == EqAutoRuleType.DEVICE && it.matchKey.equals(outputDeviceName, ignoreCase = true) }

        return match?.let { presets[it.presetId] }
    }

    // Custom Skin Slots (1..3)
    suspend fun saveSkinSlot(slot: Int, name: String, jsonPayload: String) {
        val safeSlot = slot.coerceIn(1, 3)
        val safeName = name.trim().ifBlank { "Skin Slot $safeSlot" }
        dao.upsertSkinSlot(SkinSlotEntity(slot = safeSlot, name = safeName, jsonPayload = jsonPayload))
    }

    suspend fun getSkinSlot(slot: Int): SkinSlotEntity? = dao.getSkinSlot(slot.coerceIn(1, 3))

    suspend fun deleteSkinSlot(slot: Int) = dao.deleteSkinSlot(slot.coerceIn(1, 3))

    // CUE Sheets
    suspend fun importCueTracks(cueFilePath: String, tracks: List<CueTrackEntity>) {
        dao.deleteCueTracksByFile(cueFilePath)
        dao.insertCueTracks(tracks)
    }

    suspend fun clearCueTracks() = dao.clearCueTracks()

    // Auto-Downloaded Artwork Cache
    suspend fun refreshFetchedArtworkIndex() {
        val all = dao.getAllFetchedArtwork()
        fetchedArtworkByKey.value = all
            .filter { java.io.File(it.localPath).exists() }
            .associate { it.cacheKey to it.localPath }
    }

    suspend fun getDaoForArtwork(): DarkPlayerDao = dao

    suspend fun clearFetchedArtworkIndex() {
        fetchedArtworkByKey.value = emptyMap()
    }
}
