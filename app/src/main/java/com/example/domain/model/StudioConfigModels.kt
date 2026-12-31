package com.example.domain.model

import androidx.compose.runtime.Immutable

// --- Batch 1: Psychoacoustic & Ambient DSP ---
enum class AmbientSoundType(val label: String) {
    OFF("Off"),
    RAIN("Soft Rain"),
    FIREPLACE("Fireplace"),
    CAFE("Café Murmur"),
    VINYL_DUST("Vinyl Dust"),
    BROWN_NOISE("Brown Noise")
}

enum class VocalProcessMode(val label: String) {
    NORMAL("Normal"),
    KARAOKE_REDUCE("Karaoke Reduce"),
    VOCAL_BOOST("Vocal Boost")
}

enum class CrossfadeCurve(val label: String) {
    LINEAR("Linear"),
    EQUAL_POWER("Equal-Power (S-Curve)"),
    EXPONENTIAL("Exponential")
}

// --- Batch 2: Tactile Skins, Visuals & Accessibility ---
enum class PhysicalDeckSkin(val label: String) {
    NONE("Standard One UI"),
    CASSETTE("Retro Cassette"),
    WALKMAN("Walkman Deck"),
    CD_JEWEL("CD Jewel-Case")
}

enum class ColorBlindPalette(val label: String) {
    OFF("Standard"),
    PROTANOPIA("Protanopia Safe"),
    DEUTERANOPIA("Deuteranopia Safe"),
    TRITANOPIA("Tritanopia Safe")
}

// --- Batch 3: Queue & Rituals ---
enum class ShuffleAlgorithm(val label: String) {
    PURE_RANDOM("Pure Random"),
    ANTI_REPEAT("Smart Anti-Repeat"),
    WEIGHTED_RATING("Weighted by Rating")
}

// --- Batch 5: Micro-Controls ---
enum class TabDisplayMode(val label: String) {
    TEXT_ONLY("Text Only"),
    ICON_ONLY("Icons Only"),
    ICON_AND_TEXT("Icons + Text")
}

enum class ButtonGlowStyle(val label: String) {
    ONE_UI_RIPPLE("One UI Ripple"),
    NEON_GLOW("Neon Edge Glow"),
    CRISP_SNAP("Crisp Snap")
}

enum class NowPlayingIndicatorStyle(val label: String) {
    EQ_BARS("EQ Bars"),
    PULSING_DOT("Pulsing Dot"),
    VINYL_SPIN("Vinyl Spin"),
    ACCENT_BAR("Accent Bar")
}

enum class ScrollerHandedness(val label: String) {
    RIGHT("Right-Handed"),
    LEFT("Left-Handed")
}

enum class AudioFocusBehavior(val label: String) {
    DUCK("Duck Volume"),
    PAUSE("Pause Briefly"),
    IGNORE("Play Over Pings")
}

enum class ActiveProfileMode(val label: String) {
    PERSONAL("Personal"),
    WORKOUT("Workout"),
    CAR("Car / Commute"),
    GUEST("Guest Mode")
}

enum class NpElementSlot(val label: String) {
    ARTWORK("Cover Art"),
    TITLE_META("Title & Artist"),
    SEEKBAR("Seekbar"),
    CONTROLS("Playback Controls"),
    ACTIONS("Action Bar");

    companion object {
        val DEFAULT_ORDER: List<NpElementSlot> = entries.toList()
        fun parseOrder(raw: String?): List<NpElementSlot> {
            if (raw.isNullOrBlank()) return DEFAULT_ORDER
            val parsed = raw.split(",").mapNotNull { t -> entries.firstOrNull { it.name == t.trim() } }.distinct()
            return if (parsed.isEmpty()) DEFAULT_ORDER else parsed + DEFAULT_ORDER.filterNot { it in parsed }
        }
    }
}

enum class ExtendedSortOption(val label: String) {
    DEFAULT("Use Library Sort"),
    BPM("BPM"),
    BITRATE("Bitrate"),
    SAMPLE_RATE("Sample Rate"),
    FILE_SIZE("File Size"),
    LAST_PLAYED("Last Played")
}

@Immutable
data class SmartPlaylistRule(
    val id: Long = System.currentTimeMillis(),
    val name: String = "Hi-Res Favorites",
    val genreContains: String = "",
    val minPlayCount: Int = 0,
    val minRatingHalfStars: Int = 0,
    val losslessOnly: Boolean = false,
    val addedWithinDays: Int = 0
)

@Immutable
data class SettingsHistoryEntry(
    val timestampMs: Long,
    val summary: String,
    val previousJson: String
)

/**
 * Unified, compact configuration powering the 100-feature Studio upgrade across
 * all 8 One UI Settings menus. Every option defaults safely to keep the Samsung One UI
 * core look clean and low-RAM friendly out of the box.
 */
