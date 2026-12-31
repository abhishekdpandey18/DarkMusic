package com.example.domain.model

import androidx.compose.runtime.Immutable

enum class AlbumArtStyle(val label: String) {
    ROUNDED_SQUARE("Rounded Square"),
    EDGE_TO_EDGE("Edge-to-Edge"),
    CIRCULAR_VINYL("Circular Vinyl"),
    COMPACT("Compact")
}

enum class ArtTransitionStyle(val label: String) {
    CROSSFADE("Crossfade"),
    SLIDE("Slide"),
    SCALE("Scale"),
    CUBE_ROTATE("Cube Rotate"),
    NONE("None")
}

enum class BgImageScope(val label: String) {
    NOW_PLAYING_ONLY("Now Playing Only"),
    WHOLE_APP("Whole App")
}

enum class BgCropMode(val label: String) {
    FILL("Fill Screen"),
    FIT("Fit Center"),
    PAN_PARALLAX("Pan / Parallax"),
    TOP_ALIGNED("Top-Aligned"),
    TILE("Tile")
}

enum class SurfaceElevationStyle(val label: String) {
    FLAT_AMOLED("Flat AMOLED"),
    ELEVATED("Elevated One UI"),
    GLASS("Glassmorphism")
}

enum class AppFontFamily(val label: String) {
    ONE_UI_SANS("One UI Sans"),
    GEOMETRIC_MODERN("Geometric Modern"),
    MONOSPACE("Monospace"),
    CLASSIC_SERIF("Classic Serif")
}

enum class SystemBarTintMode(val label: String) {
    AUTO("Auto"),
    TRANSPARENT("Transparent"),
    SOLID("Solid")
}

enum class NowPlayingLayoutPreset(val label: String) {
    STANDARD("Standard One UI"),
    COMPACT("Compact"),
    EDGE_TO_EDGE("Edge-to-Edge"),
    SPLIT_LANDSCAPE("Split Landscape")
}

enum class VinylRpm(val label: String, val rotationMs: Int) {
    RPM_33("33⅓ RPM", 1800),
    RPM_45("45 RPM", 1333)
}

enum class SeekbarThumbStyle(val label: String) {
    HIDDEN("Hidden"),
    DOT("Dot"),
    VERTICAL_PILL("Vertical Pill"),
    GLOWING_RING("Glowing Ring")
}

enum class PlayButtonShape(val label: String) {
    CIRCLE("Circle"),
    SQUIRCLE("Squircle"),
    PILL("Pill"),
    OUTLINE_RING("Outline Ring")
}

enum class TitleMarqueeMode(val label: String) {
    ALWAYS("Always Scroll"),
    ON_PLAY("While Playing"),
    OFF("Static Ellipsis")
}

enum class KeepScreenOnMode(val label: String) {
    SYSTEM("System Default"),
    CHARGING("While Charging"),
    ALWAYS("Always On")
}

enum class MiniPlayerStyle(val label: String) {
    DOCKED_PILL("Docked Pill"),
    FULL_WIDTH("Full-Width"),
    FLOATING_GLASS("Floating Glass")
}

enum class MiniProgressPosition(val label: String) {
    TOP("Top Edge"),
    BOTTOM("Bottom Edge"),
    CIRCULAR_RING("Circular Ring"),
    HIDDEN("Hidden")
}

enum class NavLayoutMode(val label: String) {
    TOP_TABS("Top Scrollable Tabs"),
    BOTTOM_NAV("Bottom Icon Bar")
}

enum class HeaderCollapseMode(val label: String) {
    EXPANDABLE("Expandable One UI"),
    FIXED("Fixed Compact"),
    AUTO_HIDE("Auto-Hide on Scroll")
}

enum class StartupScreenOption(val label: String) {
    TRACKS("Tracks"),
    LAST_TAB("Last Tab"),
    PLAYLISTS("Playlists"),
    NOW_PLAYING("Now Playing")
}

enum class FastScrollStyle(val label: String) {
    BUBBLE("Letter Bubble"),
    LINE("Slim Line"),
    HIDDEN("Hidden")
}

