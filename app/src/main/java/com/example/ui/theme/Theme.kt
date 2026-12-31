package com.example.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.model.AccentOption
import com.example.domain.model.AppFontFamily
import com.example.domain.model.BgImageScope
import com.example.domain.model.MaterialYouSource
import com.example.domain.model.SkinConfig
import com.example.domain.model.SurfaceElevationStyle
import com.example.domain.model.TextColorMode
import com.example.domain.model.ThemeModeOption
import com.example.domain.model.ColorBlindPalette
import java.util.Calendar

val LocalSkinConfig = staticCompositionLocalOf { SkinConfig() }
val LocalHasWholeAppBg = staticCompositionLocalOf { false }

fun parseHexColorOrNull(raw: String): Color? {
    val clean = raw.trim().removePrefix("#")
    if (clean.length != 6 && clean.length != 8) return null
    val full = if (clean.length == 6) "FF$clean" else clean
    return runCatching { Color(full.toLong(16)) }.getOrNull()
}

private fun scaledTypography(scale: Float, fontFamily: AppFontFamily): Typography {
    val s = scale.coerceIn(0.85f, 1.25f)
    val base = DarkPlayerTypography
    val displayFamily = when (fontFamily) {
        AppFontFamily.ONE_UI_SANS -> DisplayFontFamily
        AppFontFamily.GEOMETRIC_MODERN -> DisplayFontFamily
        AppFontFamily.MONOSPACE -> MonoFontFamily
        AppFontFamily.CLASSIC_SERIF -> SerifFontFamily
    }
    val bodyFamily = when (fontFamily) {
        AppFontFamily.ONE_UI_SANS -> BodyFontFamily
        AppFontFamily.GEOMETRIC_MODERN -> DisplayFontFamily
        AppFontFamily.MONOSPACE -> MonoFontFamily
        AppFontFamily.CLASSIC_SERIF -> SerifFontFamily
    }
    return base.copy(
        displaySmall = base.displaySmall.copy(fontFamily = displayFamily, fontSize = (36f * s).sp),
        headlineLarge = base.headlineLarge.copy(fontFamily = displayFamily, fontSize = (28f * s).sp),
        headlineSmall = base.headlineSmall.copy(fontFamily = displayFamily, fontSize = (22f * s).sp),
        titleLarge = base.titleLarge.copy(fontFamily = displayFamily, fontSize = (19f * s).sp),
        titleMedium = base.titleMedium.copy(fontFamily = bodyFamily, fontSize = (16f * s).sp),
        titleSmall = base.titleSmall.copy(fontFamily = bodyFamily, fontSize = (14f * s).sp),
        bodyLarge = base.bodyLarge.copy(fontFamily = bodyFamily, fontSize = (15f * s).sp),
        bodyMedium = base.bodyMedium.copy(fontFamily = bodyFamily, fontSize = (13f * s).sp),
        bodySmall = base.bodySmall.copy(fontFamily = bodyFamily, fontSize = (12f * s).sp),
        labelLarge = base.labelLarge.copy(fontFamily = bodyFamily, fontSize = (14f * s).sp)
    )
}

