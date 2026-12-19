package com.example.domain.model

import androidx.compose.runtime.Immutable
import java.util.Calendar

enum class PlayCountThreshold(val label: String) {
    SEC_15("15 seconds"),
    SEC_30("30 seconds"),
    PCT_50("50% of track"),
    PCT_100("Full 100%")
}

enum class SpeedTimeMode(val label: String) {
    WALL_CLOCK("Actual Wall-Clock Time"),
    AUDIO_EQUIVALENT("Audio Duration (1x)")
}

enum class WrappedPeriodType(val label: String) {
    MONTHLY("Month"),
    YEARLY("Year"),
    ALL_TIME("All-Time"),
    CUSTOM("Custom")
}

enum class WrappedThemeOption(val label: String) {
    INHERIT_APP("Inherit App Theme"),
    AMOLED("AMOLED Pitch Black"),
    MATERIAL_YOU("Album Palette"),
    TERMINAL_NEON("Terminal / Neon"),
    MINIMAL_LIGHT("Minimal Light")
}

enum class WrappedBackdropSource(val label: String) {
    APP_THEME("Theme Surface"),
    GALLERY_BG("Gallery Wallpaper"),
    BLUR_TOP_ART("Blur #1 Cover Art")
}

enum class WrappedFontStyle(val label: String) {
    MODERN("Modern Sans"),
    EDITORIAL("Editorial Serif"),
    MONO("Audiophile Mono")
}

enum class WrappedExportRatio(val label: String, val widthPx: Int, val heightPx: Int) {
    STORY_9_16("9:16 Story", 1080, 1920),
    SQUARE_1_1("1:1 Square", 1080, 1080),
    PORTRAIT_4_5("4:5 Portrait", 1080, 1350)
}

enum class WrappedExportFormat(val label: String, val ext: String, val mimeType: String) {
    PNG("PNG", "png", "image/png"),
    WEBP("WebP", "webp", "image/webp")
}

enum class WrappedSlideType(val label: String) {
    HERO_TIME("Total Listening Time"),
    TOP_TRACKS("Top Tracks"),
    TOP_ARTISTS("Top Artists"),
    TOP_ALBUMS_GENRES("Albums & Genres"),
    AUDIOPHILE_FORMAT("Format & Output Route"),
    TIME_STREAKS("Peak Hour & Streaks"),
    LOYALTY_DISCOVERY("Loyalty & Discovery");

    companion object {
        val DEFAULT_ORDER: List<WrappedSlideType> = entries.toList()
        fun parseOrder(raw: String?): List<WrappedSlideType> {
            if (raw.isNullOrBlank()) return DEFAULT_ORDER
            val parsed = raw.split(",").mapNotNull { t -> entries.firstOrNull { it.name == t.trim() } }.distinct()
            return if (parsed.isEmpty()) DEFAULT_ORDER else parsed + DEFAULT_ORDER.filterNot { it in parsed }
        }
    }
}

@Immutable
data class WrappedConfig(
    // Tracking rules
    val trackingEnabled: Boolean = true,
    val incognitoActive: Boolean = false,
    val playThreshold: PlayCountThreshold = PlayCountThreshold.SEC_30,
    val speedTimeMode: SpeedTimeMode = SpeedTimeMode.WALL_CLOCK,
    val includeHiddenFolders: Boolean = false,
    val includeShortClips: Boolean = false,
    val excludedArtists: Set<String> = emptySet(),
    val excludedFolders: Set<String> = emptySet(),
    // Visual & Story customization
    val theme: WrappedThemeOption = WrappedThemeOption.INHERIT_APP,
    val backdropSource: WrappedBackdropSource = WrappedBackdropSource.APP_THEME,
    val slideOrder: List<WrappedSlideType> = WrappedSlideType.DEFAULT_ORDER,
    val hiddenSlides: Set<WrappedSlideType> = emptySet(),
    val autoAdvanceSec: Int = 6, // 0 = manual, 4, 6, 8
    val enableParticles: Boolean = true,
    val fontStyle: WrappedFontStyle = WrappedFontStyle.MODERN,
    // Privacy masks
    val privacyBlurCounts: Boolean = false,
    val privacyMaskPaths: Boolean = true,
    val privacyInitialsOnly: Boolean = false,
    // Offline Share Export preferences
    val exportRatio: WrappedExportRatio = WrappedExportRatio.STORY_9_16,
    val exportFormat: WrappedExportFormat = WrappedExportFormat.PNG,
    val exportWatermark: Boolean = true,
    val exportCornerRadiusDp: Float = 28f
)

