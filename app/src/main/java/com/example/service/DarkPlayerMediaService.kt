package com.example.service

import android.app.KeyguardManager
import android.app.PendingIntent
import android.bluetooth.BluetoothA2dp
import android.bluetooth.BluetoothDevice
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.media.AudioManager
import android.os.Bundle
import androidx.annotation.OptIn
import androidx.core.content.ContextCompat
import androidx.glance.appwidget.updateAll
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.PlaybackParameters
import androidx.media3.common.Player
import androidx.media3.common.TrackSelectionParameters.AudioOffloadPreferences
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.DefaultLoadControl
import androidx.media3.exoplayer.DefaultRenderersFactory
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.analytics.AnalyticsListener
import androidx.media3.exoplayer.audio.AudioSink
import androidx.media3.exoplayer.audio.DefaultAudioSink
import androidx.media3.session.CommandButton
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaSessionService
import androidx.media3.session.SessionCommand
import androidx.media3.session.SessionResult
import com.example.DarkPlayerApplication
import com.example.MainActivity
import com.example.domain.model.AppPreferences
import com.example.domain.model.ReplayGainMode
import com.example.domain.model.VisualizerMode
import com.example.ui.screens.LockScreenPlayerActivity
import com.example.widget.DarkPlayerWidget
import com.example.widget.WidgetStateStore
import com.google.common.util.concurrent.Futures
import com.google.common.util.concurrent.ListenableFuture
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlin.math.pow

