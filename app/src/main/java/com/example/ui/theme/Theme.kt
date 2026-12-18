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
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.model.AccentOption
import com.example.domain.model.BgImageScope
import com.example.domain.model.MaterialYouSource
import com.example.domain.model.SkinConfig
import com.example.domain.model.ThemeModeOption

val LocalSkinConfig = staticCompositionLocalOf { SkinConfig() }
val LocalHasWholeAppBg = staticCompositionLocalOf { false }

fun parseHexColorOrNull(raw: String): Color? {
    val clean = raw.trim().removePrefix("#")
    if (clean.length != 6 && clean.length != 8) return null
    val full = if (clean.length == 6) "FF$clean" else clean
    return runCatching { Color(full.toLong(16)) }.getOrNull()
}

private fun scaledTypography(scale: Float): Typography {
    val s = scale.coerceIn(0.85f, 1.25f)
    val base = DarkPlayerTypography
    return base.copy(
        displaySmall = base.displaySmall.copy(fontSize = (36f * s).sp),
        headlineLarge = base.headlineLarge.copy(fontSize = (28f * s).sp),
        headlineSmall = base.headlineSmall.copy(fontSize = (22f * s).sp),
        titleLarge = base.titleLarge.copy(fontSize = (19f * s).sp),
        titleMedium = base.titleMedium.copy(fontSize = (16f * s).sp),
        titleSmall = base.titleSmall.copy(fontSize = (14f * s).sp),
        bodyLarge = base.bodyLarge.copy(fontSize = (15f * s).sp),
        bodyMedium = base.bodyMedium.copy(fontSize = (13f * s).sp),
        bodySmall = base.bodySmall.copy(fontSize = (12f * s).sp),
        labelLarge = base.labelLarge.copy(fontSize = (14f * s).sp)
    )
}

@Composable
fun DarkPlayerTheme(
    themeMode: ThemeModeOption = ThemeModeOption.CHARCOAL,
    accentOption: AccentOption = AccentOption.VIBRANT_BLUE,
    skinConfig: SkinConfig = SkinConfig(),
    dynamicAlbumAccent: Color? = null,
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

        darkColorScheme(
            primary = chosenAccent,
            onPrimary = Color.White,
            primaryContainer = chosenAccent.copy(alpha = 0.20f),
            onPrimaryContainer = chosenAccent,
            secondary = chosenAccent.copy(alpha = 0.85f),
            onSecondary = Color.White,
            background = if (hasWholeAppBg) Color.Transparent else blendedBg,
            onBackground = DarkOnPrimaryText,
            surface = if (hasWholeAppBg) blendedSurf.copy(alpha = 0.72f) else blendedSurf,
            onSurface = DarkOnPrimaryText,
            surfaceVariant = if (hasWholeAppBg) blendedVar.copy(alpha = 0.70f) else blendedVar,
            onSurfaceVariant = DarkOnSecondaryText,
            surfaceContainerLowest = if (hasWholeAppBg) blendedBg.copy(alpha = 0.55f) else blendedBg,
            surfaceContainerLow = if (hasWholeAppBg) blendedSurf.copy(alpha = 0.76f) else blendedSurf,
            surfaceContainer = if (hasWholeAppBg) blendedVar.copy(alpha = 0.78f) else blendedVar,
            surfaceContainerHigh = blendedHigh,
            surfaceContainerHighest = blendedHigh,
            outline = if (isAmoled) AmoledOutline else CharcoalOutline,
            outlineVariant = if (isAmoled) AmoledOutline else CharcoalOutline
        )
    } else {
        val blendedBg = lerp(LightBackground, blendTarget, blendFactor * 0.35f)
        val blendedSurf = lerp(LightSurface, blendTarget, blendFactor * 0.25f)
        val blendedVar = lerp(LightSurfaceVariant, blendTarget, blendFactor * 0.5f)
        lightColorScheme(
            primary = chosenAccent,
            onPrimary = Color.White,
            primaryContainer = chosenAccent.copy(alpha = 0.14f),
            onPrimaryContainer = chosenAccent,
            secondary = chosenAccent,
            onSecondary = Color.White,
            background = if (hasWholeAppBg) Color.Transparent else blendedBg,
            onBackground = LightOnPrimaryText,
            surface = if (hasWholeAppBg) blendedSurf.copy(alpha = 0.78f) else blendedSurf,
            onSurface = LightOnPrimaryText,
            surfaceVariant = if (hasWholeAppBg) blendedVar.copy(alpha = 0.74f) else blendedVar,
            onSurfaceVariant = LightOnSecondaryText,
            surfaceContainerLowest = blendedSurf,
            surfaceContainerLow = blendedBg,
            surfaceContainer = blendedVar,
            surfaceContainerHigh = LightSurfaceHighest,
            surfaceContainerHighest = LightSurfaceHighest,
            outline = LightOutline,
            outlineVariant = LightOutline
        )
    }

    CompositionLocalProvider(
        LocalSkinConfig provides skinConfig,
        LocalHasWholeAppBg provides hasWholeAppBg
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = scaledTypography(skinConfig.fontScale),
            shapes = liveShapes,
            content = content
        )
    }
}