@Immutable
data class StudioConfig(
    // Demo pack toggle (always on initially so testing works immediately)
    val showDemoTracks: Boolean = true,

    // 1. Tactile Haptics & Physical Feel (1–12)
    val vinylNeedleDropEnabled: Boolean = false,
    val microHapticScrubberEnabled: Boolean = true,
    val rotaryDetentSnapEnabled: Boolean = true,
    val vinylInertiaScratchEnabled: Boolean = true,
    val beatPulseHapticsEnabled: Boolean = false,
    val parallaxTiltEnabled: Boolean = false,
    val springVelocityPhysics: Boolean = true,
    val physicalDeckSkin: PhysicalDeckSkin = PhysicalDeckSkin.NONE,
    val lyricCardFlipEnabled: Boolean = true,
    val edgePullQuickScrubEnabled: Boolean = false,
    val twoFingerVolumeBrightnessEnabled: Boolean = false,
    val pocketGuardShieldEnabled: Boolean = false,

    // 3. Visual Immersion, Lyrics & Storytelling (26–39)
    val enhancedKaraokeLrcEnabled: Boolean = true,
    val dualLanguageLyricsEnabled: Boolean = true,
    val kineticTypographyMode: Boolean = false,
    val meshGradientDriftEnabled: Boolean = true,
    val sunsetColorTempShiftEnabled: Boolean = false,
    val oledPixelShiftGuardEnabled: Boolean = false,
    val animatedLoopBgUri: String = "",
    val collageCoversEnabled: Boolean = true,
    val cameraCutoutRingEnabled: Boolean = false,
    val colorBlindPalette: ColorBlindPalette = ColorBlindPalette.OFF,

    // 4. Active Queue, DJ & Listening Rituals (40–52)
    val splitSwipeQueueEnabled: Boolean = true,
    val autoSkipLowRatedEnabled: Boolean = false,
    val pinnedMixKeys: List<String> = listOf("smart_recent", "smart_most", "favorites"),
    val pomodoroWorkMin: Int = 25,
    val pomodoroBreakMin: Int = 5,
    val alarmEnabled: Boolean = false,
    val alarmHour: Int = 7,
    val alarmMinute: Int = 30,

    // 5. Library Intelligence, Tagging & File Mastery (53–66)
    val multiDiscGroupingEnabled: Boolean = true,
    val extendedSortOption: ExtendedSortOption = ExtendedSortOption.DEFAULT,
    val autoBackupPlaylistsUri: String = "",
    val autoBackupPlaylistsEnabled: Boolean = false,
    val hiResOnlyFilter: Boolean = false,

    // 6. Context-Aware Automation & Ecosystem (67–80)
    val autoPlayOnCarBtEnabled: Boolean = false,
    val nightProfileAfter11PmEnabled: Boolean = false,
    val audioFocusBehavior: AudioFocusBehavior = AudioFocusBehavior.DUCK,
    val batterySaverAdaptEnabled: Boolean = true,
    val headphonePluginToastEnabled: Boolean = true,
    val activeProfile: ActiveProfileMode = ActiveProfileMode.PERSONAL,

    // 7. Ultra-Deep Personalization & Micro-Controls (81–100)
    val tabDisplayMode: TabDisplayMode = TabDisplayMode.TEXT_ONLY,
    val customTabLabels: Map<String, String> = emptyMap(),
    val npElementOrder: List<NpElementSlot> = NpElementSlot.DEFAULT_ORDER,
    val showRemainingTime: Boolean = false,
    val showChapterMarkersOnSeekbar: Boolean = true,
    val buttonGlowStyle: ButtonGlowStyle = ButtonGlowStyle.ONE_UI_RIPPLE,
    val npIndicatorStyle: NowPlayingIndicatorStyle = NowPlayingIndicatorStyle.EQ_BARS,
    val scrollerHandedness: ScrollerHandedness = ScrollerHandedness.RIGHT,
    val oneHandedPullDownEnabled: Boolean = true,
    val seekStepSeconds: Int = 10,
    val prevRestartThresholdSec: Int = 3,
    val shuffleAlgorithm: ShuffleAlgorithm = ShuffleAlgorithm.ANTI_REPEAT,
    val albumShuffleEnabled: Boolean = false,
    val folderContinuousPlayEnabled: Boolean = false,
    val onlineLyricsFallbackEnabled: Boolean = false,
    val themeUiClickSoundsEnabled: Boolean = false,
    val guidedTourCompleted: Boolean = false,

    // 8. Interactive Cover Art Double-Tap Gestures
    val doubleTapSeekEnabled: Boolean = true,
    val doubleTapSeekSeconds: Int = 10,
    val doubleTapLeftAction: CoverDoubleTapAction = CoverDoubleTapAction.SEEK_BACKWARD,
    val doubleTapRightAction: CoverDoubleTapAction = CoverDoubleTapAction.SEEK_FORWARD,

    // 9. Samsung One UI Launcher Icon Switcher
    val launcherIconStyle: LauncherIconStyle = LauncherIconStyle.ONE_UI_DARK,

    // 10. Distortion-Free Volume Booster (100%–500%) & Global Audio Service
    val volumeBoostEnabled: Boolean = false,
    val volumeBoostPercent: Int = 100,
    val volumeBoostPreset: VolumeBoostPreset = VolumeBoostPreset.NORMAL,
    val volumeBoostGlobalMode: Boolean = false,
    val volumeBoostSoftKneeLimiter: Boolean = true,

    // 11. Orientation Lock, Transitions & Split-Screen Landscape Now Playing
    val rotationLockMode: RotationLockMode = RotationLockMode.AUTO,
    val rotationTransitionStyle: RotationTransitionStyle = RotationTransitionStyle.MORPH_SLIDE,
    val landscapeSwapPanes: Boolean = false,
    val landscapeSplitRatio: LandscapeSplitRatio = LandscapeSplitRatio.SPLIT_50_50,
    val landscapeShowLyricsTab: Boolean = true,
    val landscapeShowQueueTab: Boolean = true,
    // 11b. Horizontal Library Split & Player Preview Customization
    val landscapeSplitEnabled: Boolean = true,
    val landscapeLibrarySplitRatio: LandscapeLibrarySplitRatio = LandscapeLibrarySplitRatio.SPLIT_60_40,
    val landscapeSwapLibraryPreview: Boolean = false,
    val landscapeShowPreviewCard: Boolean = true,
    val landscapeTabBarStyle: LandscapeTabBarStyle = LandscapeTabBarStyle.PILL_CHIPS,
    val landscapeCompactHeader: Boolean = false,
    val landscapeShowTextBannerShortcut: Boolean = true,
    val landscapeImmersiveHideBars: Boolean = false,
    val landscapePreviewDensity: LandscapePreviewDensity = LandscapePreviewDensity.COMFORTABLE,
    val landscapePreviewArtworkScale: Float = 1.0f,
    val landscapePreviewAmbientTint: Boolean = true,
    val landscapePreviewShowVisualizer: Boolean = true,
    val landscapePreviewShowSeekbar: Boolean = true,
    val landscapePreviewShowShuffleRepeat: Boolean = true,
    val landscapePreviewShowBoostPill: Boolean = true,
    val landscapeExpandAnimation: LandscapePlayerExpandAnim = LandscapePlayerExpandAnim.ZOOM_FROM_PREVIEW,
    val landscapeBgDepthParallax: Boolean = true,
    val landscapeLyricsSplitRatio: LandscapeSplitRatio = LandscapeSplitRatio.SPLIT_40_60,

    // 12. Ultimate Customizable Notification Player
    val notifRenderMode: NotificationRenderMode = NotificationRenderMode.HYBRID,
    val notifActionOrder: List<NotificationActionType> = NotificationActionType.DEFAULT_ORDER,
    val notifVisibleActions: List<NotificationActionType> = NotificationActionType.DEFAULT_VISIBLE,
    val notifBgStyle: NotificationBgStyle = NotificationBgStyle.ALBUM_ART_BLUR,
    val notifTimeFormat: NotificationTimeFormat = NotificationTimeFormat.ELAPSED_TOTAL,
    val notifCompactView: Boolean = false,

    // 13. Full-Screen Animated Lyrics Mode
    val fullScreenLyricsPreset: LyricAnimationPreset = LyricAnimationPreset.SYNCED_KARAOKE_GLOW,
    val fullScreenLyricsWeight: LyricFontWeightOption = LyricFontWeightOption.BOLD,
    val fullScreenLyricsSizeSp: Float = 28f,
    val fullScreenLyricsAlignment: LyricsAlignment = LyricsAlignment.CENTER,

    // 14. Standalone Horizontal Text Banner (Say-It-Loud Mode)
    val bannerPreset: BannerAnimationPreset = BannerAnimationPreset.SMOOTH_MARQUEE,
    val bannerColorHex: String = "#00E5FF",
    val bannerSpeed: Float = 1.0f,
    val bannerFontScale: Float = 0.58f,
    val bannerPortraitMode: Boolean = false,
    val bannerMirrorText: Boolean = false,
    val bannerSavedPhrases: List<String> = listOf(
        "MEET AT THE FRONT",
        "GRAB ME A COFFEE",
        "CALL ME LATER",
        "HELLO!",
        "LOVE THIS SONG"
    ),
    val bannerHistory: List<String> = emptyList(),

    // 15. 100-Option Pro Customization Catalog (sparse JSON overrides)
    val proOptions: ProCustomizations = ProCustomizations()
)
