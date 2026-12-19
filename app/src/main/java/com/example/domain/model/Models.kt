package com.example.domain.model

import android.net.Uri
import androidx.compose.runtime.Immutable

@Immutable
data class Track(
    val id: Long,
    val contentUri: Uri,
    val title: String,
    val artist: String,
    val album: String,
    val albumId: Long,
    val albumArtUri: Uri?,
    val genre: String,
    val folderPath: String,
    val folderName: String,
    val filePath: String,
    val durationMs: Long,
    val dateAddedSec: Long,
    val dateModifiedSec: Long = 0L,
    val year: Int,
    val sizeBytes: Long,
    val mimeType: String,
    val bitrateKbps: Int = 0,
    val sampleRateHz: Int = 0,
    val bitDepth: Int = 16,
    val replayGainDb: Float = 0f,
    val isFavorite: Boolean = false,
    val playCount: Int = 0,
    val lastPlayedAt: Long = 0L,
    val bpm: Int = 0,
    val discNumber: Int = 1,
    val isDemo: Boolean = false
) {
    val formatBadge: String
        get() {
            val ext = filePath.substringAfterLast('.', "").uppercase()
            return when {
                ext in setOf("FLAC", "WAV", "MP3", "M4A", "AAC", "OGG", "OPUS", "ALAC") -> ext
                mimeType.contains("flac", ignoreCase = true) -> "FLAC"
                mimeType.contains("wav", ignoreCase = true) -> "WAV"
                mimeType.contains("ogg", ignoreCase = true) -> "OGG"
                mimeType.contains("mp4", ignoreCase = true) || mimeType.contains("m4a", ignoreCase = true) -> "M4A"
                mimeType.contains("aac", ignoreCase = true) -> "AAC"
                mimeType.contains("mpeg", ignoreCase = true) -> "MP3"
                else -> "AUDIO"
            }
        }

    val sortLetter: String
        get() {
            val first = title.trim().firstOrNull()?.uppercaseChar() ?: '#'
            return if (first in 'A'..'Z') first.toString() else "#"
        }
}

@Immutable
data class AlbumGroup(
    val id: Long,
    val title: String,
    val artist: String,
    val albumArtUri: Uri?,
    val year: Int,
    val tracks: List<Track>
)

@Immutable
data class ArtistGroup(
    val name: String,
    val albumCount: Int,
    val trackCount: Int,
    val albumArtUri: Uri?,
    val tracks: List<Track>
)

@Immutable
data class GenreGroup(
    val name: String,
    val tracks: List<Track>
)

@Immutable
data class FolderGroup(
    val path: String,
    val name: String,
    val isHidden: Boolean,
    val tracks: List<Track>
)

@Immutable
data class UserPlaylist(
    val id: Long,
    val name: String,
    val createdAt: Long,
    val trackIds: List<Long>,
    val isSmart: Boolean = false,
    val smartKey: String? = null
)

@Immutable
data class LyricWord(
    val text: String,
    val startMs: Long,
    val endMs: Long
)

@Immutable
data class LyricLine(
    val timeMs: Long,
    val text: String,
    val words: List<LyricWord> = emptyList(),
    val translation: String = "",
    val energy: Float = 0.5f
)

enum class LibraryTab(val label: String) {
    FAVORITES("Favorites"),
    PLAYLISTS("Playlists"),
    TRACKS("Tracks"),
    ALBUMS("Albums"),
    ARTISTS("Artists"),
    GENRES("Genres"),
    FOLDERS("Folders"),
    COMPOSERS("Composers");

    companion object {
        val DEFAULT_ORDER: List<LibraryTab> = listOf(
            FAVORITES, PLAYLISTS, TRACKS, ALBUMS, ARTISTS, GENRES, FOLDERS, COMPOSERS
        )

        val DEFAULT_HIDDEN: Set<LibraryTab> = setOf(COMPOSERS)

        fun fromStorageString(raw: String?): List<LibraryTab> {
            if (raw.isNullOrBlank()) return DEFAULT_ORDER
            val parsed = raw.split(",")
                .mapNotNull { token -> entries.firstOrNull { it.name == token.trim() } }
                .distinct()
            return if (parsed.isEmpty()) DEFAULT_ORDER else parsed + DEFAULT_ORDER.filterNot { it in parsed }
        }
    }
}

enum class TrackSortOption(val label: String) {
    NAME("Name"),
    ARTIST("Artist"),
    DATE_ADDED("Date added"),
    RELEASE_DATE("Release date")
}

