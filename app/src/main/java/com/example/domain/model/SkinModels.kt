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
    SCALE("Scale")
}

enum class BgImageScope(val label: String) {
    NOW_PLAYING_ONLY("Now Playing Only"),
    WHOLE_APP("Whole App")
}

enum class BgCropMode(val label: String) {
    FILL("Fill"),
    FIT("Fit"),
    TILE("Tile")
}

enum class MaterialYouSource(val label: String) {
    ALBUM_ART("Album Art"),
    WALLPAPER("Wallpaper")
}

enum class SeekbarStyle(val label: String) {
    THIN_LINE("Thin Samsung Line"),
    THICK_ROUNDED("Thick Rounded Bar"),
    WAVEFORM("Audio Waveform")
}

enum class IconStyleOption(val label: String) {
    CLASSIC_ONE_UI("Classic One UI"),
    MINIMAL_OUTLINE("Minimal Outline"),
    BOLD_SOLID("Bold Solid")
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
    val hiddenTabs: Set<LibraryTab> = emptySet(),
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
    val artworkWifiOnly: Boolean = true
)