enum class SearchBarPlacement(val label: String) {
    ICON("Top Bar Icon"),
    PERSISTENT("Persistent Bar"),
    PULL_DOWN("Pull-Down Hint")
}

enum class BackBehaviorOption(val label: String) {
    HOME_THEN_EXIT("Home Tab → Exit"),
    EXIT_DIRECT("Exit Immediately"),
    MINIMIZE("Minimize to Background")
}

enum class ThumbnailShape(val label: String) {
    ROUNDED("Rounded"),
    CIRCLE("Circle"),
    SHARP("Sharp")
}

enum class SubtitleFormatOption(val label: String) {
    ARTIST_ALBUM("Artist • Album"),
    ARTIST_ONLY("Artist"),
    ARTIST_YEAR("Artist • Year"),
    ARTIST_BITRATE("Artist • Format")
}

enum class TrackTapQueueRule(val label: String) {
    PLAY_ALL("Play All in List"),
    PLAY_SINGLE("Play Single Track"),
    ADD_NEXT("Insert Next"),
    APPEND("Append to Queue")
}

enum class ArtistPhotoResolution(val label: String, val maxPx: Int) {
    COMPACT("Compact (300px)", 300),
    BALANCED("Balanced (600px)", 600),
    HIGH("High (1000px)", 1000)
}

enum class MaterialYouSource(val label: String) {
    ALBUM_ART("Album Art"),
    WALLPAPER("Wallpaper")
}

enum class TextColorMode(val label: String) {
    AUTO("Auto (Smart Contrast)"),
    PURE_WHITE("Pure White"),
    SOFT_WHITE("Soft Off-White"),
    PURE_BLACK("Pure Black"),
    CHARCOAL("Charcoal"),
    CUSTOM_HEX("Custom HEX")
}

enum class SeekbarStyle(val label: String) {
    THIN_LINE("Thin Samsung Line"),
    THICK_ROUNDED("Thick Rounded Bar"),
    WAVEFORM("Audio Waveform"),
    SEGMENTED_BAR("Segmented Bar")
}

enum class IconStyleOption(val label: String) {
    CLASSIC_ONE_UI("One UI Rounded"),
    MINIMAL_OUTLINE("Minimal Outline"),
    BOLD_SOLID("Cyan Accent Filled")
}

enum class ListDensityOption(val label: String, val verticalPaddingDp: Int, val artSizeDp: Int) {
    COMPACT("Compact", 5, 44),
    NORMAL("Normal", 8, 52),
    SPACIOUS("Spacious", 13, 60)
}

enum class VisualizerMode(val label: String) {
    OFF("Off"),
    EDGE_GLOW("Edge Glow"),
    SPECTRUM_BARS("Frequency Bars"),
    CIRCULAR_WAVE("Circular Wave"),
    AMBIENT_PARTICLES("Ambient Particles"),
    MILKDROP_WAVE("Milkdrop Ambient"),
    BOTH("Edge + Bars")
}

enum class LyricsAlignment(val label: String) {
    LEFT("Left"),
    CENTER("Center"),
    RIGHT("Right")
}

enum class NotificationStyleOption(val label: String) {
    COMPACT("Compact"),
    RICH_SEEKBAR("Rich + Seekbar"),
    FAVORITE_FIRST("Favorite First")
}

enum class WidgetThemeOption(val label: String) {
    DARK("Dark Charcoal"),
    AMOLED("AMOLED Black"),
    LIGHT("Light")
}

enum class WidgetLayoutOption(val label: String) {
    COMPACT_ROW("Compact Row"),
    WIDE_CARD("Wide Card"),
    CLASSIC_STACK("Classic Stack")
}

enum class NowPlayingActionButton(val label: String) {
    FAVORITE("Favorite"),
    PLAYLIST("Add to Playlist"),
    VOLUME("Volume"),
    LYRICS("Lyrics"),
    EQ("Equalizer"),
    SLEEP("Sleep Timer"),
    SHARE("Share"),
    INFO("Track Info");

