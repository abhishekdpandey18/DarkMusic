package com.example.ui.screens

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.text.font.FontFamily
import com.example.domain.model.WrappedConfig
import com.example.domain.model.WrappedFontStyle
import com.example.domain.model.WrappedThemeOption
import com.example.ui.theme.BodyFontFamily
import com.example.ui.theme.DisplayFontFamily
import com.example.ui.theme.LocalReadableAccent
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.SerifFontFamily
import com.example.ui.theme.contrastRatio
import com.example.ui.theme.ensureAccentReadable
import com.example.ui.theme.ensureReadableOn
import com.example.ui.theme.isColorLight
import com.example.ui.util.WrappedCardExporter
import com.example.ui.util.WrappedExportPalette

@Immutable
internal data class WrappedPaletteUi(
    val bgTop: Color,
    val bgBottom: Color,
    val cardBg: Color,
    val accent: Color,
    val primaryText: Color,
    val secondaryText: Color,
    val isLightBg: Boolean,
    val fontFamily: FontFamily,
    val contrastBadgeRatio: Double
) {
    fun toExportPalette(): WrappedExportPalette = WrappedCardExporter.enforceWcagPalette(
        bgTop = bgTop.toArgb(),
        bgBottom = bgBottom.toArgb(),
        cardBg = cardBg.toArgb(),
        preferredAccent = accent.toArgb()
    )
}

@Composable
internal fun rememberWrappedPalette(
    config: WrappedConfig,
    albumAccent: Color?
): WrappedPaletteUi {
    val cs = MaterialTheme.colorScheme
    val inheritedAccent = LocalReadableAccent.current

    val (bgTop, bgBottom, cardBg, rawAccent) = when (config.theme) {
        WrappedThemeOption.INHERIT_APP -> Quad(cs.background, cs.surfaceContainerLowest, cs.surface, inheritedAccent)
        WrappedThemeOption.AMOLED -> Quad(Color(0xFF000000), Color(0xFF08090D), Color(0xFF14161C), inheritedAccent)
        WrappedThemeOption.MATERIAL_YOU -> {
            val base = albumAccent ?: cs.primary
            val deep = Color(
                red = base.red * 0.16f,
                green = base.green * 0.16f,
                blue = base.blue * 0.20f,
                alpha = 1f
            )
            Quad(deep, Color(0xFF0A0C12), Color(0xFF171A23), base)
        }
        WrappedThemeOption.TERMINAL_NEON -> Quad(Color(0xFF040908), Color(0xFF081412), Color(0xFF0F201D), Color(0xFF34F5C5))
        WrappedThemeOption.MINIMAL_LIGHT -> Quad(Color(0xFFF6F7FA), Color(0xFFEBEEF5), Color(0xFFFFFFFF), Color(0xFF1D4ED8))
    }

    val primary = ensureReadableOn(cardBg, minRatio = 4.5)
    val secondaryCandidate = primary.copy(alpha = 0.78f)
    val secondary = ensureReadableOn(cardBg, preferred = secondaryCandidate, minRatio = 4.5)
    val safeAccent = ensureAccentReadable(rawAccent, cardBg, minRatio = 4.5)
    val fontFamily = when (config.fontStyle) {
        WrappedFontStyle.MODERN -> DisplayFontFamily
        WrappedFontStyle.EDITORIAL -> SerifFontFamily
        WrappedFontStyle.MONO -> MonoFontFamily
    }
    val ratio = contrastRatio(primary, cardBg)
    return WrappedPaletteUi(
        bgTop = bgTop,
        bgBottom = bgBottom,
        cardBg = cardBg,
        accent = safeAccent,
        primaryText = primary,
        secondaryText = secondary,
        isLightBg = isColorLight(bgTop),
        fontFamily = if (config.fontStyle == WrappedFontStyle.MODERN) BodyFontFamily else fontFamily,
        contrastBadgeRatio = ratio
    )
}

private data class Quad<A, B, C, D>(val first: A, val second: B, val third: C, val fourth: D)