@Composable
fun DarkPlayerTheme(
    themeMode: ThemeModeOption = ThemeModeOption.AMOLED,
    accentOption: AccentOption = AccentOption.CYAN,
    skinConfig: SkinConfig = SkinConfig(),
    dynamicAlbumAccent: Color? = null,
    colorBlindPalette: ColorBlindPalette = ColorBlindPalette.OFF,
    content: @Composable () -> Unit
) {
    val context = LocalContext.current
    val systemDark = isSystemInDarkTheme()
    val useDark = when (themeMode) {
        ThemeModeOption.CHARCOAL, ThemeModeOption.AMOLED -> true
        ThemeModeOption.LIGHT -> false
        ThemeModeOption.SYSTEM -> systemDark
    }

    val wallpaperPrimary = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        if (useDark) dynamicDarkColorScheme(context).primary
        else dynamicLightColorScheme(context).primary
    } else AccentVibrantBlue

    val customHexColor = parseHexColorOrNull(skinConfig.customAccentHex)
    val chosenAccent = customHexColor ?: when (accentOption) {
        AccentOption.CYAN -> AccentCyan
        AccentOption.VIBRANT_BLUE -> AccentVibrantBlue
        AccentOption.PURPLE -> AccentElectricPurple
        AccentOption.EMERALD -> AccentEmerald
        AccentOption.CRIMSON -> AccentCrimson
        AccentOption.DYNAMIC -> when (skinConfig.materialYouSource) {
            MaterialYouSource.WALLPAPER -> wallpaperPrimary
            MaterialYouSource.ALBUM_ART -> dynamicAlbumAccent ?: wallpaperPrimary
        }
    }

    val hasWholeAppBg = skinConfig.customBgUri.isNotBlank() &&
        skinConfig.customBgScope == BgImageScope.WHOLE_APP

    val blendTarget = dynamicAlbumAccent ?: chosenAccent
    val blendFactor = if (skinConfig.blendedSkinMode) 0.14f else 0f

    val r = skinConfig.cornerRadiusDp.coerceIn(4f, 30f)
    val liveShapes = Shapes(
        small = RoundedCornerShape((r * 0.5f).dp),
        medium = RoundedCornerShape((r * 0.75f).dp),
        large = RoundedCornerShape(r.dp),
        extraLarge = RoundedCornerShape((r * 1.15f).dp)
    )

    val explicitPrimaryText = resolveExplicitTextColor(
        skinConfig.textColorMode,
        skinConfig.customPrimaryTextHex
    )
    val explicitSecondaryText = if (skinConfig.textColorMode == TextColorMode.CUSTOM_HEX) {
        parseHexColorOrNull(skinConfig.customSecondaryTextHex)
    } else null

    val onPrimarySafe = ensureReadableOn(
        background = chosenAccent,
        lightCandidate = PureWhiteInk,
        darkCandidate = DarkReadableInk,
        minRatio = 4.5
    )
    val secondaryColor = chosenAccent.copy(alpha = if (useDark) 0.90f else 1f)
    val baseBgForComposite = if (useDark) {
        if (themeMode == ThemeModeOption.AMOLED) AmoledBackground else CharcoalBackground
    } else LightBackground
    val onSecondarySafe = ensureReadableOn(
        background = secondaryColor.compositeOver(baseBgForComposite),
        lightCandidate = PureWhiteInk,
        darkCandidate = DarkReadableInk,
        minRatio = 4.5
    )

    val colorScheme = if (useDark) {
        val isAmoled = themeMode == ThemeModeOption.AMOLED
        val rawBg = if (isAmoled) AmoledBackground else CharcoalBackground
        val rawSurface = if (isAmoled) AmoledSurface else CharcoalSurface
        val rawSurfaceVar = if (isAmoled) AmoledSurfaceVariant else CharcoalSurfaceVariant
        val rawHigh = if (isAmoled) AmoledSurfaceHighest else CharcoalSurfaceHighest

        val blendedBg = lerp(rawBg, blendTarget, blendFactor * 0.55f)
        val blendedSurf = lerp(rawSurface, blendTarget, blendFactor)
        val blendedVar = lerp(rawSurfaceVar, blendTarget, blendFactor * 1.15f)
        val blendedHigh = lerp(rawHigh, blendTarget, blendFactor)

        val primaryContainerRaw = chosenAccent.copy(alpha = 0.22f)
        val effectiveContainerBg = primaryContainerRaw.compositeOver(blendedSurf)
        val safeOnPrimaryContainer = ensureReadableOn(
            background = effectiveContainerBg,
            preferred = ensureAccentReadable(chosenAccent, effectiveContainerBg, minRatio = 4.5),
            minRatio = 4.5
        )
        val safeOnBg = explicitPrimaryText ?: ensureReadableOn(
            background = blendedBg,
            preferred = DarkOnPrimaryText,
            minRatio = 4.5
        )
        val safeOnSurface = explicitPrimaryText ?: ensureReadableOn(
            background = blendedSurf,
            preferred = DarkOnPrimaryText,
            minRatio = 4.5
        )
        val safeOnSurfaceVariant = explicitSecondaryText ?: if (skinConfig.textColorMode != TextColorMode.AUTO) {
            resolveSecondaryVariant(safeOnSurface, blendedSurf, skinConfig.highContrastTextBoost)
        } else {
            val baseSecondary = if (skinConfig.highContrastTextBoost) Color(0xFFD5DAE6) else DarkOnSecondaryText
            ensureReadableOn(
                background = blendedSurf,
                preferred = baseSecondary,
                lightCandidate = Color(0xFFDDE1EB),
                darkCandidate = CharcoalInk,
                minRatio = 4.5
            )
        }

        val styleSurfaceAlpha = when (skinConfig.surfaceElevationStyle) {
            SurfaceElevationStyle.FLAT_AMOLED -> 1.0f
            SurfaceElevationStyle.ELEVATED -> if (hasWholeAppBg) (if (skinConfig.highContrastTextBoost) 0.88f else 0.78f) else 1.0f
            SurfaceElevationStyle.GLASS -> if (skinConfig.highContrastTextBoost) 0.78f else 0.64f
        }
        val flatAdjustedSurf = if (skinConfig.surfaceElevationStyle == SurfaceElevationStyle.FLAT_AMOLED) blendedBg else blendedSurf
        darkColorScheme(
            primary = chosenAccent,
            onPrimary = onPrimarySafe,
            primaryContainer = primaryContainerRaw,
            onPrimaryContainer = safeOnPrimaryContainer,
            secondary = secondaryColor,
            onSecondary = onSecondarySafe,
            background = if (hasWholeAppBg) Color.Transparent else blendedBg,
            onBackground = safeOnBg,
            surface = flatAdjustedSurf.copy(alpha = styleSurfaceAlpha),
            onSurface = safeOnSurface,
            surfaceVariant = blendedVar.copy(alpha = if (hasWholeAppBg || skinConfig.surfaceElevationStyle == SurfaceElevationStyle.GLASS) (styleSurfaceAlpha + 0.06f).coerceAtMost(0.95f) else 1f),
            onSurfaceVariant = safeOnSurfaceVariant,
            surfaceContainerLowest = if (hasWholeAppBg) blendedBg.copy(alpha = 0.65f) else blendedBg,
            surfaceContainerLow = if (hasWholeAppBg) flatAdjustedSurf.copy(alpha = 0.82f) else flatAdjustedSurf,
            surfaceContainer = if (hasWholeAppBg) blendedVar.copy(alpha = 0.84f) else blendedVar,
            surfaceContainerHigh = blendedHigh,
            surfaceContainerHighest = blendedHigh,
            outline = if (isAmoled) AmoledOutline else CharcoalOutline,
            outlineVariant = if (isAmoled) AmoledOutline else CharcoalOutline
        )
    } else {
        val blendedBg = lerp(LightBackground, blendTarget, blendFactor * 0.35f)
        val blendedSurf = lerp(LightSurface, blendTarget, blendFactor * 0.25f)
        val blendedVar = lerp(LightSurfaceVariant, blendTarget, blendFactor * 0.5f)

        val primaryContainerRaw = chosenAccent.copy(alpha = 0.16f)
        val effectiveContainerBg = primaryContainerRaw.compositeOver(blendedSurf)
        val safeOnPrimaryContainer = ensureReadableOn(
            background = effectiveContainerBg,
            preferred = ensureAccentReadable(chosenAccent, effectiveContainerBg, minRatio = 4.5),
            minRatio = 4.5
        )
        val safeOnBg = explicitPrimaryText ?: ensureReadableOn(
            background = blendedBg,
            preferred = LightOnPrimaryText,
            minRatio = 4.5
        )
        val safeOnSurface = explicitPrimaryText ?: ensureReadableOn(
            background = blendedSurf,
            preferred = LightOnPrimaryText,
            minRatio = 4.5
        )
        val safeOnSurfaceVariant = explicitSecondaryText ?: if (skinConfig.textColorMode != TextColorMode.AUTO) {
            resolveSecondaryVariant(safeOnSurface, blendedSurf, skinConfig.highContrastTextBoost)
        } else {
            val baseSecondary = if (skinConfig.highContrastTextBoost) Color(0xFF282B36) else LightOnSecondaryText
            ensureReadableOn(
                background = blendedSurf,
                preferred = baseSecondary,
                lightCandidate = LightReadableInk,
                darkCandidate = Color(0xFF2C303A),
                minRatio = 4.5
            )
        }

        lightColorScheme(
            primary = chosenAccent,
            onPrimary = onPrimarySafe,
            primaryContainer = primaryContainerRaw,
            onPrimaryContainer = safeOnPrimaryContainer,
            secondary = secondaryColor,
            onSecondary = onSecondarySafe,
            background = if (hasWholeAppBg) Color.Transparent else blendedBg,
            onBackground = safeOnBg,
            surface = if (hasWholeAppBg) blendedSurf.copy(alpha = if (skinConfig.highContrastTextBoost) 0.90f else 0.82f) else blendedSurf,
            onSurface = safeOnSurface,
            surfaceVariant = if (hasWholeAppBg) blendedVar.copy(alpha = if (skinConfig.highContrastTextBoost) 0.88f else 0.78f) else blendedVar,
            onSurfaceVariant = safeOnSurfaceVariant,
            surfaceContainerLowest = blendedSurf,
            surfaceContainerLow = blendedBg,
            surfaceContainer = blendedVar,
            surfaceContainerHigh = LightSurfaceHighest,
            surfaceContainerHighest = LightSurfaceHighest,
            outline = LightOutline,
            outlineVariant = LightOutline
        )
    }

    val readableAccent = ensureAccentReadable(
        accent = chosenAccent,
        surface = if (useDark) CharcoalSurface else LightSurface,
        minRatio = 4.5
    )

    val accessibleScheme = colorScheme.applyColorBlindPalette(colorBlindPalette)
    CompositionLocalProvider(
        LocalSkinConfig provides skinConfig,
        LocalHasWholeAppBg provides hasWholeAppBg,
        LocalReadableAccent provides readableAccent
    ) {
        MaterialTheme(
            colorScheme = accessibleScheme,
            typography = scaledTypography(skinConfig.fontScale, skinConfig.appFontFamily),
            shapes = liveShapes,
            content = content
        )
    }
}

@Composable
fun rememberSunsetShiftAlpha(enabled: Boolean): Float {
    if (!enabled) return 0f
    val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
    return if (hour >= 19 || hour < 6) 0.08f else 0f
}
