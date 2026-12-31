package com.example.ui.screens

import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.domain.model.AccentOption
import com.example.domain.model.AppFontFamily
import com.example.domain.model.AppPreferences
import com.example.domain.model.BgCropMode
import com.example.domain.model.ColorBlindPalette
import com.example.domain.model.NowPlayingBgStyle
import com.example.domain.model.SkinConfig
import com.example.domain.model.SkinSlotInfo
import com.example.domain.model.StudioConfig
import com.example.domain.model.SurfaceElevationStyle
import com.example.domain.model.SystemBarTintMode
import com.example.domain.model.ThemeModeOption
import com.example.ui.components.CustomGalleryBackdropLayer
import com.example.ui.theme.LocalReadableAccent
import com.example.ui.theme.contrastRatio
import com.example.ui.theme.formatContrastBadge

@Composable
internal fun SettingsMenuLookThemeScreen(
    prefs: AppPreferences,
    skinSlots: List<SkinSlotInfo>,
    highlightId: String?,
    listState: LazyListState,
    onBack: () -> Unit,
    onSetThemeMode: (ThemeModeOption) -> Unit,
    onSetAccentOption: (AccentOption) -> Unit,
    onSetNpBgStyle: (NowPlayingBgStyle) -> Unit,
    onUpdateSkin: ((SkinConfig) -> SkinConfig) -> Unit,
    onUpdateStudio: ((StudioConfig) -> StudioConfig) -> Unit = {},
    onPickGalleryBg: (Uri) -> Unit,
    onClearGalleryBg: () -> Unit,
    onSaveSkinSlot: (Int, String) -> Unit,
    onApplySkinSlot: (Int) -> Unit,
    onDeleteSkinSlot: (Int) -> Unit,
    onSwitchLauncherIcon: (com.example.domain.model.LauncherIconStyle) -> Unit = {},
    onResetSection: () -> Unit
) {
    val skin = prefs.skin
    val itemKeys = listOf(
        "preview", "m1_theme_mode", "m1_bg_picker", "m1_bg_sat_con",
        "m1_np_backdrop", "m1_accent", "m1_text_readability",
        "m1_surface_style", "m1_font_family", "m1_sys_bar_tint", "m1_skin_slots"
    )
    LaunchedEffect(highlightId) {
        val target = itemKeys.indexOfFirst { it == highlightId || (highlightId in listOf("m1_bg_crop", "m1_bg_blur", "m1_bg_dim") && it == "m1_bg_picker") || (highlightId in listOf("m1_corner_radius", "m1_icon_style") && it == "m1_surface_style") || (highlightId == "m1_density_scale" && it == "m1_font_family") }
        if (target >= 0) listState.animateScrollToItem(target)
    }

    OneUiSubpageScaffold(
        menu = SettingsMenuId.LOOK_THEME,
        onBack = onBack,
        onResetSection = onResetSection,
        listState = listState
    ) {
        item(key = "preview") {
            ThemeLivePreviewCard(prefs = prefs)
        }

        item(key = "m1_launcher_icon") {
            AppIconAndThemeIconsCard(
                studio = prefs.studio,
                skin = skin,
                onSwitchLauncherIcon = onSwitchLauncherIcon,
                onUpdateSkin = onUpdateSkin
            )
        }

        item(key = "m1_theme_mode") {
            OneUiSectionHeader("Theme & Palette")
            Spacer(modifier = Modifier.height(4.dp))
            OneUiHighlightCard(highlighted = highlightId == "m1_theme_mode") {
                OneUiChipSelectorRow(
                    label = "Theme Mode",
                    options = ThemeModeOption.entries.map { it.label },
                    selectedIndex = ThemeModeOption.entries.indexOf(prefs.themeMode),
                    onSelect = { onSetThemeMode(ThemeModeOption.entries[it]) }
                )
            }
        }

        item(key = "m1_bg_picker") {
            OneUiSectionHeader("Wallpaper & Background")
            Spacer(modifier = Modifier.height(4.dp))
            OneUiHighlightCard(highlighted = highlightId in listOf("m1_bg_picker", "m1_bg_crop", "m1_bg_blur", "m1_bg_dim")) {
                GalleryBackgroundAndSkinsCard(
                    skin = skin,
                    skinSlots = skinSlots,
                    onUpdateSkin = onUpdateSkin,
                    onPickGalleryBg = onPickGalleryBg,
                    onClearGalleryBg = onClearGalleryBg,
                    onSaveSkinSlot = onSaveSkinSlot,
                    onApplySkinSlot = onApplySkinSlot,
                    onDeleteSkinSlot = onDeleteSkinSlot
                )
                OneUiChipSelectorRow(
                    label = "Wallpaper Crop & Scale",
                    options = BgCropMode.entries.map { it.label },
                    selectedIndex = BgCropMode.entries.indexOf(skin.bgCropMode),
                    onSelect = { idx -> onUpdateSkin { it.copy(bgCropMode = BgCropMode.entries[idx]) } }
                )
            }
        }

        item(key = "m1_bg_sat_con") {
            OneUiHighlightCard(highlighted = highlightId == "m1_bg_sat_con") {
                OneUiSliderRow(
                    label = "Background Contrast",
                    valueText = "${(skin.bgContrast * 100).toInt()}%",
                    value = skin.bgContrast,
                    range = 0.6f..1.8f,
                    onValueChange = { v -> onUpdateSkin { it.copy(bgContrast = v) } }
                )
                OneUiSliderRow(
                    label = "Background Saturation",
                    valueText = "${(skin.bgSaturation * 100).toInt()}%",
                    value = skin.bgSaturation,
                    range = 0f..2f,
                    onValueChange = { v -> onUpdateSkin { it.copy(bgSaturation = v) } }
                )
            }
        }

        item(key = "m1_np_backdrop") {
            OneUiHighlightCard(highlighted = highlightId == "m1_np_backdrop") {
                OneUiChipSelectorRow(
                    label = "Now Playing Backdrop Source",
                    options = NowPlayingBgStyle.entries.map { it.label },
                    selectedIndex = NowPlayingBgStyle.entries.indexOf(prefs.nowPlayingBgStyle),
                    onSelect = { onSetNpBgStyle(NowPlayingBgStyle.entries[it]) }
                )
            }
        }

        item(key = "m1_accent") {
            OneUiHighlightCard(highlighted = highlightId in listOf("m1_accent", "m1_text_readability")) {
                ThemeAndSkinStudioCard(
                    prefs = prefs,
                    onSetThemeMode = onSetThemeMode,
                    onSetAccentOption = onSetAccentOption,
                    onSetNpBgStyle = onSetNpBgStyle,
                    onUpdateSkin = onUpdateSkin
                )
            }
        }

        item(key = "m1_surface_style") {
            OneUiSectionHeader("Surfaces & Geometry")
            Spacer(modifier = Modifier.height(4.dp))
            OneUiHighlightCard(highlighted = highlightId in listOf("m1_surface_style", "m1_corner_radius", "m1_icon_style")) {
                OneUiChipSelectorRow(
                    label = "Surface & Elevation Style",
                    options = SurfaceElevationStyle.entries.map { it.label },
                    selectedIndex = SurfaceElevationStyle.entries.indexOf(skin.surfaceElevationStyle),
                    onSelect = { idx ->
                        onUpdateSkin { it.copy(surfaceElevationStyle = SurfaceElevationStyle.entries[idx]) }
                    }
                )
                if (skin.surfaceElevationStyle == SurfaceElevationStyle.GLASS) {
                    FallbackBadge("Glassmorphism automatically keeps text contrast ≥ 4.5:1")
                }
            }
        }

        item(key = "m1_font_family") {
            OneUiSectionHeader("Typography & Chrome")
            Spacer(modifier = Modifier.height(4.dp))
            OneUiHighlightCard(highlighted = highlightId in listOf("m1_font_family", "m1_density_scale")) {
                Text(
                    "Bundled Font Family",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    AppFontFamily.entries.forEach { family ->
                        FilterChip(
                            selected = skin.appFontFamily == family,
                            onClick = { onUpdateSkin { it.copy(appFontFamily = family) } },
                            label = { Text(family.label) }
                        )
                    }
                }
                OneUiSliderRow(
                    label = "UI Density Scale",
                    valueText = String.format("%.2fx", skin.densityScale),
                    value = skin.densityScale,
                    range = 0.85f..1.20f,
                    onValueChange = { v -> onUpdateSkin { it.copy(densityScale = v) } }
                )
            }
        }

        item(key = "m1_sys_bar_tint") {
            OneUiHighlightCard(highlighted = highlightId == "m1_sys_bar_tint") {
                OneUiChipSelectorRow(
                    label = "Status & Navigation Bar Tint",
                    options = SystemBarTintMode.entries.map { it.label },
                    selectedIndex = SystemBarTintMode.entries.indexOf(skin.systemBarTintMode),
                    onSelect = { idx ->
                        onUpdateSkin { it.copy(systemBarTintMode = SystemBarTintMode.entries[idx]) }
                    }
                )
            }
        }

        item(key = "m1_visual_comfort") {
            OneUiSectionHeader("Visual Comfort, Ambient & Accessibility")
            Spacer(modifier = Modifier.height(4.dp))
            OneUiHighlightCard(highlighted = highlightId == "m1_visual_comfort") {
                OneUiToggleRow("Tempo-Drifting Mesh Gradient", "Subtle living gradient backdrop synced to playback", prefs.studio.meshGradientDriftEnabled) { v -> onUpdateStudio { it.copy(meshGradientDriftEnabled = v) } }
                OneUiToggleRow("After-Sunset Warm Shift", "Apply gentle amber warmth after 7 PM", prefs.studio.sunsetColorTempShiftEnabled) { v -> onUpdateStudio { it.copy(sunsetColorTempShiftEnabled = v) } }
                OneUiToggleRow("OLED Pixel-Shift Guard", "Nudge static Desk Clock & controls to protect OLED", prefs.studio.oledPixelShiftGuardEnabled) { v -> onUpdateStudio { it.copy(oledPixelShiftGuardEnabled = v) } }
                OneUiToggleRow("2×2 Collage Covers", "Show mini cover mosaics for playlists & folders", prefs.studio.collageCoversEnabled) { v -> onUpdateStudio { it.copy(collageCoversEnabled = v) } }
                OneUiChipSelectorRow(
                    label = "Color-Blind Palette",
                    options = ColorBlindPalette.entries.map { it.label },
                    selectedIndex = ColorBlindPalette.entries.indexOf(prefs.studio.colorBlindPalette),
                    onSelect = { i -> onUpdateStudio { it.copy(colorBlindPalette = ColorBlindPalette.entries[i]) } }
                )
            }
        }
    }
}

