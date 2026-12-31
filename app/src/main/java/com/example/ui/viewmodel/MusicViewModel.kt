package com.example.ui.viewmodel

import android.app.Application
import android.content.ClipData
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.compose.runtime.Immutable
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionCommand
import androidx.media3.session.SessionToken
import coil.imageLoader
import com.example.DarkPlayerApplication
import com.example.audio.MusicAlarmScheduler
import com.example.audio.OutputRoute
import com.example.audio.UsbDacStatus
import com.example.data.local.CueTrackEntity
import com.example.data.local.FocusSessionEntity
import com.example.data.local.SafFolderEntity
import com.example.data.local.TrackBookmarkEntity
import com.example.data.local.TrackRatingEntity
import com.example.data.local.TrashBinEntity
import com.example.data.media.ArtworkDownloader
import com.example.data.media.CueSheetParser
import com.example.data.media.PlaylistFileFormat
import com.example.data.media.PlaylistPortability
import com.example.domain.model.AccentOption
import com.example.domain.model.AlbumGroup
import com.example.domain.model.AppPreferences
import com.example.domain.model.ArtistGroup
import com.example.domain.model.SkinSlotInfo
import com.example.domain.model.parseAutoEqText
import com.example.ui.components.clearCustomGalleryBackground
import com.example.ui.components.copyGalleryImageToInternal
import org.json.JSONObject
import com.example.domain.model.DeviceRamTier
import com.example.domain.model.DiagnosticsSnapshot
import com.example.domain.model.DspConfig
import com.example.domain.model.DspTelemetry
import com.example.domain.model.EqAutoRule
import com.example.domain.model.EqAutoRuleType
import com.example.domain.model.FolderGroup
import com.example.domain.model.GenreGroup
import com.example.domain.model.GestureMap
import com.example.domain.model.HardwareRamInfo
import com.example.domain.model.HeadsetClickAction
import com.example.domain.model.LibraryTab
import com.example.domain.model.ListeningStats
import com.example.domain.model.LyricLine
import com.example.domain.model.NowPlayingBgStyle
import com.example.domain.model.OnboardingState
import com.example.domain.model.RepeatModeOption
import com.example.domain.model.SavedEqPreset
import com.example.domain.model.SettingsHistoryEntry
import com.example.domain.model.SignalPathInfo
import com.example.domain.model.SkinConfig
import com.example.domain.model.SmartPlaylistRule
import com.example.domain.model.StudioConfig
import com.example.domain.model.ThemeModeOption
import com.example.domain.model.Track
import com.example.domain.model.TrackSortOption
import com.example.domain.model.UserPlaylist
import com.example.domain.model.WrappedConfig
import com.example.domain.model.WrappedPeriod
import com.example.domain.model.WrappedSummary
import com.example.domain.model.detectHardwareRamInfo
import com.example.service.DarkPlayerMediaService
import com.example.ui.util.AlbumPaletteCache
import com.example.ui.util.AlbumPaletteColors
import com.example.ui.util.extractAlbumPalette
import java.util.Calendar
import com.google.common.util.concurrent.ListenableFuture
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@Immutable
data class PlaybackUiState(
    val currentTrack: Track? = null,
    val queue: List<Track> = emptyList(),
    val currentIndex: Int = -1,
    val isPlaying: Boolean = false,
    val durationMs: Long = 0L,
    val shuffleEnabled: Boolean = false,
    val repeatMode: RepeatModeOption = RepeatModeOption.OFF,
    val lyrics: List<LyricLine> = emptyList(),
    val isLoadingLyrics: Boolean = false,
    val paletteColors: AlbumPaletteColors? = null,
    val waveformPeaks: FloatArray = FloatArray(0),
    val signalPath: SignalPathInfo = SignalPathInfo(),
    val sleepTimerLabel: String? = null,
    val sleepTimerActive: Boolean = false
)

@Immutable
data class ArtworkDownloadState(
    val isRunning: Boolean = false,
    val doneCount: Int = 0,
    val totalCount: Int = 0,
    val downloadedCount: Int = 0,
    val statusMessage: String = ""
)

@androidx.annotation.OptIn(androidx.media3.common.util.UnstableApi::class)
class MusicViewModel(application: Application) : AndroidViewModel(application) {

    private val app = application as DarkPlayerApplication
    private val repo = app.musicRepository
    private val wrappedRepo = app.wrappedRepository
    private val prefsRepo = app.preferencesRepository
    private val backupManager = app.backupRestoreManager

    val hardwareRamInfo: HardwareRamInfo = detectHardwareRamInfo(app)

    private var controllerFuture: ListenableFuture<MediaController>? = null
    private var mediaController: MediaController? = null
    private var progressJob: Job? = null
    private var lyricsJob: Job? = null
    private var paletteJob: Job? = null
    private var waveformJob: Job? = null
    private var dspSaveJob: Job? = null
    private var skinSaveJob: Job? = null
    private var studioSaveJob: Job? = null
    private var artworkJob: Job? = null
    private var isUiStarted: Boolean = true

    private val _playbackState = MutableStateFlow(PlaybackUiState())
    val playbackState: StateFlow<PlaybackUiState> = _playbackState.asStateFlow()

    // Split high-frequency clock so progress ticks never recompose the full Now Playing screen
    private val _playbackPositionMs = MutableStateFlow(0L)
    val playbackPositionMs: StateFlow<Long> = _playbackPositionMs.asStateFlow()

    // Optimistic in-memory overlays for zero-latency slider dragging with debounced DataStore flush
    private val _pendingDsp = MutableStateFlow<DspConfig?>(null)
    private val _pendingSkin = MutableStateFlow<SkinConfig?>(null)
    private val _pendingStudio = MutableStateFlow<StudioConfig?>(null)

    val visualizerLevels: StateFlow<FloatArray> = app.dspAudioProcessor.visualizerLevels
    val beatPulseSeq: StateFlow<Long> = app.dspAudioProcessor.beatPulseSeq
    val currentOutputRoute: StateFlow<OutputRoute> = app.audioRouteMonitor.currentRoute
    val usbDacStatus: StateFlow<UsbDacStatus> = app.usbDacMonitor.status
    val volumeBoostStatus: StateFlow<com.example.domain.model.VolumeBoostStatus> = app.volumeBoosterEngine.status