enum class ThemeModeOption(val label: String) {
    CHARCOAL("One UI Charcoal"),
    AMOLED("AMOLED Pitch Black"),
    LIGHT("Light"),
    SYSTEM("System")
}

enum class AccentOption(val label: String) {
    VIBRANT_BLUE("Samsung Blue"),
    PURPLE("Electric Purple"),
    EMERALD("Emerald"),
    CRIMSON("Crimson"),
    DYNAMIC("Dynamic / Album Art")
}

enum class NowPlayingBgStyle(val label: String) {
    BLURRED_ART("Blurred Album Art"),
    ANIMATED_GRADIENT("Animated Gradient"),
    SOLID_DARK("Solid Dark")
}

enum class EqPreset(val label: String, val bandsDb: List<Int>) {
    NORMAL("Normal", listOf(0, 0, 0, 0, 0)),
    POP("Pop", listOf(-1, 2, 4, 2, -1)),
    CLASSIC("Classic", listOf(4, 3, 0, 2, 4)),
    ROCK("Rock", listOf(5, 3, -1, 3, 5)),
    JAZZ("Jazz", listOf(3, 1, -1, 2, 4)),
    CUSTOM("Custom", listOf(0, 0, 0, 0, 0))
}

enum class RepeatModeOption(val label: String) {
    OFF("Off"),
    ALL("All"),
    ONE("One")
}

@Immutable
data class ListeningStats(
    val totalMinutesThisMonth: Long = 0L,
    val totalTracksPlayedThisMonth: Int = 0,
    val topArtists: List<Pair<String, Int>> = emptyList(),
    val topTracks: List<Pair<Track, Int>> = emptyList(),
    val streakDays: Int = 0
)

@Immutable
data class AppPreferences(
    // Confirmed defaults: One UI Charcoal + Vibrant Blue, Tracks startup tab
    val themeMode: ThemeModeOption = ThemeModeOption.CHARCOAL,
    val accentOption: AccentOption = AccentOption.VIBRANT_BLUE,
    val nowPlayingBgStyle: NowPlayingBgStyle = NowPlayingBgStyle.BLURRED_ART,
    val tabOrder: List<LibraryTab> = LibraryTab.DEFAULT_ORDER,
    val trackSortOption: TrackSortOption = TrackSortOption.DATE_ADDED,
    val trackSortAscending: Boolean = false,
    // Device RAM Profile & Lightweight Mode
    val ramTier: DeviceRamTier = DeviceRamTier.MID_4_6_GB,
    val hasCompletedRamSetup: Boolean = false,
    val lightweightMode: Boolean = false,
    // Poweramp-grade DSP config (default: 10-band Graphic EQ, off until toggled)
    val dsp: DspConfig = DspConfig(),
    val skipSilence: Boolean = false,
    val smartVolume: Boolean = false,
    // Live Skin & Look-and-Feel config (default: pure Samsung Music One UI)
    val skin: SkinConfig = SkinConfig(),
    // Gestures & Headset/BT Automation
    val gestures: GestureMap = GestureMap(),
    val ignoreShortClipsEnabled: Boolean = false,
    val shortClipThresholdSeconds: Int = 30,
    val autoPauseOnDisconnect: Boolean = true,
    val autoResumeOnReconnect: Boolean = false,
    val shakeToSkipEnabled: Boolean = false,
    val shakeSensitivity: Float = 2.4f, // Lower = more sensitive (1.6f..4.0f)
    val headsetSingleClick: HeadsetClickAction = HeadsetClickAction.PLAY_PAUSE,
    val headsetDoubleClick: HeadsetClickAction = HeadsetClickAction.NEXT_TRACK,
    val headsetTripleClick: HeadsetClickAction = HeadsetClickAction.PREV_TRACK,
    val drivingModeEnabled: Boolean = false,
    val wrapped: WrappedConfig = WrappedConfig(),
    val studio: StudioConfig = StudioConfig()
) {
    // Compatibility convenience properties for existing call sites
    val edgeLightingEnabled: Boolean get() = skin.visualizerMode == VisualizerMode.EDGE_GLOW || skin.visualizerMode == VisualizerMode.BOTH
    val eqEnabled: Boolean get() = dsp.enabled
    val playbackSpeed: Float get() = dsp.playbackSpeed
    val crossfadeSeconds: Int get() = dsp.crossfadeSeconds
    val replayGainEnabled: Boolean get() = dsp.replayGainMode != ReplayGainMode.OFF
}
