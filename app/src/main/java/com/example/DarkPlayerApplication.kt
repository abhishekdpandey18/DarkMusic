package com.example

import android.app.Application
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.ComponentCallbacks2
import android.graphics.Bitmap
import android.os.Build
import coil.ImageLoader
import coil.ImageLoaderFactory
import coil.disk.DiskCache
import coil.imageLoader
import coil.memory.MemoryCache
import com.example.audio.AudioRouteMonitor
import com.example.audio.PowerampDspAudioProcessor
import com.example.audio.UsbDacMonitor
import com.example.audio.VolumeBoosterEngine
import com.example.audio.WaveformDecoder
import com.example.data.backup.BackupRestoreManager
import com.example.data.local.DarkPlayerDatabase
import com.example.data.local.PreferencesRepository
import com.example.data.media.DemoMusicCatalog
import com.example.data.media.LyricsParser
import com.example.data.media.MediaStoreScanner
import com.example.data.media.PlaySessionTracker
import com.example.data.media.SafAudioScanner
import com.example.data.repository.MusicRepository
import com.example.data.repository.WrappedRepository
import com.example.domain.model.DeviceRamTier
import com.example.domain.model.detectHardwareRamInfo
import com.example.ui.util.AlbumPaletteCache
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob

@androidx.annotation.OptIn(androidx.media3.common.util.UnstableApi::class)
class DarkPlayerApplication : Application(), ImageLoaderFactory {

    val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    lateinit var database: DarkPlayerDatabase
        private set
    lateinit var preferencesRepository: PreferencesRepository
        private set
    lateinit var musicRepository: MusicRepository
        private set
    lateinit var wrappedRepository: WrappedRepository
        private set
    lateinit var playSessionTracker: PlaySessionTracker
        private set
    lateinit var backupRestoreManager: BackupRestoreManager
        private set
    lateinit var dspAudioProcessor: PowerampDspAudioProcessor
        private set
    lateinit var audioRouteMonitor: AudioRouteMonitor
        private set
    lateinit var usbDacMonitor: UsbDacMonitor
        private set
    lateinit var waveformDecoder: WaveformDecoder
        private set
    lateinit var volumeBoosterEngine: VolumeBoosterEngine
        private set

    @Volatile
    var activeRamTier: DeviceRamTier = DeviceRamTier.MID_4_6_GB
        private set

    override fun onCreate() {
        super.onCreate()
        val hw = detectHardwareRamInfo(this)
        activeRamTier = hw.recommendedTier

        database = DarkPlayerDatabase.getInstance(this)
        preferencesRepository = PreferencesRepository(this)
        musicRepository = MusicRepository(
            dao = database.dao(),
            scanner = MediaStoreScanner(this),
            safScanner = SafAudioScanner(this),
            lyricsParser = LyricsParser(this),
            demoTracks = DemoMusicCatalog.buildDemoTracks(this)
        )
        wrappedRepository = WrappedRepository(database.dao())
        playSessionTracker = PlaySessionTracker(database.dao(), appScope)
        backupRestoreManager = BackupRestoreManager(this, database.dao(), preferencesRepository)
        dspAudioProcessor = PowerampDspAudioProcessor()
        audioRouteMonitor = AudioRouteMonitor(this).also { it.start() }
        usbDacMonitor = UsbDacMonitor(this).also { it.start() }
        waveformDecoder = WaveformDecoder(this)
        volumeBoosterEngine = VolumeBoosterEngine()

        applyRamTierBudgets(hw.recommendedTier)
        createNotificationChannel()
    }

    override fun newImageLoader(): ImageLoader {
        val hw = detectHardwareRamInfo(this)
        val tier = hw.recommendedTier
        return ImageLoader.Builder(this)
            .memoryCache {
                MemoryCache.Builder(this)
                    .maxSizePercent(tier.coilMemoryPercent)
                    .strongReferencesEnabled(true)
                    .build()
            }
            .diskCache {
                DiskCache.Builder()
                    .directory(cacheDir.resolve("album_art_cache"))
                    .maxSizeBytes(tier.coilDiskCacheMb * 1024L * 1024L)
                    .build()
            }
            .bitmapConfig(Bitmap.Config.RGB_565)
            .crossfade(if (tier.defaultLightweight) 0 else 160)
            .respectCacheHeaders(false)
            .allowRgb565(true)
            .build()
    }

    fun applyRamTierBudgets(tier: DeviceRamTier) {
        activeRamTier = tier
        waveformDecoder.setMaxEntries(tier.waveformLruMax)
        AlbumPaletteCache.setMaxEntries(tier.paletteLruMax)
        dspAudioProcessor.setVisualizerIntervalSamples(tier.vizIntervalSamples)
    }

    fun clearNonEssentialCaches(clearDiskArt: Boolean = true) {
        waveformDecoder.clearCache()
        AlbumPaletteCache.clear()
        runCatching { imageLoader.memoryCache?.clear() }
        if (clearDiskArt) {
            runCatching { imageLoader.diskCache?.clear() }
        }
    }

    @Suppress("DEPRECATION")
    override fun onTrimMemory(level: Int) {
        super.onTrimMemory(level)
        when {
            level >= ComponentCallbacks2.TRIM_MEMORY_RUNNING_CRITICAL ||
                level >= ComponentCallbacks2.TRIM_MEMORY_BACKGROUND -> {
                clearNonEssentialCaches(clearDiskArt = false)
            }
            level >= ComponentCallbacks2.TRIM_MEMORY_RUNNING_LOW ||
                level == ComponentCallbacks2.TRIM_MEMORY_UI_HIDDEN -> {
                waveformDecoder.clearCache()
                runCatching { imageLoader.memoryCache?.trimMemory(level) }
            }
        }
    }

    override fun onLowMemory() {
        super.onLowMemory()
        clearNonEssentialCaches(clearDiskArt = false)
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = getSystemService(NotificationManager::class.java)
            val channel = NotificationChannel(
                PLAYBACK_CHANNEL_ID,
                getString(R.string.notification_channel_name),
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = getString(R.string.notification_channel_description)
                setShowBadge(false)
            }
            manager?.createNotificationChannel(channel)
        }
    }

    companion object {
        const val PLAYBACK_CHANNEL_ID = "dark_player_playback"
    }
}