@OptIn(UnstableApi::class)
class DarkPlayerMediaService : MediaSessionService() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private lateinit var player: ExoPlayer
    private var mediaSession: MediaSession? = null
    private lateinit var notificationPlayerManager: NotificationPlayerManager

    private var latestPrefs: AppPreferences = AppPreferences()
    private var latestFavoriteIds: Set<Long> = emptySet()
    private var latestHiddenFolders: Set<String> = emptySet()
    private var sleepJob: Job? = null
    private var stopAfterCurrentTrack: Boolean = false
    private var lastRecordedTrackId: Long = -1L
    private var lastWidgetSignature: String = ""
    private var lastAppliedSpeed: Float = -1f
    private var lastAppliedPitch: Float = Float.NaN
    private var lastOffloadEnabled: Boolean? = null
    private var headsetReceiverRegistered = false
    private var screenOnReceiverRegistered = false

    private val analyticsListener = object : AnalyticsListener {
        override fun onAudioUnderrun(
            eventTime: AnalyticsListener.EventTime,
            bufferSize: Int,
            bufferSizeMs: Long,
            elapsedSinceLastFeedMs: Long
        ) {
            (application as? DarkPlayerApplication)?.dspAudioProcessor?.incrementUnderrunCount()
        }
    }

    private val screenOnReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            if (intent.action != Intent.ACTION_SCREEN_ON) return
            if (!latestPrefs.skin.lockScreenCardEnabled || !player.isPlaying) return
            val km = getSystemService(Context.KEYGUARD_SERVICE) as? KeyguardManager ?: return
            if (km.isKeyguardLocked) {
                runCatching {
                    val launch = Intent(this@DarkPlayerMediaService, LockScreenPlayerActivity::class.java).apply {
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
                    }
                    startActivity(launch)
                }
            }
        }
    }

    private val btReconnectReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            when (intent.action) {
                BluetoothA2dp.ACTION_CONNECTION_STATE_CHANGED -> {
                    val state = intent.getIntExtra(BluetoothA2dp.EXTRA_STATE, -1)
                    if (state == BluetoothA2dp.STATE_CONNECTED && latestPrefs.autoResumeOnReconnect) {
                        if (player.mediaItemCount > 0 && !player.isPlaying) {
                            player.play()
                        }
                    }
                }
                AudioManager.ACTION_HEADSET_PLUG -> {
                    val state = intent.getIntExtra("state", -1)
                    if (state == 1 && latestPrefs.autoResumeOnReconnect) {
                        if (player.mediaItemCount > 0 && !player.isPlaying) {
                            player.play()
                        }
                    }
                }
                BluetoothDevice.ACTION_ACL_DISCONNECTED -> {
                    if (latestPrefs.autoPauseOnDisconnect && player.isPlaying) {
                        player.pause()
                    }
                }
            }
        }
    }

    private val playerListener = object : Player.Listener {
        override fun onAudioSessionIdChanged(audioSessionId: Int) {
            applyVolumeBooster(audioSessionId)
        }

        override fun onIsPlayingChanged(isPlaying: Boolean) {
            val app = application as DarkPlayerApplication
            app.playSessionTracker.onPlayingChanged(
                isPlaying = isPlaying,
                outputRouteType = app.audioRouteMonitor.currentRoute.value.type,
                playbackSpeed = latestPrefs.dsp.playbackSpeed,
                config = latestPrefs.wrapped,
                hiddenFolders = latestHiddenFolders,
                shortClipThresholdSec = latestPrefs.shortClipThresholdSeconds,
                ignoreShortClips = latestPrefs.ignoreShortClipsEnabled
            )
            syncWidgetState()
            if (isPlaying) {
                recordCurrentTrackIfNeeded()
                refreshReplayGain()
            }
        }

        override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
            val app = application as DarkPlayerApplication
            val trackId = mediaItem?.mediaId?.toLongOrNull()
            val track = trackId?.let { id -> app.musicRepository.getAllRawTracksIncludingDemo().firstOrNull { it.id == id } }
            val wasSkip = reason == Player.MEDIA_ITEM_TRANSITION_REASON_SEEK
            if (reason == Player.MEDIA_ITEM_TRANSITION_REASON_AUTO || reason == Player.MEDIA_ITEM_TRANSITION_REASON_REPEAT) {
                app.playSessionTracker.onTrackCompleted()
            }
            if (latestPrefs.studio.vinylNeedleDropEnabled && track != null) {
                app.dspAudioProcessor.triggerVinylNeedleDrop()
            }
            app.playSessionTracker.onTrackStartedOrChanged(
                newTrack = track,
                outputRouteType = app.audioRouteMonitor.currentRoute.value.type,
                playbackSpeed = latestPrefs.dsp.playbackSpeed,
                config = latestPrefs.wrapped,
                hiddenFolders = latestHiddenFolders,
                shortClipThresholdSec = latestPrefs.shortClipThresholdSeconds,
                ignoreShortClips = latestPrefs.ignoreShortClipsEnabled,
                wasSkip = wasSkip
            )
            if (stopAfterCurrentTrack && reason == Player.MEDIA_ITEM_TRANSITION_REASON_AUTO) {
                stopAfterCurrentTrack = false
                player.pause()
            }
            refreshReplayGain()
            resolveAutoEqForCurrentState()
            updateSessionCustomLayout()
            syncWidgetState()
            if (player.isPlaying) {
                recordCurrentTrackIfNeeded()
            }
        }

        override fun onPositionDiscontinuity(
            oldPosition: Player.PositionInfo,
            newPosition: Player.PositionInfo,
            reason: Int
        ) {
            if (reason == Player.DISCONTINUITY_REASON_SEEK &&
                oldPosition.mediaItemIndex == newPosition.mediaItemIndex
            ) {
                (application as DarkPlayerApplication).playSessionTracker.onSeek()
            }
        }

        override fun onPlaybackStateChanged(playbackState: Int) {
            if (playbackState == Player.STATE_ENDED) {
                val app = application as DarkPlayerApplication
                app.playSessionTracker.onTrackCompleted()
                app.playSessionTracker.flushNow(
                    config = latestPrefs.wrapped,
                    hiddenFolders = latestHiddenFolders,
                    shortClipThresholdSec = latestPrefs.shortClipThresholdSeconds,
                    ignoreShortClips = latestPrefs.ignoreShortClipsEnabled
                )
                if (stopAfterCurrentTrack) {
                    stopAfterCurrentTrack = false
                }
            }
            syncWidgetState()
        }

        override fun onPlayerError(error: PlaybackException) {
            if (player.hasNextMediaItem()) {
                player.seekToNextMediaItem()
                player.prepare()
                player.play()
            }
        }
    }

    override fun onCreate() {
        super.onCreate()
        val app = application as DarkPlayerApplication
        val dspProcessor = app.dspAudioProcessor

        val audioAttributes = AudioAttributes.Builder()
            .setUsage(C.USAGE_MEDIA)
            .setContentType(C.AUDIO_CONTENT_TYPE_MUSIC)
            .build()

        // Custom RenderersFactory injecting our 64-bit Double RBJ Biquad DSP AudioProcessor
        // Zero legacy android.media.audiofx stacking; float output enabled when hardware supports it
        val renderersFactory = object : DefaultRenderersFactory(this) {
            override fun buildAudioSink(
                context: Context,
                enableFloatOutput: Boolean,
                enableAudioTrackPlaybackParams: Boolean
            ): AudioSink {
                return DefaultAudioSink.Builder(context)
                    .setAudioProcessors(arrayOf(dspProcessor))
                    .setEnableFloatOutput(true)
                    .setEnableAudioTrackPlaybackParams(enableAudioTrackPlaybackParams)
                    .build()
            }
        }

        // Layer 8: Anti-underrun buffer tuning for glitch-free background & hi-res FLAC decoding
        val loadControl = DefaultLoadControl.Builder()
            .setBufferDurationsMs(20_000, 60_000, 2_000, 4_000)
            .build()

        player = ExoPlayer.Builder(this, renderersFactory)
            .setLoadControl(loadControl)
            .setAudioAttributes(audioAttributes, true)
            .setHandleAudioBecomingNoisy(true)
            .setWakeMode(C.WAKE_MODE_LOCAL)
            .build()

        player.addListener(playerListener)
        player.addAnalyticsListener(analyticsListener)

        notificationPlayerManager = NotificationPlayerManager(
            context = this,
            prefsProvider = { latestPrefs },
            favoritesProvider = { latestFavoriteIds },
            boostActiveProvider = { app.volumeBoosterEngine.status.value.active }
        )
        setMediaNotificationProvider(notificationPlayerManager)

        val sessionActivityIntent = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            },
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        val favCommand = SessionCommand(ACTION_TOGGLE_FAVORITE, Bundle.EMPTY)
        val favButton = CommandButton.Builder(CommandButton.ICON_HEART_UNFILLED)
            .setDisplayName("Favorite")
            .setSessionCommand(favCommand)
            .build()

        mediaSession = MediaSession.Builder(this, player)
            .setSessionActivity(sessionActivityIntent)
            .setCustomLayout(listOf(favButton))
            .setCallback(object : MediaSession.Callback {
                override fun onConnect(
                    session: MediaSession,
                    controller: MediaSession.ControllerInfo
                ): MediaSession.ConnectionResult {
                    val commands = MediaSession.ConnectionResult.DEFAULT_SESSION_COMMANDS
                        .buildUpon()
                        .add(favCommand)
                        .add(SessionCommand(ACTION_SET_SLEEP_TIMER, Bundle.EMPTY))
                        .add(SessionCommand(ACTION_CANCEL_SLEEP_TIMER, Bundle.EMPTY))
                        .build()
                    return MediaSession.ConnectionResult.AcceptedResultBuilder(session)
                        .setAvailableSessionCommands(commands)
                        .build()
                }

                override fun onCustomCommand(
                    session: MediaSession,
                    controller: MediaSession.ControllerInfo,
                    customCommand: SessionCommand,
                    args: Bundle
                ): ListenableFuture<SessionResult> {
                    when (customCommand.customAction) {
                        ACTION_TOGGLE_FAVORITE -> {
                            val trackId = player.currentMediaItem?.mediaId?.toLongOrNull()
                            if (trackId != null) {
                                serviceScope.launch {
                                    val favs = app.musicRepository.favoriteIds.first()
                                    app.musicRepository.toggleFavorite(trackId, trackId in favs)
                                }
                            }
                        }
                        ACTION_SET_SLEEP_TIMER -> {
                            scheduleSleepTimer(
                                args.getLong(EXTRA_DURATION_MS, 0L),
                                args.getBoolean(EXTRA_END_OF_TRACK, false)
                            )
                        }
                        ACTION_CANCEL_SLEEP_TIMER -> cancelSleepTimer()
                    }
                    return Futures.immediateFuture(SessionResult(SessionResult.RESULT_SUCCESS))
                }
            })
            .build()

        // Observe preference changes reactively and push live DSP updates lock-free
        serviceScope.launch {
            app.preferencesRepository.preferences.collect { prefs ->
                latestPrefs = prefs
                app.musicRepository.setShowDemoTracks(prefs.studio.showDemoTracks)
                app.applyRamTierBudgets(prefs.ramTier)
                player.setHandleAudioBecomingNoisy(prefs.autoPauseOnDisconnect)
                player.skipSilenceEnabled = prefs.skipSilence || prefs.dsp.silenceTrimmerEnabled
                val targetSpeed = prefs.dsp.playbackSpeed.coerceIn(0.5f, 2f)
                val targetPitch = 2.0.pow(prefs.dsp.pitchSemitones.toDouble() / 12.0).toFloat()
                    .coerceIn(0.5f, 2f)
                // Avoid resetting PlaybackParameters on unrelated UI/EQ edits to prevent audio micro-glitches
                if (targetSpeed != lastAppliedSpeed || targetPitch != lastAppliedPitch) {
                    lastAppliedSpeed = targetSpeed
                    lastAppliedPitch = targetPitch
                    player.playbackParameters = PlaybackParameters(targetSpeed, targetPitch)
                }
                // Layer 8: Enable hardware offload only during untouched Pure Direct Bypass at 1.0x speed/pitch
                val shouldOffload = prefs.dsp.pureDirectBypass &&
                    kotlin.math.abs(targetSpeed - 1.0f) < 0.001f &&
                    kotlin.math.abs(prefs.dsp.pitchSemitones) < 0.01f
                if (shouldOffload != lastOffloadEnabled) {
                    lastOffloadEnabled = shouldOffload
                    runCatching {
                        val offloadPrefs = AudioOffloadPreferences.Builder()
                            .setAudioOffloadMode(
                                if (shouldOffload) {
                                    AudioOffloadPreferences.AUDIO_OFFLOAD_MODE_ENABLED
                                } else {
                                    AudioOffloadPreferences.AUDIO_OFFLOAD_MODE_DISABLED
                                }
                            )
                            .setIsGaplessSupportRequired(true)
                            .build()
                        player.trackSelectionParameters = player.trackSelectionParameters
                            .buildUpon()
                            .setAudioOffloadPreferences(offloadPrefs)
                            .build()
                    }
                }
                dspProcessor.updateConfig(prefs.dsp)
                val allowViz = !prefs.dsp.pureDirectBypass &&
                    prefs.skin.visualizerMode != VisualizerMode.OFF &&
                    !prefs.lightweightMode
                dspProcessor.setVisualizerActive(allowViz)
                dspProcessor.setBeatPulseActive(!prefs.dsp.pureDirectBypass && prefs.studio.beatPulseHapticsEnabled)
                applyVolumeBooster(player.audioSessionId)
                refreshReplayGain()
                updateSessionCustomLayout()
                refreshNotificationSafely()
                syncWidgetState()
            }
        }

        // Re-evaluate smart Auto-EQ and notify tracker whenever output route changes (BT / wired / USB / speaker)
        serviceScope.launch {
            app.audioRouteMonitor.currentRoute.collect { route ->
                app.playSessionTracker.onOutputRouteChanged(route.type)
                resolveAutoEqForCurrentState()
            }
        }

        // Keep notification favorite button synced
        serviceScope.launch {
            app.musicRepository.favoriteIds.collect { favs ->
                latestFavoriteIds = favs
                updateSessionCustomLayout()
                refreshNotificationSafely()
            }
        }

        // Keep hidden folder list cached for offline play session filtering
        serviceScope.launch {
            app.musicRepository.hiddenFolders.collect { hidden ->
                latestHiddenFolders = hidden
            }
        }

        registerHeadsetReceiver()
        registerScreenOnReceiver()
    }

    private fun updateSessionCustomLayout() {
        val session = mediaSession ?: return
        if (!latestPrefs.skin.notifShowFavorite) {
            session.setCustomLayout(emptyList())
            return
        }
        val currentId = player.currentMediaItem?.mediaId?.toLongOrNull()
        val isFav = currentId != null && currentId in latestFavoriteIds
        val updatedButton = CommandButton.Builder(
            if (isFav) CommandButton.ICON_HEART_FILLED else CommandButton.ICON_HEART_UNFILLED
        )
            .setDisplayName(if (isFav) "Unfavorite" else "Favorite")
            .setSessionCommand(SessionCommand(ACTION_TOGGLE_FAVORITE, Bundle.EMPTY))
            .build()
        session.setCustomLayout(listOf(updatedButton))
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val app = application as DarkPlayerApplication
        when (intent?.action) {
            ACTION_WIDGET_PLAY_PAUSE -> {
                if (player.isPlaying) player.pause()
                else if (player.mediaItemCount > 0) player.play()
            }
            ACTION_WIDGET_NEXT -> if (player.hasNextMediaItem()) player.seekToNextMediaItem()
            ACTION_WIDGET_PREV -> player.seekToPreviousMediaItem()
            ACTION_NOTIF_SHUFFLE -> {
                player.shuffleModeEnabled = !player.shuffleModeEnabled
                refreshNotificationSafely()
            }
            ACTION_NOTIF_FAVORITE -> {
                val trackId = player.currentMediaItem?.mediaId?.toLongOrNull()
                if (trackId != null) {
                    serviceScope.launch {
                        val favs = app.musicRepository.favoriteIds.first()
                        app.musicRepository.toggleFavorite(trackId, trackId in favs)
                        refreshNotificationSafely()
                    }
                }
            }
            ACTION_NOTIF_BOOST -> {
                serviceScope.launch {
                    app.preferencesRepository.updateStudio { cur ->
                        val nextEnabled = !cur.volumeBoostEnabled
                        cur.copy(
                            volumeBoostEnabled = nextEnabled,
                            volumeBoostPercent = if (nextEnabled && cur.volumeBoostPercent <= 100) 180 else cur.volumeBoostPercent
                        )
                    }
                }
            }
            ACTION_NOTIF_CLOSE -> {
                player.pause()
                stopForeground(STOP_FOREGROUND_REMOVE)
                stopSelf()
            }
        }
        return super.onStartCommand(intent, flags, startId)
    }

    private fun applyVolumeBooster(sessionId: Int) {
        val app = application as? DarkPlayerApplication ?: return
        val studio = latestPrefs.studio
        app.volumeBoosterEngine.apply(
            playerSessionId = sessionId,
            enabled = studio.volumeBoostEnabled,
            boostPercent = studio.volumeBoostPercent,
            globalMode = studio.volumeBoostGlobalMode,
            softKneeLimiter = studio.volumeBoostSoftKneeLimiter,
            pureDirectBypass = latestPrefs.dsp.pureDirectBypass
        )
    }

    private fun refreshNotificationSafely() {
        val session = mediaSession ?: return
        runCatching { onUpdateNotification(session, false) }
    }

    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaSession? = mediaSession

    private fun refreshReplayGain() {
        val app = application as DarkPlayerApplication
        if (latestPrefs.dsp.pureDirectBypass) {
            app.dspAudioProcessor.setReplayGain(0f, peakLinear = 1.0f)
            return
        }
        val mode = latestPrefs.dsp.replayGainMode
        val extras = player.currentMediaItem?.mediaMetadata?.extras
        val rgDb = extras?.getFloat(EXTRA_REPLAY_GAIN_DB, 0f) ?: 0f
        val peakLinear = extras?.getFloat(EXTRA_REPLAY_GAIN_PEAK, 1.0f) ?: 1.0f
        val appliedDb = when (mode) {
            ReplayGainMode.OFF -> if (latestPrefs.smartVolume) -1.5f else 0f
            ReplayGainMode.TRACK, ReplayGainMode.ALBUM, ReplayGainMode.SMART -> {
                if (rgDb == 0f) 0f else rgDb + latestPrefs.dsp.replayGainPreampDb
            }
        }
        app.dspAudioProcessor.setReplayGain(appliedDb, peakLinear = peakLinear)
    }

    private fun resolveAutoEqForCurrentState() {
        val app = application as DarkPlayerApplication
        val trackId = player.currentMediaItem?.mediaId?.toLongOrNull()
        val track = trackId?.let { id -> app.musicRepository.getAllRawTracksIncludingDemo().firstOrNull { it.id == id } }
        val deviceName = app.audioRouteMonitor.currentRoute.value.name

        serviceScope.launch {
            val matched = app.musicRepository.resolveAutoPreset(track, deviceName)
            if (matched != null && matched.name != latestPrefs.dsp.activePresetName) {
                app.preferencesRepository.updateDsp { cur ->
                    cur.copy(
                        enabled = true,
                        eqMode = matched.mode,
                        activePresetName = matched.name,
                        bands10Db = matched.bands10Db,
                        bands31Db = matched.bands31Db,
                        parametricBands = matched.parametricBands,
                        preampDb = matched.preampDb,
                        bassDb = matched.bassDb,
                        trebleDb = matched.trebleDb,
                        stereoWidth = matched.stereoWidth,
                        balance = matched.balance,
                        monoDownmix = matched.monoDownmix
                    )
                }
            }
        }
    }

    private fun recordCurrentTrackIfNeeded() {
        val currentId = player.currentMediaItem?.mediaId?.toLongOrNull() ?: return
        if (currentId == lastRecordedTrackId) return
        lastRecordedTrackId = currentId
        val app = application as DarkPlayerApplication
        serviceScope.launch {
            val track = app.musicRepository.getAllRawTracksIncludingDemo().firstOrNull { it.id == currentId }
            if (track != null) app.musicRepository.recordTrackPlayed(track)
        }
    }

    private fun scheduleSleepTimer(durationMs: Long, endOfTrack: Boolean) {
        cancelSleepTimer()
        if (endOfTrack) {
            stopAfterCurrentTrack = true
            return
        }
        if (durationMs <= 0L) return
        val app = application as DarkPlayerApplication
        sleepJob = serviceScope.launch {
            val fadeMs = minOf(10_000L, durationMs / 3)
            val waitMs = (durationMs - fadeMs).coerceAtLeast(0L)
            delay(waitMs)
            val steps = 24
            val stepDelay = (fadeMs / steps).coerceAtLeast(40L)
            for (i in steps downTo 0) {
                val lin = i.toFloat() / steps
                val gain = if (latestPrefs.dsp.logarithmicFadeEnabled) lin * lin else lin
                app.dspAudioProcessor.setFadeGain(gain)
                delay(stepDelay)
            }
            player.pause()
            app.dspAudioProcessor.setFadeGain(1f)
        }
    }

    private fun cancelSleepTimer() {
        sleepJob?.cancel()
        sleepJob = null
        stopAfterCurrentTrack = false
        (application as DarkPlayerApplication).dspAudioProcessor.setFadeGain(1f)
    }

    private fun syncWidgetState() {
        val meta = player.currentMediaItem?.mediaMetadata
        val title = meta?.title?.toString().orEmpty().ifBlank { "DARK-PLAYER" }
        val artist = meta?.artist?.toString().orEmpty().ifBlank { "Tap to play local music" }
        val skin = latestPrefs.skin
        val artUri = meta?.artworkUri?.toString()
        val sig = "$title|$artist|${player.isPlaying}|$artUri|${skin.widgetTheme.name}|${skin.widgetAlpha}|${skin.widgetCornerRadiusDp}|${skin.widgetLayout.name}|${skin.widgetAccentHex}"
        // Prevent flooding widget broadcasts during unrelated EQ/Skin slider drags
        if (sig == lastWidgetSignature) return
        lastWidgetSignature = sig
        WidgetStateStore.save(
            context = this,
            title = title,
            artist = artist,
            isPlaying = player.isPlaying,
            artUri = artUri,
            themeName = skin.widgetTheme.name,
            alpha = skin.widgetAlpha,
            cornerRadiusDp = skin.widgetCornerRadiusDp,
            layoutName = skin.widgetLayout.name,
            accentHex = skin.widgetAccentHex
        )
        serviceScope.launch(Dispatchers.IO) {
            runCatching { DarkPlayerWidget().updateAll(this@DarkPlayerMediaService) }
        }
    }

    private fun registerHeadsetReceiver() {
        if (headsetReceiverRegistered) return
        val filter = IntentFilter().apply {
            addAction(BluetoothA2dp.ACTION_CONNECTION_STATE_CHANGED)
            addAction(BluetoothDevice.ACTION_ACL_DISCONNECTED)
            addAction(AudioManager.ACTION_HEADSET_PLUG)
        }
        runCatching {
            ContextCompat.registerReceiver(
                this,
                btReconnectReceiver,
                filter,
                ContextCompat.RECEIVER_NOT_EXPORTED
            )
            headsetReceiverRegistered = true
        }
    }

    private fun registerScreenOnReceiver() {
        if (screenOnReceiverRegistered) return
        val filter = IntentFilter(Intent.ACTION_SCREEN_ON)
        runCatching {
            ContextCompat.registerReceiver(
                this,
                screenOnReceiver,
                filter,
                ContextCompat.RECEIVER_NOT_EXPORTED
            )
            screenOnReceiverRegistered = true
        }
    }

    override fun onTrimMemory(level: Int) {
        super.onTrimMemory(level)
        (application as? DarkPlayerApplication)?.let { app ->
            app.playSessionTracker.flushNow(
                config = latestPrefs.wrapped,
                hiddenFolders = latestHiddenFolders,
                shortClipThresholdSec = latestPrefs.shortClipThresholdSeconds,
                ignoreShortClips = latestPrefs.ignoreShortClipsEnabled
            )
            app.onTrimMemory(level)
        }
    }

    override fun onDestroy() {
        cancelSleepTimer()
        (application as? DarkPlayerApplication)?.playSessionTracker?.flushNow(
            config = latestPrefs.wrapped,
            hiddenFolders = latestHiddenFolders,
            shortClipThresholdSec = latestPrefs.shortClipThresholdSeconds,
            ignoreShortClips = latestPrefs.ignoreShortClipsEnabled
        )
        if (headsetReceiverRegistered) {
            runCatching { unregisterReceiver(btReconnectReceiver) }
            headsetReceiverRegistered = false
        }
        if (screenOnReceiverRegistered) {
            runCatching { unregisterReceiver(screenOnReceiver) }
            screenOnReceiverRegistered = false
        }
        mediaSession?.run {
            this@DarkPlayerMediaService.player.removeListener(playerListener)
            this@DarkPlayerMediaService.player.removeAnalyticsListener(analyticsListener)
            this@DarkPlayerMediaService.player.release()
            release()
            mediaSession = null
        }
        (application as? DarkPlayerApplication)?.volumeBoosterEngine?.release()
        serviceScope.cancel()
        super.onDestroy()
    }

    companion object {
        const val ACTION_TOGGLE_FAVORITE = "com.aistudio.darkplayer.vxkmtp.TOGGLE_FAVORITE"
        const val ACTION_SET_SLEEP_TIMER = "com.aistudio.darkplayer.vxkmtp.SET_SLEEP_TIMER"
        const val ACTION_CANCEL_SLEEP_TIMER = "com.aistudio.darkplayer.vxkmtp.CANCEL_SLEEP_TIMER"
        const val ACTION_WIDGET_PLAY_PAUSE = "com.aistudio.darkplayer.vxkmtp.WIDGET_PLAY_PAUSE"
        const val ACTION_WIDGET_NEXT = "com.aistudio.darkplayer.vxkmtp.WIDGET_NEXT"
        const val ACTION_WIDGET_PREV = "com.aistudio.darkplayer.vxkmtp.WIDGET_PREV"
        const val ACTION_NOTIF_SHUFFLE = "com.aistudio.darkplayer.vxkmtp.NOTIF_SHUFFLE"
        const val ACTION_NOTIF_FAVORITE = "com.aistudio.darkplayer.vxkmtp.NOTIF_FAVORITE"
        const val ACTION_NOTIF_BOOST = "com.aistudio.darkplayer.vxkmtp.NOTIF_BOOST"
        const val ACTION_NOTIF_CLOSE = "com.aistudio.darkplayer.vxkmtp.NOTIF_CLOSE"
        const val EXTRA_DURATION_MS = "extra_duration_ms"
        const val EXTRA_END_OF_TRACK = "extra_end_of_track"
        const val EXTRA_REPLAY_GAIN_DB = "extra_replay_gain_db"
        const val EXTRA_REPLAY_GAIN_PEAK = "extra_replay_gain_peak"
    }
}