    companion object {
        val DEFAULT_ORDER: List<NowPlayingActionButton> = listOf(
            FAVORITE, PLAYLIST, VOLUME, LYRICS, EQ, SLEEP, SHARE, INFO
        )
        val DEFAULT_VISIBLE: Set<NowPlayingActionButton> = setOf(
            FAVORITE, PLAYLIST, VOLUME, LYRICS, INFO
        )

        fun parseOrder(raw: String?): List<NowPlayingActionButton> {
            if (raw.isNullOrBlank()) return DEFAULT_ORDER
            val parsed = raw.split(",").mapNotNull { t -> entries.firstOrNull { it.name == t.trim() } }.distinct()
            return if (parsed.isEmpty()) DEFAULT_ORDER else parsed + DEFAULT_ORDER.filterNot { it in parsed }
        }

        fun parseVisible(raw: String?): Set<NowPlayingActionButton> {
            if (raw.isNullOrBlank()) return DEFAULT_VISIBLE
            return raw.split(",").mapNotNull { t -> entries.firstOrNull { it.name == t.trim() } }.toSet()
        }
    }
}

enum class GestureTarget(val label: String) {
    ALBUM_ART("Album Art"),
    MINI_PLAYER("Mini Player")
}

enum class GestureTrigger(val label: String) {
    SWIPE_LEFT("Swipe Left"),
    SWIPE_RIGHT("Swipe Right"),
    SWIPE_UP("Swipe Up"),
    SWIPE_DOWN("Swipe Down"),
    DOUBLE_TAP("Double Tap"),
    LONG_PRESS("Long Press")
}

enum class GestureAction(val label: String) {
    NONE("None"),
    NEXT_TRACK("Next Track"),
    PREV_TRACK("Previous Track"),
    PLAY_PAUSE("Play / Pause"),
    SEEK_FORWARD_10("Seek +10s"),
    SEEK_BACK_10("Seek -10s"),
    SKIP_ALBUM("Next Album"),
    TOGGLE_LYRICS("Toggle Lyrics"),
    OPEN_QUEUE("Open Queue"),
    EXPAND_PLAYER("Open Now Playing"),
    COLLAPSE_PLAYER("Collapse Player"),
    TOGGLE_FAVORITE("Toggle Favorite"),
    VOLUME_UP("Volume Up"),
    VOLUME_DOWN("Volume Down")
}

enum class HeadsetClickAction(val label: String) {
    PLAY_PAUSE("Play / Pause"),
    NEXT_TRACK("Next Track"),
    PREV_TRACK("Previous Track"),
    TOGGLE_FAVORITE("Toggle Favorite"),
    SEEK_FORWARD_10("Seek +10s")
}

@Immutable
data class GestureMap(
    val artSwipeLeft: GestureAction = GestureAction.NEXT_TRACK,
    val artSwipeRight: GestureAction = GestureAction.PREV_TRACK,
    val artSwipeUp: GestureAction = GestureAction.OPEN_QUEUE,
    val artSwipeDown: GestureAction = GestureAction.COLLAPSE_PLAYER,
    val artDoubleTap: GestureAction = GestureAction.TOGGLE_LYRICS,
    val artLongPress: GestureAction = GestureAction.TOGGLE_FAVORITE,
    val miniSwipeLeft: GestureAction = GestureAction.NEXT_TRACK,
    val miniSwipeRight: GestureAction = GestureAction.PREV_TRACK,
    val miniSwipeUp: GestureAction = GestureAction.EXPAND_PLAYER,
    val miniSwipeDown: GestureAction = GestureAction.PLAY_PAUSE,
    val miniDoubleTap: GestureAction = GestureAction.PLAY_PAUSE,
    val miniLongPress: GestureAction = GestureAction.OPEN_QUEUE
)

@Immutable
data class SkinSlotInfo(
    val slot: Int,
    val name: String,
    val updatedAt: Long
)

