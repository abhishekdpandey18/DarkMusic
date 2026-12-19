package com.example.data.media

import android.os.SystemClock
import com.example.data.local.DarkPlayerDao
import com.example.data.local.PlaySessionEntity
import com.example.domain.model.Track
import com.example.domain.model.WrappedConfig
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/**
 * Lightweight in-memory playback accumulator that records exact listening time, seeks,
 * skips, completions, format, bitrate, and audio output route, flushing safely to Room
 * on pause, track transition, service destroy, and onTrimMemory.
 */
class PlaySessionTracker(
    private val dao: DarkPlayerDao,
    private val scope: CoroutineScope
) {
    private val lock = Any()

    private var activeTrack: Track? = null
    private var activeRoute: String = "Speaker"
    private var activeSpeed: Float = 1.0f
    private var sessionStartedEpochMs: Long = 0L
    private var playSegmentStartElapsedMs: Long = 0L
    private var accumulatedWallMs: Long = 0L
    private var completedCount: Int = 0
    private var seekCount: Int = 0
    private var skipCount: Int = 0
    private var isPlayingNow: Boolean = false

    fun onTrackStartedOrChanged(
        newTrack: Track?,
        outputRouteType: String,
        playbackSpeed: Float,
        config: WrappedConfig,
        hiddenFolders: Set<String>,
        shortClipThresholdSec: Int,
        ignoreShortClips: Boolean,
        wasSkip: Boolean
    ) {
        val toFlush: PlaySessionEntity?
        synchronized(lock) {
            if (wasSkip && activeTrack != null) {
                skipCount++
            }
            toFlush = snapshotAndResetLocked(config, hiddenFolders, shortClipThresholdSec, ignoreShortClips)
            if (newTrack != null) {
                activeTrack = newTrack
                activeRoute = normalizeRoute(outputRouteType)
                activeSpeed = playbackSpeed.coerceIn(0.5f, 2.0f)
                sessionStartedEpochMs = System.currentTimeMillis()
                playSegmentStartElapsedMs = if (isPlayingNow) SystemClock.elapsedRealtime() else 0L
            }
        }
        persistAsync(toFlush)
    }

    fun onPlayingChanged(
        isPlaying: Boolean,
        outputRouteType: String,
        playbackSpeed: Float,
        config: WrappedConfig,
        hiddenFolders: Set<String>,
        shortClipThresholdSec: Int,
        ignoreShortClips: Boolean
    ) {
        var toFlush: PlaySessionEntity? = null
        synchronized(lock) {
            val now = SystemClock.elapsedRealtime()
            if (isPlaying) {
                if (!isPlayingNow) {
                    isPlayingNow = true
                    playSegmentStartElapsedMs = now
                    activeRoute = normalizeRoute(outputRouteType)
                    activeSpeed = playbackSpeed.coerceIn(0.5f, 2.0f)
                }
            } else {
                if (isPlayingNow && playSegmentStartElapsedMs > 0L) {
                    accumulatedWallMs += (now - playSegmentStartElapsedMs).coerceAtLeast(0L)
                }
                isPlayingNow = false
                playSegmentStartElapsedMs = 0L
                // Flush cleanly on pause so force-closes never lose listened minutes
                toFlush = snapshotKeepTrackLocked(config, hiddenFolders, shortClipThresholdSec, ignoreShortClips)
            }
        }
        persistAsync(toFlush)
    }

    fun onSeek() {
        synchronized(lock) {
            if (activeTrack != null) seekCount++
        }
    }

    fun onTrackCompleted() {
        synchronized(lock) {
            if (activeTrack != null) completedCount++
        }
    }

    fun onOutputRouteChanged(routeType: String) {
        synchronized(lock) {
            activeRoute = normalizeRoute(routeType)
        }
    }

    fun flushNow(
        config: WrappedConfig,
        hiddenFolders: Set<String>,
        shortClipThresholdSec: Int,
        ignoreShortClips: Boolean
    ) {
        val toFlush: PlaySessionEntity?
        synchronized(lock) {
            toFlush = snapshotAndResetLocked(config, hiddenFolders, shortClipThresholdSec, ignoreShortClips)
        }
        persistAsync(toFlush)
    }

    private fun snapshotKeepTrackLocked(
        config: WrappedConfig,
        hiddenFolders: Set<String>,
        shortClipThresholdSec: Int,
        ignoreShortClips: Boolean
    ): PlaySessionEntity? {
        val track = activeTrack ?: return null
        val entity = buildEntityIfAllowedLocked(track, config, hiddenFolders, shortClipThresholdSec, ignoreShortClips)
        accumulatedWallMs = 0L
        completedCount = 0
        seekCount = 0
        skipCount = 0
        sessionStartedEpochMs = System.currentTimeMillis()
        return entity
    }

    private fun snapshotAndResetLocked(
        config: WrappedConfig,
        hiddenFolders: Set<String>,
        shortClipThresholdSec: Int,
        ignoreShortClips: Boolean
    ): PlaySessionEntity? {
        val now = SystemClock.elapsedRealtime()
        if (isPlayingNow && playSegmentStartElapsedMs > 0L) {
            accumulatedWallMs += (now - playSegmentStartElapsedMs).coerceAtLeast(0L)
            playSegmentStartElapsedMs = now
        }
        val track = activeTrack
        val entity = if (track != null) {
            buildEntityIfAllowedLocked(track, config, hiddenFolders, shortClipThresholdSec, ignoreShortClips)
        } else null
        activeTrack = null
        accumulatedWallMs = 0L
        completedCount = 0
        seekCount = 0
        skipCount = 0
        sessionStartedEpochMs = 0L
        return entity
    }

    private fun buildEntityIfAllowedLocked(
        track: Track,
        config: WrappedConfig,
        hiddenFolders: Set<String>,
        shortClipThresholdSec: Int,
        ignoreShortClips: Boolean
    ): PlaySessionEntity? {
        if (!config.trackingEnabled || config.incognitoActive) return null
        if (accumulatedWallMs < 1_000L) return null
        if (!config.includeHiddenFolders && track.folderPath in hiddenFolders) return null
        if (!config.includeShortClips && ignoreShortClips && track.durationMs < shortClipThresholdSec * 1_000L) return null
        if (config.excludedArtists.any { it.equals(track.artist, ignoreCase = true) }) return null
        if (config.excludedFolders.any { track.folderPath.startsWith(it, ignoreCase = true) }) return null

        return PlaySessionEntity(
            trackId = track.id,
            trackUri = track.contentUri.toString(),
            title = track.title,
            artist = track.artist.ifBlank { "Unknown Artist" },
            album = track.album.ifBlank { "Unknown Album" },
            genre = track.genre.ifBlank { "Unknown" },
            format = track.formatBadge.ifBlank { "AUDIO" },
            bitrateKbps = track.bitrateKbps.coerceAtLeast(0),
            folderPath = track.folderPath,
            artworkUri = track.albumArtUri?.toString(),
            startedAtEpochMs = if (sessionStartedEpochMs > 0L) sessionStartedEpochMs else System.currentTimeMillis(),
            listenedMs = accumulatedWallMs,
            trackDurationMs = track.durationMs.coerceAtLeast(0L),
            playbackSpeed = activeSpeed,
            completedCount = completedCount,
            seekCount = seekCount,
            skipCount = skipCount,
            outputRoute = activeRoute
        )
    }

    private fun persistAsync(entity: PlaySessionEntity?) {
        if (entity == null) return
        scope.launch(Dispatchers.IO) {
            runCatching { dao.insertPlaySession(entity) }
        }
    }

    private fun normalizeRoute(type: String): String = when (type.uppercase()) {
        "BLUETOOTH" -> "Bluetooth"
        "WIRED" -> "Wired"
        "USB" -> "USB DAC"
        else -> "Speaker"
    }
}
