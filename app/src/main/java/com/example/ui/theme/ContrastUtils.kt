package com.example.ui.theme

import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.toArgb
import androidx.core.graphics.ColorUtils
import com.example.domain.model.TextColorMode

val LightReadableInk = Color(0xFFF5F5F7)
val PureWhiteInk = Color(0xFFFFFFFF)
val DarkReadableInk = Color(0xFF111113)
val PureBlackInk = Color(0xFF000000)
val CharcoalInk = Color(0xFF23252C)

val AdaptiveDarkScrim = Color(0xFF0A0A0D)
val AdaptiveLightScrim = Color(0xFFF5F6FA)

/**
 * Provides an accent color guaranteed to achieve at least 4.5:1 WCAG AA contrast
 * when rendered as text or small icons over the active theme surface.
 */
val LocalReadableAccent = staticCompositionLocalOf { AccentVibrantBlue }

/**
 * Allows leaf full-screen destinations (e.g. Now Playing with bright custom backgrounds)
 * to report whether status/navigation bar icons should switch to dark-on-light mode.
 */
val LocalReportSystemBarLight = staticCompositionLocalOf<(Boolean?) -> Unit> { {} }

fun Color.relativeLuminance(): Double = ColorUtils.calculateLuminance(toArgb())

fun isColorLight(color: Color): Boolean = color.relativeLuminance() >= 0.45

fun contrastRatio(foreground: Color, background: Color): Double {
    val effFg = if (foreground.alpha < 1f) foreground.compositeOver(background) else foreground
    val effBg = if (background.alpha < 1f) Color(background.red, background.green, background.blue, 1f) else background
    return ColorUtils.calculateContrast(effFg.toArgb(), effBg.toArgb())
}

/**
 * Ensures text/icon color achieves at least [minRatio] contrast over [background].
 * If [preferred] already meets [minRatio], it is returned unchanged.
 */
fun ensureReadableOn(
    background: Color,
    preferred: Color? = null,
    lightCandidate: Color = LightReadableInk,
    darkCandidate: Color = DarkReadableInk,
    minRatio: Double = 4.5
): Color {
    val solidBg = Color(background.red, background.green, background.blue, 1f)
    if (preferred != null && contrastRatio(preferred, solidBg) >= minRatio) {
        return preferred
    }
    val lightContrast = contrastRatio(lightCandidate, solidBg)
    val darkContrast = contrastRatio(darkCandidate, solidBg)
    val best = if (lightContrast >= darkContrast) lightCandidate else darkCandidate
    if (contrastRatio(best, solidBg) >= minRatio) return best
    val pureLightContrast = contrastRatio(PureWhiteInk, solidBg)
    val pureDarkContrast = contrastRatio(PureBlackInk, solidBg)
    return if (pureLightContrast >= pureDarkContrast) PureWhiteInk else PureBlackInk
}

/**
 * Nudges [accent] lighter (on dark surfaces) or darker (on light surfaces) in HSL space
 * until it meets [minRatio] WCAG contrast over [surface].
 */
fun ensureAccentReadable(
    accent: Color,
    surface: Color,
    minRatio: Double = 4.5
): Color {
    val solidSurface = Color(surface.red, surface.green, surface.blue, 1f)
    if (contrastRatio(accent, solidSurface) >= minRatio) return accent

    val hsl = FloatArray(3)
    ColorUtils.colorToHSL(accent.toArgb(), hsl)
    val brighten = !isColorLight(solidSurface)
    val step = if (brighten) 0.05f else -0.05f

    for (i in 1..18) {
        hsl[2] = (hsl[2] + step).coerceIn(0.05f, 0.96f)
        val candidate = Color(ColorUtils.HSLToColor(hsl))
        if (contrastRatio(candidate, solidSurface) >= minRatio) return candidate
    }
    return ensureReadableOn(solidSurface, lightCandidate = PureWhiteInk, darkCandidate = DarkReadableInk, minRatio = minRatio)
}

fun formatContrastBadge(ratio: Double): String {
    val grade = when {
        ratio >= 7.0 -> "AAA"
        ratio >= 4.5 -> "AA"
        ratio >= 3.0 -> "Large"
        else -> "Low"
    }
    return String.format("%.1f:1 %s", ratio, grade)
}

fun resolveExplicitTextColor(mode: TextColorMode, customHex: String): Color? = when (mode) {
    TextColorMode.AUTO -> null
    TextColorMode.PURE_WHITE -> PureWhiteInk
    TextColorMode.SOFT_WHITE -> LightReadableInk
    TextColorMode.PURE_BLACK -> PureBlackInk
    TextColorMode.CHARCOAL -> CharcoalInk
    TextColorMode.CUSTOM_HEX -> parseHexColorOrNull(customHex)
}

fun resolveSecondaryVariant(primaryText: Color, background: Color, highContrastBoost: Boolean): Color {
    val targetAlpha = if (highContrastBoost) 0.90f else 0.78f
    val candidate = primaryText.copy(alpha = targetAlpha).compositeOver(
        Color(background.red, background.green, background.blue, 1f)
    )
    return if (contrastRatio(candidate, background) >= 4.5) {
        candidate
    } else {
        ensureReadableOn(
            background = background,
            preferred = candidate,
            lightCandidate = if (highContrastBoost) PureWhiteInk else Color(0xFFDDE1EB),
            darkCandidate = if (highContrastBoost) PureBlackInk else Color(0xFF343844),
            minRatio = 4.5
        )
    }
}