@Composable
private fun ThemeLivePreviewCard(prefs: AppPreferences) {
    val skin = prefs.skin
    val radius = skin.cornerRadiusDp.coerceIn(8f, 28f).dp
    val ratio = contrastRatio(MaterialTheme.colorScheme.onSurface, MaterialTheme.colorScheme.surface)
    Surface(
        shape = RoundedCornerShape(radius),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 2.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Box(modifier = Modifier.fillMaxWidth().height(112.dp)) {
            if (skin.customBgUri.isNotBlank()) {
                CustomGalleryBackdropLayer(
                    skin = skin,
                    allowRealTimeBlur = prefs.ramTier.allowRealTimeBlur
                )
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp)
                    .align(Alignment.Center),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(52.dp)
                        .clip(RoundedCornerShape((radius.value * 0.6f).dp))
                        .background(MaterialTheme.colorScheme.primaryContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.MusicNote,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.size(26.dp)
                    )
                }
                Spacer(modifier = Modifier.width(14.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Live Preview · ${skin.appFontFamily.label}",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "${prefs.themeMode.label} · ${skin.surfaceElevationStyle.label}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = formatContrastBadge(ratio),
                        style = MaterialTheme.typography.labelSmall,
                        color = LocalReadableAccent.current
                    )
                }
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(40.dp).clickable { }
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            Icons.Rounded.PlayArrow,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
            }
        }
    }
}
