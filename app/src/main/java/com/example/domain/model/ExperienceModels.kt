package com.example.domain.model

import androidx.compose.runtime.Immutable

/** Actions assignable to left/right double-tap zones on the Now Playing cover art. */
enum class CoverDoubleTapAction(val label: String) {
    SEEK_BACKWARD("Seek Backward"),
    SEEK_FORWARD("Seek Forward"),
    PLAY_PAUSE("Play / Pause"),
    PREV_TRACK("Previous Track"),
    NEXT_TRACK("Next Track"),
    TOGGLE_FAVORITE("Toggle Favorite"),
    TOGGLE_LYRICS("Toggle Lyrics"),
    NONE("None")
}

/** Switchable Samsung One UI Dark Theme launcher icon styles backed by activity-alias. */
enum class LauncherIconStyle(
    val label: String,
    val subtitle: String,
    val aliasClassName: String
) {
    ONE_UI_DARK(
        label = "One UI Dark",
        subtitle = "OLED Black & Blue squircle",
        aliasClassName = "com.example.LauncherAliasOneUiDark"
    ),
    AMOLED_PULSE(
        label = "AMOLED Pulse",
        subtitle = "Pitch black & electric violet",
        aliasClassName = "com.example.LauncherAliasAmoledPulse"
    ),
    TITANIUM_GRAY(
        label = "Titanium",
        subtitle = "Dark graphite & crisp silver",
        aliasClassName = "com.example.LauncherAliasTitanium"
    ),
    CRIMSON_VINYL(
        label = "Crimson Vinyl",
        subtitle = "Obsidian disc & red needle",
        aliasClassName = "com.example.LauncherAliasCrimsonVinyl"
    )
}

/** Presets for the distortion-free 100%–500% Volume Booster engine. */
enum class VolumeBoostPreset(val label: String, val boostPercent: Int) {
    NORMAL("Normal", 100),
    VOICE("Voice", 180),
    CINEMA("Cinema", 250),
    MAX_SAFE("Max Safe", 350),
    TURBO("Turbo 500%", 500)
}

/** Auto-rotation lock preference. */
enum class RotationLockMode(val label: String) {
    AUTO("Auto Rotate"),
    PORTRAIT("Lock Portrait"),
    LANDSCAPE("Lock Landscape")
}

/** Transition choreography when rotating between Portrait and Landscape. */
enum class RotationTransitionStyle(val label: String) {
    MORPH_SLIDE("Morph & Slide"),
    CROSSFADE("Crossfade"),
    ELASTIC_SCALE("Elastic Scale"),
    INSTANT("Instant")
}

/** Landscape Now Playing two-pane split proportions. */
enum class LandscapeSplitRatio(val label: String, val artWeight: Float, val controlsWeight: Float) {
    SPLIT_50_50("50 / 50", 0.50f, 0.50f),
    SPLIT_40_60("40 / 60", 0.40f, 0.60f),
    SPLIT_60_40("60 / 40", 0.60f, 0.40f)
}

/** Landscape Library List vs Player Preview split proportions. */
enum class LandscapeLibrarySplitRatio(val label: String, val listWeight: Float, val previewWeight: Float) {
    SPLIT_60_40("60 / 40", 0.60f, 0.40f),
    SPLIT_55_45("55 / 45", 0.55f, 0.45f),
    SPLIT_65_35("65 / 35", 0.65f, 0.35f),
    SPLIT_70_30("70 / 30", 0.70f, 0.30f),
    SPLIT_50_50("50 / 50", 0.50f, 0.50f)
}

/** Animation choreography when expanding the landscape Player Preview into full Now Playing. */
enum class LandscapePlayerExpandAnim(val label: String) {
    ZOOM_FROM_PREVIEW("Zoom from Preview"),
    SLIDE_SCALE("Slide & Depth"),
    CINEMATIC_FADE("Cinematic Fade"),
    POP_REVEAL("Pop & Fade"),
    INSTANT("Instant")
}

/** Content density of the horizontal Player Preview card. */
enum class LandscapePreviewDensity(val label: String) {
    COMFORTABLE("Full Controls"),
    COMPACT("Compact"),
    MINIMAL("Artwork Focus")
}