@Immutable
data class WrappedPeriod(
    val type: WrappedPeriodType = WrappedPeriodType.MONTHLY,
    val year: Int = Calendar.getInstance().get(Calendar.YEAR),
    val monthZeroBased: Int = Calendar.getInstance().get(Calendar.MONTH),
    val customStartMs: Long = System.currentTimeMillis() - 30L * 86_400_000L,
    val customEndMs: Long = System.currentTimeMillis()
)

@Immutable
data class RankedWrappedItem(
    val title: String,
    val subtitle: String,
    val playCount: Int,
    val totalMs: Long,
    val artworkUri: String? = null
)

@Immutable
data class ShareBreakdownItem(
    val label: String,
    val totalMs: Long,
    val percentage: Float
)

@Immutable
data class WrappedSummary(
    val periodLabel: String = "",
    val totalMs: Long = 0L,
    val prevPeriodMs: Long = 0L,
    val deltaPercent: Int? = null,
    val totalPlays: Int = 0,
    val uniqueTracks: Int = 0,
    val sessionCount: Int = 0,
    val topTracks: List<RankedWrappedItem> = emptyList(),
    val topArtists: List<RankedWrappedItem> = emptyList(),
    val topAlbums: List<RankedWrappedItem> = emptyList(),
    val topGenres: List<RankedWrappedItem> = emptyList(),
    val formatBreakdown: List<ShareBreakdownItem> = emptyList(),
    val losslessSharePct: Float = 0f,
    val avgBitrateKbps: Int = 0,
    val outputRouteBreakdown: List<ShareBreakdownItem> = emptyList(),
    val topOutputRoute: String = "—",
    val hourlyMs: List<Long> = List(24) { 0L },
    val peakHour: Int = 20,
    val weekdayMs: Long = 0L,
    val weekendMs: Long = 0L,
    val longestStreakDays: Int = 0,
    val activeDays: Int = 0,
    val mostReplayedSingleDayTitle: String = "",
    val mostReplayedSingleDayArtist: String = "",
    val mostReplayedSingleDayCount: Int = 0,
    val newTracksCount: Int = 0,
    val repeatTracksCount: Int = 0,
    val discoveryRatePct: Float = 0f,
    val topArtUri: String? = null
)

fun formatDurationHms(ms: Long): String {
    val totalSec = (ms / 1000L).coerceAtLeast(0L)
    val h = totalSec / 3600L
    val m = (totalSec % 3600L) / 60L
    val s = totalSec % 60L
    return when {
        h > 0L -> "${h}h ${m}m ${s}s"
        m > 0L -> "${m}m ${s}s"
        else -> "${s}s"
    }
}

fun formatShortHour(hour: Int): String {
    val h = ((hour % 24) + 24) % 24
    return when {
        h == 0 -> "12 AM"
        h < 12 -> "$h AM"
        h == 12 -> "12 PM"
        else -> "${h - 12} PM"
    }
}

fun maskIfInitials(text: String, initialsOnly: Boolean): String {
    if (!initialsOnly || text.isBlank()) return text
    return text.trim().split(Regex("\\s+")).take(3)
        .mapNotNull { w -> w.firstOrNull()?.uppercaseChar()?.toString() }
        .joinToString(".")
        .ifBlank { text.take(1) }
}