    val smartRules: StateFlow<List<SmartPlaylistRule>> = prefsRepo.smartRules.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList()
    )
    val settingsHistory: StateFlow<List<SettingsHistoryEntry>> = prefsRepo.settingsHistory.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList()
    )

    // Batch 3: A-B Loop, Queue Undo, Bookmarks, Ratings, Trash & Pomodoro
    private val _loopStartMs = MutableStateFlow<Long?>(null)
    val loopStartMs: StateFlow<Long?> = _loopStartMs.asStateFlow()
    private val _loopEndMs = MutableStateFlow<Long?>(null)
    val loopEndMs: StateFlow<Long?> = _loopEndMs.asStateFlow()

    private var queueUndoStack: ArrayDeque<Pair<List<Track>, Int>> = ArrayDeque()

    val allRatings: StateFlow<Map<Long, Int>> = app.database.dao().observeAllRatings()
        .map { list -> list.associate { it.trackId to it.halfStars } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyMap())

    val trashBin: StateFlow<List<TrashBinEntity>> = app.database.dao().observeTrashBin()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _activeBookmarks = MutableStateFlow<List<TrackBookmarkEntity>>(emptyList())
    val activeBookmarks: StateFlow<List<TrackBookmarkEntity>> = _activeBookmarks.asStateFlow()
    private var bookmarksJob: Job? = null

    private val _pomodoroActive = MutableStateFlow(false)
    val pomodoroActive: StateFlow<Boolean> = _pomodoroActive.asStateFlow()
    private val _pomodoroRemainingSec = MutableStateFlow(0)
    val pomodoroRemainingSec: StateFlow<Int> = _pomodoroRemainingSec.asStateFlow()
    private var pomodoroJob: Job? = null

    private val _toastMessage = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val toastMessage = _toastMessage.asSharedFlow()

    val isScanning: StateFlow<Boolean> = repo.isScanning

    // Null strictly until DataStore emits its first real snapshot (or recovers from read error)
    private val storedPreferences: StateFlow<AppPreferences?> = prefsRepo.preferences
        .map<AppPreferences, AppPreferences?> { it }
        .catch {
            emit(
                AppPreferences(
                    ramTier = hardwareRamInfo.recommendedTier,
                    hasCompletedRamSetup = false
                )
            )
        }
        .stateIn(
            viewModelScope,
            SharingStarted.Eagerly,
            null
        )

    val preferences: StateFlow<AppPreferences> = combine(
        storedPreferences.filterNotNull(),
        _pendingDsp,
        _pendingSkin,
        _pendingStudio
    ) { stored, pendingDsp, pendingSkin, pendingStudio ->
        stored.copy(
            dsp = pendingDsp ?: stored.dsp,
            skin = pendingSkin ?: stored.skin,
            studio = pendingStudio ?: stored.studio
        )
    }.stateIn(
        viewModelScope,
        SharingStarted.Eagerly,
        AppPreferences(ramTier = hardwareRamInfo.recommendedTier)
    )

    val onboardingState: StateFlow<OnboardingState> = storedPreferences
        .map { stored ->
            when {
                stored == null -> OnboardingState.Loading
                stored.hasCompletedRamSetup -> OnboardingState.Completed
                else -> OnboardingState.ShowOnboarding
            }
        }
        .distinctUntilChanged()
        .stateIn(
            viewModelScope,
            SharingStarted.Eagerly,
            OnboardingState.Loading
        )

    val allEqPresets: StateFlow<List<SavedEqPreset>> = repo.allEqPresets.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList()
    )

    val eqAutoRules: StateFlow<List<EqAutoRule>> = repo.eqAutoRules.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList()
    )

    val safFolders: StateFlow<List<SafFolderEntity>> = repo.safFolders.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList()
    )

    val skinSlots: StateFlow<List<SkinSlotInfo>> = repo.skinSlots.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList()
    )

    val cueTracks: StateFlow<List<CueTrackEntity>> = repo.cueTracks.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList()
    )

    private val _artworkDownloadState = MutableStateFlow(ArtworkDownloadState())
    val artworkDownloadState: StateFlow<ArtworkDownloadState> = _artworkDownloadState.asStateFlow()

    val searchHistory: StateFlow<List<String>> = repo.searchHistory.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList()
    )

    private val _wrappedPeriod = MutableStateFlow(WrappedPeriod())
    val wrappedPeriod: StateFlow<WrappedPeriod> = _wrappedPeriod.asStateFlow()

    private val _wrappedSummary = MutableStateFlow(WrappedSummary())
    val wrappedSummary: StateFlow<WrappedSummary> = _wrappedSummary.asStateFlow()

    private val _wrappedLoading = MutableStateFlow(false)
    val wrappedLoading: StateFlow<Boolean> = _wrappedLoading.asStateFlow()

    private val _availableWrappedYears = MutableStateFlow(
        listOf(Calendar.getInstance().get(Calendar.YEAR))
    )
    val availableWrappedYears: StateFlow<List<Int>> = _availableWrappedYears.asStateFlow()

    private val _currentStreakDays = MutableStateFlow(0)

    val hiddenFolderPaths: StateFlow<Set<String>> = repo.hiddenFolders.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000), emptySet()
    )

    val monthlyStats: StateFlow<ListeningStats> = combine(
        repo.monthlyStats,
        _currentStreakDays
    ) { stats, streak ->
        stats.copy(streakDays = streak)
    }.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000), ListeningStats()
    )

    val visibleTracks: StateFlow<List<Track>> = combine(
        repo.allTracksEnriched,
        repo.hiddenFolders,
        preferences
    ) { tracks, hidden, prefs ->
        val minDurationMs = if (prefs.ignoreShortClipsEnabled) prefs.shortClipThresholdSeconds * 1000L else 0L
        val filtered = tracks.filter { track ->
            track.folderPath !in hidden && track.durationMs >= minDurationMs
        }
        val sorted = when (prefs.trackSortOption) {
            TrackSortOption.NAME -> filtered.sortedBy { it.title.lowercase() }
            TrackSortOption.ARTIST -> filtered.sortedWith(compareBy({ it.artist.lowercase() }, { it.title.lowercase() }))
            TrackSortOption.DATE_ADDED -> filtered.sortedBy { it.dateAddedSec }
            TrackSortOption.RELEASE_DATE -> filtered.sortedWith(compareBy({ it.year }, { it.title.lowercase() }))
        }
        if (prefs.trackSortAscending) sorted else sorted.reversed()
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val favoriteTracks: StateFlow<List<Track>> = visibleTracks.combine(repo.favoriteIds) { tracks, favs ->
        tracks.filter { it.id in favs }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val albums: StateFlow<List<AlbumGroup>> = visibleTracks.combine(repo.favoriteIds) { tracks, _ ->
        tracks.groupBy { it.albumId to it.album }
            .map { (key, albumTracks) ->
                val sample = albumTracks.first()
                AlbumGroup(
                    id = key.first,
                    title = key.second,
                    artist = sample.artist,
                    albumArtUri = albumTracks.firstNotNullOfOrNull { it.albumArtUri },
                    year = albumTracks.maxOfOrNull { it.year } ?: 0,
                    tracks = albumTracks.sortedBy { it.title.lowercase() }
                )
            }
            .sortedBy { it.title.lowercase() }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val artists: StateFlow<List<ArtistGroup>> = visibleTracks.combine(repo.favoriteIds) { tracks, _ ->
        tracks.groupBy { it.artist }
            .map { (artistName, artistTracks) ->
                ArtistGroup(
                    name = artistName,
                    albumCount = artistTracks.map { it.album }.distinct().size,
                    trackCount = artistTracks.size,
                    albumArtUri = artistTracks.firstNotNullOfOrNull { it.albumArtUri },
                    tracks = artistTracks.sortedBy { it.title.lowercase() }
                )
            }
            .sortedBy { it.name.lowercase() }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val genres: StateFlow<List<GenreGroup>> = visibleTracks.combine(repo.favoriteIds) { tracks, _ ->
        tracks.groupBy { it.genre }
            .map { (genreName, genreTracks) ->
                GenreGroup(name = genreName, tracks = genreTracks.sortedBy { it.title.lowercase() })
            }
            .sortedBy { it.name.lowercase() }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val folders: StateFlow<List<FolderGroup>> = combine(
        repo.allTracksEnriched,
        repo.hiddenFolders
    ) { tracks, hidden ->
        tracks.groupBy { it.folderPath }
            .map { (path, folderTracks) ->
                FolderGroup(
                    path = path,
                    name = folderTracks.first().folderName,
                    isHidden = path in hidden,
                    tracks = folderTracks.sortedBy { it.title.lowercase() }
                )
            }
            .sortedBy { it.name.lowercase() }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val userPlaylists: StateFlow<List<UserPlaylist>> = repo.playlists.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList()
    )

    val smartPlaylists: StateFlow<List<UserPlaylist>> = visibleTracks.combine(userPlaylists) { tracks, _ ->
        listOf(
            UserPlaylist(-1L, "Recently added", 0L, tracks.sortedByDescending { it.dateAddedSec }.take(30).map { it.id }, true, "recent_added"),
            UserPlaylist(-2L, "Most played", 0L, tracks.filter { it.playCount > 0 }.sortedByDescending { it.playCount }.take(30).map { it.id }, true, "most_played"),
            UserPlaylist(-3L, "Recently played", 0L, tracks.filter { it.lastPlayedAt > 0L }.sortedByDescending { it.lastPlayedAt }.take(30).map { it.id }, true, "recent_played")
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private var trackLookupById: Map<Long, Track> = emptyMap()

    init {
        // Hydrate cached tracks & fetched artwork immediately on cold launch
        viewModelScope.launch(Dispatchers.IO) {
            repo.refreshFetchedArtworkIndex()
            repo.hydrateFromCacheIfEmpty()
            refreshWrappedMetadata()
        }
        viewModelScope.launch(Dispatchers.IO) {
            app.database.dao().observeAllPlaySessions()
                .map { it.size }
                .distinctUntilChanged()
                .collect {
                    refreshWrappedMetadata()
                }
        }
        viewModelScope.launch {
            repo.allTracksEnriched.collect { tracks ->
                trackLookupById = tracks.associateBy { it.id }
                syncCurrentTrackMetaFromLibrary()
            }
        }
        viewModelScope.launch {
            combine(app.audioRouteMonitor.currentRoute, app.dspAudioProcessor.outputSampleRate) { route, outSr ->
                route to outSr
            }.collect { (route, outSr) ->
                val cur = _playbackState.value.signalPath
                _playbackState.value = _playbackState.value.copy(
                    signalPath = cur.copy(
                        outputSampleRateHz = outSr,
                        outputDeviceName = route.name,
                        outputDeviceType = route.type
                    )
                )
            }
        }
        connectMediaController()
    }

    /** Stops progress/UI polling immediately when app enters background or screen turns off. */
    fun setUiActive(active: Boolean) {
        isUiStarted = active
        if (active) {
            mediaController?.let {
                _playbackPositionMs.value = it.currentPosition.coerceAtLeast(0L)
                syncStateFromController(it)
            }
            startProgressTicker()
        } else {
            progressJob?.cancel()
            progressJob = null
        }
    }

    private fun connectMediaController() {
        val token = SessionToken(app, ComponentName(app, DarkPlayerMediaService::class.java))
        controllerFuture = MediaController.Builder(app, token).buildAsync().also { future ->
            future.addListener({
                runCatching {
                    val controller = future.get()
                    mediaController = controller
                    controller.addListener(controllerListener)
                    syncStateFromController(controller)
                    if (isUiStarted) startProgressTicker()
                }
            }, ContextCompat.getMainExecutor(app))
        }
    }

    private val controllerListener = object : Player.Listener {
        override fun onIsPlayingChanged(isPlaying: Boolean) {
            mediaController?.let(::syncStateFromController)
            if (isPlaying && isUiStarted) startProgressTicker()
        }
        override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) { mediaController?.let(::syncStateFromController) }
        override fun onTimelineChanged(timeline: androidx.media3.common.Timeline, reason: Int) { mediaController?.let(::syncStateFromController) }
        override fun onShuffleModeEnabledChanged(shuffleModeEnabled: Boolean) { mediaController?.let(::syncStateFromController) }
        override fun onRepeatModeChanged(repeatMode: Int) { mediaController?.let(::syncStateFromController) }
        override fun onPlaybackStateChanged(playbackState: Int) { mediaController?.let(::syncStateFromController) }
    }

    private fun syncStateFromController(controller: MediaController) {
        val count = controller.mediaItemCount
        val queue = ArrayList<Track>(count)
        for (i in 0 until count) {
            val id = controller.getMediaItemAt(i).mediaId.toLongOrNull() ?: continue
            trackLookupById[id]?.let { queue.add(it) }
        }
        val currentIdx = controller.currentMediaItemIndex.takeIf { it in queue.indices } ?: -1
        val currentTrack = queue.getOrNull(currentIdx)
        val previousTrackId = _playbackState.value.currentTrack?.id

        val repeat = when (controller.repeatMode) {
            Player.REPEAT_MODE_ALL -> RepeatModeOption.ALL
            Player.REPEAT_MODE_ONE -> RepeatModeOption.ONE
            else -> RepeatModeOption.OFF
        }

        _playbackPositionMs.value = controller.currentPosition.coerceAtLeast(0L)
        _playbackState.value = _playbackState.value.copy(
            currentTrack = currentTrack,
            queue = queue,
            currentIndex = currentIdx,
            isPlaying = controller.isPlaying,
            durationMs = controller.duration.takeIf { it > 0 } ?: (currentTrack?.durationMs ?: 0L),
            shuffleEnabled = controller.shuffleModeEnabled,
            repeatMode = repeat
        )

        if (currentTrack != null && currentTrack.id != previousTrackId) {
            loadTrackSideEffects(currentTrack)
        }
    }

    private fun syncCurrentTrackMetaFromLibrary() {
        val current = _playbackState.value.currentTrack ?: return
        val updated = trackLookupById[current.id] ?: return
        if (updated != current) {
            val updatedQueue = _playbackState.value.queue.map { trackLookupById[it.id] ?: it }
            _playbackState.value = _playbackState.value.copy(currentTrack = updated, queue = updatedQueue)
        }
    }

    private fun loadTrackSideEffects(track: Track) {
        bookmarksJob?.cancel()
        bookmarksJob = viewModelScope.launch {
            app.database.dao().observeBookmarksForTrack(track.id).collect { list ->
                _activeBookmarks.value = list
            }
        }
        lyricsJob?.cancel()
        lyricsJob = viewModelScope.launch {
            _playbackState.value = _playbackState.value.copy(isLoadingLyrics = true, lyrics = emptyList())
            val lines = repo.loadLyrics(track)
            _playbackState.value = _playbackState.value.copy(lyrics = lines, isLoadingLyrics = false)
        }

        paletteJob?.cancel()
        paletteJob = viewModelScope.launch {
            val colors = extractAlbumPalette(app, track.albumArtUri)
            _playbackState.value = _playbackState.value.copy(paletteColors = colors)
        }

        waveformJob?.cancel()
        waveformJob = viewModelScope.launch {
            _playbackState.value = _playbackState.value.copy(waveformPeaks = FloatArray(0))
            val peaks = app.waveformDecoder.getOrDecodeWaveform(track.id, track.contentUri)
            _playbackState.value = _playbackState.value.copy(waveformPeaks = peaks)
        }

        viewModelScope.launch {
            val enriched = repo.enrichTechnicalDetails(track)
            val route = app.audioRouteMonitor.currentRoute.value
            val outSr = app.dspAudioProcessor.outputSampleRate.value
            val bitDepth = if (enriched.formatBadge in setOf("FLAC", "WAV", "ALAC")) 24 else enriched.bitDepth
            _playbackState.value = _playbackState.value.copy(
                currentTrack = enriched.copy(
                    isFavorite = track.isFavorite,
                    playCount = track.playCount,
                    lastPlayedAt = track.lastPlayedAt,
                    bitDepth = bitDepth
                ),
                signalPath = SignalPathInfo(
                    codec = enriched.formatBadge,
                    bitDepth = bitDepth,
                    sourceSampleRateHz = if (enriched.sampleRateHz > 0) enriched.sampleRateHz else 44100,
                    outputSampleRateHz = outSr,
                    outputDeviceName = route.name,
                    outputDeviceType = route.type,
                    bitrateKbps = enriched.bitrateKbps
                )
            )
        }
    }

    private fun startProgressTicker() {
        progressJob?.cancel()
        if (!isUiStarted) return
        progressJob = viewModelScope.launch {
            while (isUiStarted) {
                val controller = mediaController
                if (controller != null && controller.isPlaying) {
                    val pos = controller.currentPosition.coerceAtLeast(0L)
                    _playbackPositionMs.value = pos
                    val a = _loopStartMs.value
                    val b = _loopEndMs.value
                    if (a != null && b != null && b > a + 500L && pos >= b) {
                        controller.seekTo(a)
                    }
                    val dur = controller.duration
                    if (dur > 0L && dur != _playbackState.value.durationMs) {
                        _playbackState.value = _playbackState.value.copy(durationMs = dur)
                    }
                }
                delay(preferences.value.ramTier.positionPollMs)
            }
        }
    }

    fun scanLibrary(forceFullRescan: Boolean = false) {
        viewModelScope.launch {
            if (!forceFullRescan) {
                repo.hydrateFromCacheIfEmpty()
            }
            val found = repo.refreshLibrary(forceFullRescan = forceFullRescan)
            if (found.isEmpty()) {
                _toastMessage.tryEmit("No audio files found on device.")
            } else if (forceFullRescan) {
                _toastMessage.tryEmit("Full rescan complete: ${found.size} tracks")
            }
        }
    }

    fun addSafFolder(uri: Uri) {
        val display = uri.lastPathSegment?.substringAfterLast(':')?.substringAfterLast('/') ?: "Custom Folder"
        viewModelScope.launch {
            repo.addSafFolder(uri.toString(), display)
            _toastMessage.tryEmit("Added folder \"$display\"")
        }
    }

    fun removeSafFolder(treeUri: String) {
        viewModelScope.launch {
            repo.removeSafFolder(treeUri)
            _toastMessage.tryEmit("Removed custom folder")
        }
    }

    fun playTracks(tracks: List<Track>, startIndex: Int = 0, shuffle: Boolean = false) {
        if (tracks.isEmpty()) return
        val controller = mediaController ?: return
        val items = tracks.map { track ->
            val extras = Bundle().apply {
                putFloat(DarkPlayerMediaService.EXTRA_REPLAY_GAIN_DB, track.replayGainDb)
                putFloat(DarkPlayerMediaService.EXTRA_REPLAY_GAIN_PEAK, 1.0f)
            }
            val meta = MediaMetadata.Builder()
                .setTitle(track.title)
                .setArtist(track.artist)
                .setAlbumTitle(track.album)
                .setArtworkUri(track.albumArtUri)
                .setExtras(extras)
                .build()
            MediaItem.Builder()
                .setMediaId(track.id.toString())
                .setUri(track.contentUri)
                .setMediaMetadata(meta)
                .build()
        }
        controller.shuffleModeEnabled = shuffle
        val safeIndex = if (shuffle) tracks.indices.random() else startIndex.coerceIn(0, tracks.lastIndex)
        controller.setMediaItems(items, safeIndex, 0L)
        controller.prepare()
        controller.play()
        syncStateFromController(controller)
    }

    fun togglePlayPause() {
        val controller = mediaController ?: return
        if (controller.isPlaying) controller.pause()
        else if (controller.mediaItemCount > 0) controller.play()
        else visibleTracks.value.takeIf { it.isNotEmpty() }?.let { playTracks(it, 0) }
    }

    fun seekTo(positionMs: Long) {
        val controller = mediaController ?: return
        val target = positionMs.coerceIn(0L, _playbackState.value.durationMs.coerceAtLeast(1L))
        controller.seekTo(target)
        _playbackPositionMs.value = target
    }

    fun seekBy(deltaMs: Long) = seekTo(_playbackPositionMs.value + deltaMs)

    fun skipNext() {
        val controller = mediaController ?: return
        if (controller.hasNextMediaItem()) controller.seekToNextMediaItem()
        else if (controller.mediaItemCount > 0) controller.seekTo(0, 0L)
    }

    fun skipPrevious() {
        val controller = mediaController ?: return
        if (controller.currentPosition > 3000L) controller.seekTo(0L)
        else if (controller.hasPreviousMediaItem()) controller.seekToPreviousMediaItem()
        else controller.seekTo(0L)
    }

    fun skipNextAlbum() {
        val cur = _playbackState.value.currentTrack ?: return
        val albumList = albums.value
        if (albumList.isEmpty()) return
        val idx = albumList.indexOfFirst { it.id == cur.albumId }
        val next = albumList.getOrNull((idx + 1) % albumList.size) ?: return
        playTracks(next.tracks, 0)
    }

    fun toggleShuffle() {
        mediaController?.let { it.shuffleModeEnabled = !it.shuffleModeEnabled }
    }

    fun cycleRepeatMode() {
        mediaController?.let { controller ->
            controller.repeatMode = when (controller.repeatMode) {
                Player.REPEAT_MODE_OFF -> Player.REPEAT_MODE_ALL
                Player.REPEAT_MODE_ALL -> Player.REPEAT_MODE_ONE
                else -> Player.REPEAT_MODE_OFF
            }
        }
    }

    fun moveQueueItem(fromIndex: Int, toIndex: Int) {
        val controller = mediaController ?: return
        val max = controller.mediaItemCount
        if (fromIndex in 0 until max && toIndex in 0 until max && fromIndex != toIndex) {
            runCatching { controller.moveMediaItem(fromIndex, toIndex) }
            syncStateFromController(controller)
        }
    }

    fun removeQueueItem(index: Int) {
        val controller = mediaController ?: return
        if (index in 0 until controller.mediaItemCount) {
            runCatching { controller.removeMediaItem(index) }
            syncStateFromController(controller)
        }
    }

    fun skipToQueueIndex(index: Int) {
        val controller = mediaController ?: return
        if (index in 0 until controller.mediaItemCount) {
            runCatching {
                controller.seekTo(index, 0L)
                controller.play()
            }
        }
    }

    fun toggleFavorite(track: Track) {
        viewModelScope.launch {
            repo.toggleFavorite(track.id, track.isFavorite)
            _toastMessage.tryEmit(if (track.isFavorite) "Removed from Favorites" else "Added to Favorites")
        }
    }

    fun createPlaylist(name: String, initialTrackIds: List<Long> = emptyList()) {
        viewModelScope.launch {
            repo.createPlaylist(name, initialTrackIds)
            _toastMessage.tryEmit("Playlist \"$name\" created")
        }
    }

    fun deletePlaylist(playlistId: Long) {
        viewModelScope.launch { repo.deletePlaylist(playlistId); _toastMessage.tryEmit("Playlist deleted") }
    }

    fun addTrackToPlaylist(playlistId: Long, trackId: Long) {
        viewModelScope.launch { repo.addTrackToPlaylist(playlistId, trackId); _toastMessage.tryEmit("Added to playlist") }
    }

    fun toggleFolderHidden(folder: FolderGroup) {
        viewModelScope.launch {
            repo.toggleFolderHidden(folder.path, !folder.isHidden)
            _toastMessage.tryEmit(if (!folder.isHidden) "Hidden \"${folder.name}\"" else "Unhidden \"${folder.name}\"")
        }
    }

    fun saveSearchQuery(query: String) = viewModelScope.launch { repo.saveSearchQuery(query) }
    fun deleteSearchQuery(query: String) = viewModelScope.launch { repo.deleteSearchQuery(query) }
    fun clearSearchHistory() = viewModelScope.launch { repo.clearSearchHistory() }

    fun saveTrackOverride(track: Track, title: String, artist: String, album: String, genre: String) {
        viewModelScope.launch {
            repo.saveTrackOverride(track.id, title, artist, album, genre)
            _toastMessage.tryEmit("Track details updated")
        }
    }

    suspend fun loadTrackTechnicalInfo(track: Track): Track = repo.enrichTechnicalDetails(track)

    // Sleep Timer
    fun setSleepTimer(minutes: Int, endOfTrack: Boolean = false) {
        val controller = mediaController ?: return
        val args = Bundle().apply {
            putLong(DarkPlayerMediaService.EXTRA_DURATION_MS, minutes * 60_000L)
            putBoolean(DarkPlayerMediaService.EXTRA_END_OF_TRACK, endOfTrack)
        }
        controller.sendCustomCommand(SessionCommand(DarkPlayerMediaService.ACTION_SET_SLEEP_TIMER, Bundle.EMPTY), args)
        val label = when {
            endOfTrack -> "Stop after current track"
            minutes >= 60 -> "${minutes / 60}h ${if (minutes % 60 > 0) "${minutes % 60}m" else ""}".trim()
            else -> "$minutes min"
        }
        _playbackState.value = _playbackState.value.copy(sleepTimerActive = true, sleepTimerLabel = label)
        _toastMessage.tryEmit("Sleep timer set: $label")
    }

    fun cancelSleepTimer() {
        mediaController?.sendCustomCommand(
            SessionCommand(DarkPlayerMediaService.ACTION_CANCEL_SLEEP_TIMER, Bundle.EMPTY), Bundle.EMPTY
        )
        _playbackState.value = _playbackState.value.copy(sleepTimerActive = false, sleepTimerLabel = null)
        _toastMessage.tryEmit("Sleep timer canceled")
    }

    // Poweramp DSP Mutations (instant in-memory + live AudioProcessor, 250ms debounced DataStore save)
    fun updateDsp(transform: (DspConfig) -> DspConfig) {
        val current = _pendingDsp.value ?: preferences.value.dsp
        val next = transform(current)
        _pendingDsp.value = next
        app.dspAudioProcessor.updateConfig(next)
        dspSaveJob?.cancel()
        dspSaveJob = viewModelScope.launch {
            delay(250L)
            prefsRepo.saveDsp(next)
            _pendingDsp.value = null
        }
    }

    fun resetDspDefaults() {
        val defaults = DspConfig()
        _pendingDsp.value = defaults
        app.dspAudioProcessor.updateConfig(defaults)
        app.dspAudioProcessor.resetTelemetry()
        dspSaveJob?.cancel()
        viewModelScope.launch {
            prefsRepo.saveDsp(defaults)
            _pendingDsp.value = null
            _toastMessage.tryEmit("DSP reset to flat defaults")
        }
    }

    fun applyPreset(preset: SavedEqPreset) {
        updateDsp { cur ->
            cur.copy(
                enabled = true,
                eqMode = preset.mode,
                activePresetName = preset.name,
                bands10Db = preset.bands10Db,
                bands31Db = preset.bands31Db,
                parametricBands = preset.parametricBands,
                preampDb = preset.preampDb,
                bassDb = preset.bassDb,
                trebleDb = preset.trebleDb,
                stereoWidth = preset.stereoWidth,
                balance = preset.balance,
                monoDownmix = preset.monoDownmix
            )
        }
    }

    fun saveCustomEqPreset(name: String) {
        val currentDsp = _pendingDsp.value ?: preferences.value.dsp
        viewModelScope.launch {
            repo.saveCustomEqPreset(name, currentDsp)
            prefsRepo.updateDsp { it.copy(activePresetName = name.trim()) }
            _toastMessage.tryEmit("Saved EQ preset \"$name\"")
        }
    }

    fun deleteCustomEqPreset(id: Long) = viewModelScope.launch { repo.deleteCustomEqPreset(id) }

    fun assignAutoEqRule(ruleType: EqAutoRuleType, matchKey: String, preset: SavedEqPreset) {
        viewModelScope.launch {
            repo.saveEqAutoRule(ruleType, matchKey, preset.id)
            _toastMessage.tryEmit("Auto-EQ: ${ruleType.label} → ${preset.name}")
        }
    }

    fun deleteAutoEqRule(id: Long) = viewModelScope.launch { repo.deleteEqAutoRule(id) }

    // Skin & Layout Mutations (instant in-memory, 250ms debounced DataStore save)
    fun updateSkin(transform: (SkinConfig) -> SkinConfig) {
        val current = _pendingSkin.value ?: preferences.value.skin
        val next = transform(current)
        _pendingSkin.value = next
        skinSaveJob?.cancel()
        skinSaveJob = viewModelScope.launch {
            delay(250L)
            prefsRepo.saveSkin(next)
            _pendingSkin.value = null
        }
    }

    fun updateGestures(transform: (GestureMap) -> GestureMap) = viewModelScope.launch { prefsRepo.updateGestures(transform) }

    // Device RAM Profile & Diagnostics
    fun setRamProfile(tier: DeviceRamTier, markSetupComplete: Boolean = true) {
        app.applyRamTierBudgets(tier)
        viewModelScope.launch {
            prefsRepo.setRamProfile(tier = tier, markSetupComplete = markSetupComplete)
            _toastMessage.tryEmit("Configured for ${tier.label}")
        }
    }

    fun setLightweightMode(enabled: Boolean) {
        viewModelScope.launch {
            prefsRepo.setLightweightMode(enabled)
        }
    }

    fun clearAppCaches() {
        viewModelScope.launch(Dispatchers.IO) {
            app.clearNonEssentialCaches(clearDiskArt = true)
            _toastMessage.tryEmit("Cleared image, palette & waveform caches")
        }
    }

    suspend fun captureDiagnosticsSnapshot(): DiagnosticsSnapshot {
        val runtime = Runtime.getRuntime()
        val usedMb = (runtime.totalMemory() - runtime.freeMemory()) / (1024f * 1024f)
        val maxMb = runtime.maxMemory() / (1024f * 1024f)
        val coilCache = app.imageLoader.memoryCache
        val coilUsedMb = (coilCache?.size ?: 0) / (1024f * 1024f)
        val coilMaxMb = (coilCache?.maxSize ?: 0) / (1024f * 1024f)
        val sp = _playbackState.value.signalPath
        return DiagnosticsSnapshot(
            usedHeapMb = usedMb,
            maxHeapMb = maxMb,
            coilMemMb = coilUsedMb,
            coilMemMaxMb = coilMaxMb,
            waveformCount = app.waveformDecoder.cacheCount(),
            waveformMax = app.waveformDecoder.maxCacheEntries(),
            paletteCount = AlbumPaletteCache.size(),
            paletteMax = AlbumPaletteCache.maxSize(),
            cachedTrackCount = repo.getCachedTrackCount(),
            dspTelemetry = app.dspAudioProcessor.getTelemetry(),
            currentCodec = sp.codec,
            bitDepth = sp.bitDepth,
            outputDevice = sp.outputDeviceName
        )
    }

    fun getDspTelemetry(): DspTelemetry = app.dspAudioProcessor.getTelemetry()

    fun resetLimiterOverload() {
        app.dspAudioProcessor.resetLimiterOverloadCount()
    }

    fun setThemeMode(mode: ThemeModeOption) = viewModelScope.launch { prefsRepo.setThemeMode(mode) }
    fun setAccentOption(accent: AccentOption) = viewModelScope.launch { prefsRepo.setAccentOption(accent) }
    fun setNowPlayingBgStyle(style: NowPlayingBgStyle) = viewModelScope.launch { prefsRepo.setNowPlayingBgStyle(style) }
    fun setTabOrder(order: List<LibraryTab>) = viewModelScope.launch { prefsRepo.setTabOrder(order) }
    fun setTrackSort(option: TrackSortOption, ascending: Boolean) = viewModelScope.launch { prefsRepo.setTrackSort(option, ascending) }
    fun setSkipSilence(enabled: Boolean) = viewModelScope.launch { prefsRepo.setSkipSilence(enabled) }
    fun setSmartVolume(enabled: Boolean) = viewModelScope.launch { prefsRepo.setSmartVolume(enabled) }
    fun setIgnoreShortClips(enabled: Boolean, threshold: Int? = null) = viewModelScope.launch { prefsRepo.setIgnoreShortClips(enabled, threshold) }
    fun setAutoPauseOnDisconnect(enabled: Boolean) = viewModelScope.launch { prefsRepo.setAutoPauseOnDisconnect(enabled) }
    fun setAutoResumeOnReconnect(enabled: Boolean) = viewModelScope.launch { prefsRepo.setAutoResumeOnReconnect(enabled) }
    fun setShakeToSkip(enabled: Boolean, sensitivity: Float? = null) = viewModelScope.launch { prefsRepo.setShakeToSkip(enabled, sensitivity) }
    fun setHeadsetActions(single: HeadsetClickAction, double: HeadsetClickAction, triple: HeadsetClickAction) =
        viewModelScope.launch { prefsRepo.setHeadsetActions(single, double, triple) }
    fun setDrivingMode(enabled: Boolean) = viewModelScope.launch { prefsRepo.setDrivingMode(enabled) }

    fun emitToast(msg: String) { _toastMessage.tryEmit(msg) }

    fun exportBackup(uri: Uri, settingsOnly: Boolean = false) {
        viewModelScope.launch {
            backupManager.exportToUri(uri, settingsOnly = settingsOnly)
                .onSuccess { _toastMessage.tryEmit(it) }
                .onFailure { _toastMessage.tryEmit("Export failed: ${it.message}") }
        }
    }

    fun shareBackupFile(context: Context, settingsOnly: Boolean = false) {
        viewModelScope.launch {
            backupManager.createShareableBackupFile(settingsOnly = settingsOnly)
                .onSuccess { file ->
                    val uri = FileProvider.getUriForFile(
                        context,
                        "${context.packageName}.fileprovider",
                        file
                    )
                    val label = if (settingsOnly) "Dark-Player Settings" else "Dark-Player Full Backup"
                    val sendIntent = Intent(Intent.ACTION_SEND).apply {
                        type = "application/json"
                        putExtra(Intent.EXTRA_STREAM, uri)
                        putExtra(Intent.EXTRA_SUBJECT, label)
                        clipData = ClipData.newUri(context.contentResolver, label, uri)
                        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    }
                    val chooser = Intent.createChooser(sendIntent, "Share $label").apply {
                        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                        if (context !is android.app.Activity) {
                            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        }
                    }
                    runCatching { context.startActivity(chooser) }
                        .onFailure { _toastMessage.tryEmit("No app found to share backup file.") }
                }
                .onFailure { _toastMessage.tryEmit("Share failed: ${it.message}") }
        }
    }

    fun importBackup(uri: Uri) {
        viewModelScope.launch {
            backupManager.importFromUri(uri)
                .onSuccess {
                    refreshWrappedMetadata()
                    refreshWrappedSummary()
                    _toastMessage.tryEmit(it)
                }
                .onFailure { _toastMessage.tryEmit("Restore failed: ${it.message}") }
        }
    }

    // Offline Music Wrapped & Listening Insights
    fun setWrappedPeriod(period: WrappedPeriod) {
        _wrappedPeriod.value = period
        refreshWrappedSummary(period)
    }

    fun updateWrapped(transform: (WrappedConfig) -> WrappedConfig) {
        viewModelScope.launch {
            prefsRepo.updateWrapped(transform)
            refreshWrappedSummary()
        }
    }

    fun updateStudio(transform: (StudioConfig) -> StudioConfig) {
        val next = transform(_pendingStudio.value ?: preferences.value.studio)
        _pendingStudio.value = next
        repo.setShowDemoTracks(next.showDemoTracks)
        studioSaveJob?.cancel()
        studioSaveJob = viewModelScope.launch {
            delay(180L)
            prefsRepo.saveStudio(next)
            _pendingStudio.value = null
        }
    }

    fun pushSettingsSnapshot(summary: String) {
        viewModelScope.launch {
            prefsRepo.pushSettingsHistory(summary)
        }
    }

    fun undoLastSettingChange() {
        viewModelScope.launch {
            val undone = prefsRepo.undoLastSettingChange()
            if (undone != null) {
                _pendingDsp.value = null
                _pendingSkin.value = null
                _pendingStudio.value = null
                _toastMessage.tryEmit("Undid: $undone")
            } else {
                _toastMessage.tryEmit("No recent changes to undo")
            }
        }
    }

    fun saveSmartRules(rules: List<SmartPlaylistRule>) {
        viewModelScope.launch {
            prefsRepo.saveSmartRules(rules)
        }
    }

    // Batch 3 Actions
    fun setLoopA(ms: Long) { _loopStartMs.value = ms.coerceAtLeast(0L); _toastMessage.tryEmit("Loop A set") }
    fun setLoopB(ms: Long) {
        val a = _loopStartMs.value ?: 0L
        if (ms > a + 500L) {
            _loopEndMs.value = ms
            _toastMessage.tryEmit("A-B Loop active")
        } else _toastMessage.tryEmit("Set B after point A")
    }
    fun clearLoop() { _loopStartMs.value = null; _loopEndMs.value = null; _toastMessage.tryEmit("A-B Loop cleared") }

    fun addBookmark(positionMs: Long, note: String) {
        val track = _playbackState.value.currentTrack ?: return
        viewModelScope.launch {
            app.database.dao().insertBookmark(TrackBookmarkEntity(trackId = track.id, positionMs = positionMs, note = note.trim()))
            _toastMessage.tryEmit("Bookmark saved")
        }
    }

    fun deleteBookmark(id: Long) {
        viewModelScope.launch { app.database.dao().deleteBookmark(id) }
    }

    fun setTrackRating(trackId: Long, halfStars: Int) {
        viewModelScope.launch {
            app.database.dao().upsertRating(TrackRatingEntity(trackId = trackId, halfStars = halfStars.coerceIn(0, 10)))
            _toastMessage.tryEmit(if (halfStars > 0) "Rated ${halfStars / 2.0}★" else "Rating cleared")
        }
    }

    fun snapshotQueueForUndo() {
        val st = _playbackState.value
        if (st.queue.isNotEmpty()) {
            if (queueUndoStack.size >= 8) queueUndoStack.removeFirst()
            queueUndoStack.addLast(st.queue to st.currentIndex.coerceAtLeast(0))
        }
    }

    fun undoLastQueueChange() {
        val prev = queueUndoStack.removeLastOrNull()
        if (prev != null) {
            playTracks(prev.first, prev.second, false)
            _toastMessage.tryEmit("Restored previous queue")
        } else {
            _toastMessage.tryEmit("No queue change to undo")
        }
    }

    fun startMoodRadio(mood: String) {
        val all = visibleTracks.value
        if (all.isEmpty()) return
        val filtered = when (mood.lowercase()) {
            "chill" -> all.filter { it.genre.contains("lo-fi", true) || it.genre.contains("ambient", true) || it.bpm in 1..95 }
            "focus" -> all.filter { it.genre.contains("ambient", true) || it.genre.contains("lo-fi", true) || it.genre.contains("acoustic", true) }
            "energy" -> all.filter { it.genre.contains("electronic", true) || it.genre.contains("rock", true) || it.bpm >= 115 }
            "acoustic" -> all.filter { it.genre.contains("acoustic", true) || it.genre.contains("jazz", true) || it.genre.contains("folk", true) }
            "favorites" -> all.filter { it.isFavorite }
            else -> all
        }.ifEmpty { all }
        snapshotQueueForUndo()
        playTracks(filtered.shuffled(), 0, false)
        _toastMessage.tryEmit("Started $mood Radio (${filtered.size} tracks)")
    }

    fun togglePomodoroTimer(workMin: Int, breakMin: Int) {
        if (_pomodoroActive.value) {
            pomodoroJob?.cancel()
            _pomodoroActive.value = false
            _pomodoroRemainingSec.value = 0
            _toastMessage.tryEmit("Focus timer stopped")
            return
        }
        _pomodoroActive.value = true
        _pomodoroRemainingSec.value = workMin * 60
        pomodoroJob?.cancel()
        pomodoroJob = viewModelScope.launch {
            while (_pomodoroRemainingSec.value > 0 && _pomodoroActive.value) {
                delay(1000L)
                _pomodoroRemainingSec.value = (_pomodoroRemainingSec.value - 1).coerceAtLeast(0)
            }
            if (_pomodoroActive.value) {
                _pomodoroActive.value = false
                app.database.dao().insertFocusSession(FocusSessionEntity(workMin = workMin, breakMin = breakMin))
                _toastMessage.tryEmit("Focus session complete! Take a $breakMin min break.")
            }
        }
    }

    fun setMusicAlarm(enabled: Boolean, hour: Int, minute: Int) {
        updateStudio { it.copy(alarmEnabled = enabled, alarmHour = hour, alarmMinute = minute) }
        if (enabled) {
            val ok = MusicAlarmScheduler.scheduleDaily(app, hour, minute)
            _toastMessage.tryEmit(if (ok) "Alarm set for %02d:%02d".format(hour, minute) else "Could not schedule alarm")
        } else {
            MusicAlarmScheduler.cancel(app)
            _toastMessage.tryEmit("Music alarm off")
        }
    }

    fun moveTrackToTrash(track: Track) {
        viewModelScope.launch {
            app.database.dao().insertTrashEntry(TrashBinEntity(track.id, track.title, track.artist, track.filePath))
            _toastMessage.tryEmit("Moved \"${track.title}\" to Trash Bin")
        }
    }

    fun restoreTrackFromTrash(trackId: Long) {
        viewModelScope.launch {
            app.database.dao().restoreFromTrash(trackId)
            _toastMessage.tryEmit("Restored track from Trash Bin")
        }
    }

    fun emptyTrashBin() {
        viewModelScope.launch {
            app.database.dao().emptyTrashBin()
            _toastMessage.tryEmit("Trash Bin emptied")
        }
    }

    fun resetWrappedPeriod(period: WrappedPeriod) {
        viewModelScope.launch {
            wrappedRepo.clearPeriod(period)
            refreshWrappedMetadata()
            refreshWrappedSummary(period)
            _toastMessage.tryEmit("Cleared Wrapped data for selected period")
        }
    }

    fun refreshWrappedSummary(period: WrappedPeriod = _wrappedPeriod.value) {
        viewModelScope.launch {
            _wrappedLoading.value = true
            runCatching {
                val cfg = preferences.value.wrapped
                val hidden = repo.hiddenFolders.first()
                wrappedRepo.loadSummary(period, cfg, hidden)
            }.onSuccess { summary ->
                _wrappedSummary.value = summary
            }
            _wrappedLoading.value = false
        }
    }

    private suspend fun refreshWrappedMetadata() {
        runCatching {
            val streak = wrappedRepo.computeCurrentStreakDays()
            _currentStreakDays.value = streak
            val earliest = app.database.dao().getEarliestPlaySessionMs()
            val currentYear = Calendar.getInstance().get(Calendar.YEAR)
            val startYear = if (earliest != null && earliest > 0L) {
                Calendar.getInstance().apply { timeInMillis = earliest }.get(Calendar.YEAR)
            } else currentYear
            _availableWrappedYears.value = (startYear..currentYear).toList().reversed().ifEmpty { listOf(currentYear) }
        }
    }

    fun setCustomGalleryBackground(uri: Uri) {
        viewModelScope.launch {
            val savedPath = copyGalleryImageToInternal(app, uri)
            if (savedPath != null) {
                updateSkin { it.copy(customBgUri = savedPath) }
                _toastMessage.tryEmit("Custom gallery background applied")
            } else {
                _toastMessage.tryEmit("Could not read selected image")
            }
        }
    }

    fun clearCustomGalleryBg() {
        viewModelScope.launch {
            clearCustomGalleryBackground(app)
            updateSkin { it.copy(customBgUri = "") }
            _toastMessage.tryEmit("Cleared custom background")
        }
    }

    fun saveSkinSlot(slot: Int, name: String) {
        viewModelScope.launch {
            val json = prefsRepo.skinToJson(preferences.value.skin).toString()
            repo.saveSkinSlot(slot, name, json)
            updateSkin { it.copy(activeSkinSlot = slot.coerceIn(1, 3)) }
            _toastMessage.tryEmit("Saved Skin Slot $slot: ${name.ifBlank { "Slot $slot" }}")
        }
    }

    fun applySkinSlot(slot: Int) {
        viewModelScope.launch {
            val entity = repo.getSkinSlot(slot)
            if (entity == null) {
                _toastMessage.tryEmit("Skin Slot $slot is empty")
                return@launch
            }
            val parsed = runCatching { prefsRepo.skinFromJson(JSONObject(entity.jsonPayload)) }.getOrNull()
            if (parsed != null) {
                updateSkin { parsed.copy(activeSkinSlot = slot.coerceIn(1, 3)) }
                _toastMessage.tryEmit("Applied \"${entity.name}\"")
            } else {
                _toastMessage.tryEmit("Skin Slot $slot data could not be loaded")
            }
        }
    }

    fun deleteSkinSlot(slot: Int) {
        viewModelScope.launch {
            repo.deleteSkinSlot(slot)
            if (preferences.value.skin.activeSkinSlot == slot) {
                updateSkin { it.copy(activeSkinSlot = 0) }
            }
            _toastMessage.tryEmit("Deleted Skin Slot $slot")
        }
    }

    fun importAutoEqFile(uri: Uri) {
        viewModelScope.launch(Dispatchers.IO) {
            runCatching {
                val raw = app.contentResolver.openInputStream(uri)?.use { it.bufferedReader(Charsets.UTF_8).readText() }
                    ?: error("Cannot open AutoEq file.")
                val fileName = uri.lastPathSegment?.substringAfterLast('/')?.substringBeforeLast('.') ?: "AutoEq Import"
                val preset = parseAutoEqText(fileName, raw)
                    ?: error("No valid EqualizerAPO Filter lines found.")
                repo.saveCustomEqPreset(preset.name, preferences.value.dsp.copy(
                    enabled = true,
                    eqMode = preset.mode,
                    activePresetName = preset.name,
                    parametricBands = preset.parametricBands,
                    preampDb = preset.preampDb
                ))
                applyPreset(preset)
                _toastMessage.tryEmit("Imported AutoEq: ${preset.name} (${preset.parametricBands.size} bands)")
            }.onFailure {
                _toastMessage.tryEmit("AutoEq import failed: ${it.message}")
            }
        }
    }

    fun runAutoArtworkDownload() {
        if (_artworkDownloadState.value.isRunning) return
        val wifiOnly = preferences.value.skin.artworkWifiOnly
        if (!ArtworkDownloader.isNetworkAllowed(app, wifiOnly)) {
            _toastMessage.tryEmit(
                if (wifiOnly) "Connect to Wi-Fi or turn off Wi-Fi Only to fetch artwork."
                else "No internet connection available."
            )
            return
        }
        val missingAlbums = albums.value.filter { it.albumArtUri == null }
        if (missingAlbums.isEmpty()) {
            _toastMessage.tryEmit("All albums already have artwork.")
            return
        }
        artworkJob?.cancel()
        artworkJob = viewModelScope.launch(Dispatchers.IO) {
            val dao = repo.getDaoForArtwork()
            var downloaded = 0
            _artworkDownloadState.value = ArtworkDownloadState(
                isRunning = true,
                doneCount = 0,
                totalCount = missingAlbums.size,
                downloadedCount = 0,
                statusMessage = "Scanning ${missingAlbums.size} albums…"
            )
            missingAlbums.forEachIndexed { idx, album ->
                val result = ArtworkDownloader.fetchMissingArtworkForAlbum(
                    context = app,
                    dao = dao,
                    artist = album.artist,
                    album = album.title,
                    wifiOnly = wifiOnly
                )
                if (result != null) downloaded++
                _artworkDownloadState.value = ArtworkDownloadState(
                    isRunning = true,
                    doneCount = idx + 1,
                    totalCount = missingAlbums.size,
                    downloadedCount = downloaded,
                    statusMessage = "Checked ${idx + 1}/${missingAlbums.size} · Found $downloaded"
                )
            }
            repo.refreshFetchedArtworkIndex()
            _artworkDownloadState.value = ArtworkDownloadState(
                isRunning = false,
                doneCount = missingAlbums.size,
                totalCount = missingAlbums.size,
                downloadedCount = downloaded,
                statusMessage = "Complete: downloaded $downloaded album covers"
            )
            _toastMessage.tryEmit("Downloaded $downloaded missing album covers")
        }
    }

    fun cancelAutoArtworkDownload() {
        artworkJob?.cancel()
        artworkJob = null
        _artworkDownloadState.value = _artworkDownloadState.value.copy(
            isRunning = false,
            statusMessage = "Download canceled"
        )
    }

    fun clearFetchedArtworkCache() {
        viewModelScope.launch(Dispatchers.IO) {
            ArtworkDownloader.clearAllCachedArtwork(app, repo.getDaoForArtwork())
            repo.clearFetchedArtworkIndex()
            _artworkDownloadState.value = ArtworkDownloadState()
            _toastMessage.tryEmit("Cleared downloaded artwork cache")
        }
    }

    fun importCueFile(uri: Uri) {
        viewModelScope.launch {
            CueSheetParser.parseFromUri(app, uri)
                .onSuccess { tracks ->
                    repo.importCueTracks(uri.toString(), tracks)
                    _toastMessage.tryEmit("Imported CUE sheet (${tracks.size} virtual tracks)")
                }
                .onFailure { _toastMessage.tryEmit("CUE import failed: ${it.message}") }
        }
    }

    fun clearCueSheets() {
        viewModelScope.launch {
            repo.clearCueTracks()
            _toastMessage.tryEmit("Cleared imported CUE tracks")
        }
    }

    fun importPlaylistFile(uri: Uri, displayName: String) {
        viewModelScope.launch {
            PlaylistPortability.importPlaylist(app, uri, displayName, visibleTracks.value)
                .onSuccess { result ->
                    if (result.matchedTrackIds.isEmpty()) {
                        _toastMessage.tryEmit("No matching local tracks found (${result.totalEntries} entries)")
                    } else {
                        repo.createPlaylist(result.name, result.matchedTrackIds)
                        _toastMessage.tryEmit("Imported \"${result.name}\" (${result.matchedTrackIds.size}/${result.totalEntries} matched)")
                    }
                }
                .onFailure { _toastMessage.tryEmit("Playlist import failed: ${it.message}") }
        }
    }

    fun exportPlaylistFile(playlist: UserPlaylist, format: PlaylistFileFormat, uri: Uri) {
        viewModelScope.launch {
            val tracks = resolveTracks(playlist.trackIds)
            PlaylistPortability.exportPlaylist(app, uri, playlist.name, tracks, format)
                .onSuccess { _toastMessage.tryEmit(it) }
                .onFailure { _toastMessage.tryEmit("Playlist export failed: ${it.message}") }
        }
    }

    fun switchLauncherIcon(style: com.example.domain.model.LauncherIconStyle) {
        val ok = com.example.ui.util.LauncherIconManager.applyLauncherIcon(app, style)
        if (ok) {
            updateStudio { it.copy(launcherIconStyle = style) }
            _toastMessage.tryEmit("Launcher icon set to ${style.label}. Home screen updates shortly.")
        } else {
            _toastMessage.tryEmit("Could not switch launcher icon on this device.")
        }
    }

    fun resolveTracks(ids: List<Long>): List<Track> = ids.mapNotNull { trackLookupById[it] }

    override fun onCleared() {
        progressJob?.cancel()
        lyricsJob?.cancel()
        paletteJob?.cancel()
        waveformJob?.cancel()
        dspSaveJob?.cancel()
        skinSaveJob?.cancel()
        studioSaveJob?.cancel()
        bookmarksJob?.cancel()
        pomodoroJob?.cancel()
        artworkJob?.cancel()
        mediaController?.removeListener(controllerListener)
        controllerFuture?.let { MediaController.releaseFuture(it) }
        super.onCleared()
    }
}