@Immutable
data class SkinConfig(
    val cornerRadiusDp: Float = 24f,
    val densityScale: Float = 1.0f,
    val fontScale: Float = 1.0f,
    val customAccentHex: String = "",
    // Batch 1: Gallery Background, Blended Skin, Material You, Skin Slots
    val customBgUri: String = "",
    val customBgScope: BgImageScope = BgImageScope.NOW_PLAYING_ONLY,
    val bgBlurDp: Float = 12f,
    val bgOpacity: Float = 0.72f,
    val bgSaturation: Float = 1.0f,
    val bgDimness: Float = 0.45f,
    val bgCropMode: BgCropMode = BgCropMode.FILL,
    val blendedSkinMode: Boolean = false,
    val materialYouSource: MaterialYouSource = MaterialYouSource.ALBUM_ART,
    val activeSkinSlot: Int = 0,
    // Text & Readability (WCAG AA Smart Contrast default)
    val textColorMode: TextColorMode = TextColorMode.AUTO,
    val customPrimaryTextHex: String = "",
    val customSecondaryTextHex: String = "",
    val npScrimOpacity: Float = 0.48f,
    val highContrastTextBoost: Boolean = false,
    // Batch 2: Now Playing, Seekbar, Art Transition, Visualizer
    val albumArtStyle: AlbumArtStyle = AlbumArtStyle.ROUNDED_SQUARE,
    val artTransitionStyle: ArtTransitionStyle = ArtTransitionStyle.CROSSFADE,
    val proButtonsLayout: Boolean = false,
    val seekbarStyle: SeekbarStyle = SeekbarStyle.THIN_LINE, // Confirmed default
    val seekbarThicknessDp: Float = 6f,
    val seekbarCornerRadiusDp: Float = 8f,
    val iconStyle: IconStyleOption = IconStyleOption.CLASSIC_ONE_UI,
    val gridColumns: Int = 2,
    val listDensity: ListDensityOption = ListDensityOption.NORMAL,
    val showFormatBadge: Boolean = true,
    val showBitrateInList: Boolean = false,
    val showDurationInList: Boolean = true,
    val showYearInList: Boolean = false,
    val showPathInList: Boolean = false,
    val showSignalPathBadge: Boolean = true,
    val npButtonOrder: List<NowPlayingActionButton> = NowPlayingActionButton.DEFAULT_ORDER,
    val npVisibleButtons: Set<NowPlayingActionButton> = NowPlayingActionButton.DEFAULT_VISIBLE,
    val visualizerMode: VisualizerMode = VisualizerMode.OFF,
    val visualizerOpacity: Float = 0.55f,
    val visualizerFade: Float = 0.85f,
    val hiddenTabs: Set<LibraryTab> = LibraryTab.DEFAULT_HIDDEN,
    // Batch 4: Folder Hierarchy, Lock Screen Card, Volume Key Skip, Notification & Widget
    val folderHierarchyMode: Boolean = false,
    val lockScreenCardEnabled: Boolean = false,
    val lockScreenBlur: Boolean = true,
    val volumeKeyLongPressSkip: Boolean = false,
    val notificationStyle: NotificationStyleOption = NotificationStyleOption.RICH_SEEKBAR,
    val notifShowFavorite: Boolean = true,
    val notifShowSeekbar: Boolean = true,
    // Lyrics
    val lyricsFontSizeSp: Float = 19f,
    val lyricsAlignment: LyricsAlignment = LyricsAlignment.CENTER,
    val lyricsOffsetMs: Int = 0,
    // Widgets
    val widgetTheme: WidgetThemeOption = WidgetThemeOption.DARK,
    val widgetLayout: WidgetLayoutOption = WidgetLayoutOption.WIDE_CARD,
    val widgetAlpha: Float = 0.96f,
    val widgetCornerRadiusDp: Float = 24f,
    val widgetAccentHex: String = "",
    // Batch 5: Auto Artwork Fetcher
    val autoDownloadArtwork: Boolean = false,
    val artworkWifiOnly: Boolean = true,
    // Menu 1 extras (Features 6, 11, 13, 15)
    val bgContrast: Float = 1.0f,
    val surfaceElevationStyle: SurfaceElevationStyle = SurfaceElevationStyle.ELEVATED,
    val appFontFamily: AppFontFamily = AppFontFamily.ONE_UI_SANS,
    val systemBarTintMode: SystemBarTintMode = SystemBarTintMode.AUTO,
    // Menu 2 extras (Features 17, 19, 20, 23, 24, 25, 27, 28, 32)
    val npLayoutPreset: NowPlayingLayoutPreset = NowPlayingLayoutPreset.STANDARD,
    val vinylRpm: VinylRpm = VinylRpm.RPM_33,
    val vinylPauseDeceleration: Boolean = true,
    val artShadowGlow: Float = 0.45f,
    val waveformSmoothing: Float = 0.6f,
    val waveformDetail: Int = 56,
    val waveformPlayedAccent: Boolean = true,
    val seekbarThumbStyle: SeekbarThumbStyle = SeekbarThumbStyle.DOT,
    val playButtonShape: PlayButtonShape = PlayButtonShape.CIRCLE,
    val playButtonScale: Float = 1.0f,
    val showSampleRateBadge: Boolean = true,
    val showBitDepthBadge: Boolean = true,
    val showTrackNumberBadge: Boolean = false,
    val titleMarqueeMode: TitleMarqueeMode = TitleMarqueeMode.ON_PLAY,
    val keepScreenOnMode: KeepScreenOnMode = KeepScreenOnMode.SYSTEM,
    // Menu 3 extras (Features 33–44)
    val miniPlayerStyle: MiniPlayerStyle = MiniPlayerStyle.DOCKED_PILL,
    val miniPlayerBottomMarginDp: Float = 8f,
    val miniProgressPosition: MiniProgressPosition = MiniProgressPosition.TOP,
    val miniShowFavorite: Boolean = false,
    val miniShowPrev: Boolean = true,
    val miniShowNext: Boolean = true,
    val navLayoutMode: NavLayoutMode = NavLayoutMode.TOP_TABS,
    val headerCollapseMode: HeaderCollapseMode = HeaderCollapseMode.EXPANDABLE,
    val startupScreen: StartupScreenOption = StartupScreenOption.TRACKS,
    val lastActiveTab: LibraryTab = LibraryTab.TRACKS,
    val fastScrollStyle: FastScrollStyle = FastScrollStyle.BUBBLE,
    val searchBarPlacement: SearchBarPlacement = SearchBarPlacement.ICON,
    val backBehavior: BackBehaviorOption = BackBehaviorOption.HOME_THEN_EXIT,
    // Menu 4 extras (Features 45–57)
    val albumGridColumns: Int = 2,
    val artistGridColumns: Int = 2,
    val genreGridColumns: Int = 2,
    val folderGridColumns: Int = 2,
    val thumbnailShape: ThumbnailShape = ThumbnailShape.ROUNDED,
    val subtitleFormat: SubtitleFormatOption = SubtitleFormatOption.ARTIST_ALBUM,
    val minFileSizeKb: Int = 0,
    val ignoreArticlePrefixes: Boolean = true,
    val multiArtistDelimiters: String = ",;/&",
    val smartPlaylistLimit: Int = 50,
    val smartIncludeNeverPlayed: Boolean = true,
    val trackTapQueueRule: TrackTapQueueRule = TrackTapQueueRule.PLAY_ALL,
    // Menu 6 extras (Features 76, 77, 80, 81, 83, 84)
    val swipeThresholdDp: Float = 64f,
    val shakePocketGuard: Boolean = true,
    val btReconnectDelaySec: Int = 1,
    val notifWavySeekbar: Boolean = true,
    val notifShowPrevNext: Boolean = true,
    val autoLaunchDrivingOnCarBt: Boolean = false,
    val sleepFadeOutSec: Int = 15,
    val sleepShakeToExtend: Boolean = false,
    // Menu 7 extras (Features 86, 87, 91)
    val lyricsLineSpacing: Float = 1.35f,
    val lyricsInactiveDimness: Float = 0.72f,
    val artistPhotoFetchEnabled: Boolean = false,
    val artistPhotoResolution: ArtistPhotoResolution = ArtistPhotoResolution.BALANCED,
    // Menu 8 extras (Feature 96)
    val folderWatchdogEnabled: Boolean = true
)