/** Tab bar presentation style in the horizontal Music List pane. */
enum class LandscapeTabBarStyle(val label: String) {
    PILL_CHIPS("Pill Tabs"),
    ICON_ONLY("Compact Icons"),
    HIDDEN("Hidden")
}

/** Selectable & reorderable action buttons for the custom Notification Player. */
enum class NotificationActionType(val label: String) {
    SHUFFLE("Shuffle"),
    PREVIOUS("Previous"),
    PLAY_PAUSE("Play / Pause"),
    NEXT("Next"),
    FAVORITE("Favorite"),
    VOLUME_BOOST("Boost"),
    CLOSE("Close");

    companion object {
        val DEFAULT_ORDER: List<NotificationActionType> = listOf(
            SHUFFLE, PREVIOUS, PLAY_PAUSE, NEXT, FAVORITE, VOLUME_BOOST, CLOSE
        )
        val DEFAULT_VISIBLE: List<NotificationActionType> = listOf(
            PREVIOUS, PLAY_PAUSE, NEXT, FAVORITE, VOLUME_BOOST
        )

        fun parseOrder(raw: String?): List<NotificationActionType> {
            if (raw.isNullOrBlank()) return DEFAULT_ORDER
            val parsed = raw.split(",").mapNotNull { t -> entries.firstOrNull { it.name == t.trim() } }.distinct()
            return if (parsed.isEmpty()) DEFAULT_ORDER else parsed + DEFAULT_ORDER.filterNot { it in parsed }
        }

        fun parseList(raw: String?): List<NotificationActionType> {
            if (raw.isNullOrBlank()) return DEFAULT_VISIBLE
            val parsed = raw.split(",").mapNotNull { t -> entries.firstOrNull { it.name == t.trim() } }.distinct()
            return if (parsed.isEmpty()) DEFAULT_VISIBLE else parsed
        }
    }
}

/** Notification player background aesthetic. */
enum class NotificationBgStyle(val label: String) {
    ALBUM_ART_BLUR("Album Art Blur"),
    AMOLED_BLACK("AMOLED Black"),
    MATERIAL_YOU("One UI Dark + Cyan")
}

/** Notification player timestamp format. */
enum class NotificationTimeFormat(val label: String) {
    ELAPSED_TOTAL("Elapsed / Total"),
    ELAPSED_REMAINING("Elapsed / Remaining"),
    HIDDEN("Hidden")
}

/** Rendering mode for persistent playback notification. */
enum class NotificationRenderMode(val label: String) {
    SYSTEM_MEDIA("System MediaStyle"),
    CUSTOM_ONE_UI("Custom One UI Bar"),
    HYBRID("Auto Hybrid")
}

@Immutable
data class VolumeBoostStatus(
    val active: Boolean = false,
    val appliedGainDb: Float = 0f,
    val boostPercent: Int = 100,
    val globalModeActive: Boolean = false,
    val limiterEngineLabel: String = "Standby",
    val sessionLabel: String = "Player Session",
    val fallbackNote: String? = null
)

/** Shared kinetic typography presets for Full-Screen Animated Lyrics. */
enum class LyricAnimationPreset(val label: String, val subtitle: String) {
    SYNCED_KARAOKE_GLOW("Synced Karaoke Glow", "Active line scales with cyan glow"),
    WAVE_KINETIC_BOUNCE("Wave Bounce", "Per-word spring wave physics"),
    TYPEWRITER_NEON_PULSE("Typewriter Pulse", "Smooth character reveal + cyan backdrop")
}

/** Font weight customization for Full-Screen Animated Lyrics. */
enum class LyricFontWeightOption(val label: String) {
    NORMAL("Regular"),
    SEMI_BOLD("SemiBold"),
    BOLD("Bold"),
    BLACK("Extra Bold")
}

/** Shared kinetic typography presets for standalone Horizontal Text Banner. */
enum class BannerAnimationPreset(val label: String) {
    SMOOTH_MARQUEE("Smooth Marquee"),
    NEON_CYAN_GLOW("Neon Cyan Glow"),
    KINETIC_WAVE("Kinetic Wave"),
    BLINK_PULSE("Blink / Pulse"),
    LED_DOT_MATRIX("LED Dot-Matrix")
}
