package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.Lyrics
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material.icons.rounded.Widgets
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.domain.model.AccentOption
import com.example.domain.model.AlbumArtStyle
import com.example.domain.model.AppPreferences
import com.example.domain.model.ArtTransitionStyle
import com.example.domain.model.GestureAction
import com.example.domain.model.GestureMap
import com.example.domain.model.IconStyleOption
import com.example.domain.model.ListDensityOption
import com.example.domain.model.LyricsAlignment
import com.example.domain.model.NowPlayingActionButton
import com.example.domain.model.NowPlayingBgStyle
import com.example.domain.model.SeekbarStyle
import com.example.domain.model.SkinConfig
import com.example.domain.model.TextColorMode
import com.example.domain.model.ThemeModeOption
import com.example.domain.model.VisualizerMode
import com.example.domain.model.WidgetLayoutOption
import com.example.domain.model.WidgetThemeOption
import com.example.ui.theme.AccentCrimson
import com.example.ui.theme.AccentElectricPurple
import com.example.ui.theme.AccentEmerald
import com.example.ui.theme.AccentVibrantBlue
import com.example.ui.theme.LocalReadableAccent
import com.example.ui.theme.LocalSkinConfig
import com.example.ui.theme.contrastRatio
import com.example.ui.theme.formatContrastBadge
import com.example.ui.theme.parseHexColorOrNull
import kotlin.math.roundToInt

@Composable
internal fun SettingsGroupCard(
    title: String,
    icon: ImageVector,
    content: @Composable ColumnScope.() -> Unit
) {
    val skin = LocalSkinConfig.current
    Card(
        shape = RoundedCornerShape(skin.cornerRadiusDp.coerceIn(8f, 28f).dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(icon, contentDescription = null, tint = LocalReadableAccent.current, modifier = Modifier.size(20.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text(title, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold), color = MaterialTheme.colorScheme.onSurface)
            }
            content()
        }
    }
}

@Composable
internal fun ToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(title, style = MaterialTheme.typography.titleSmall)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
internal fun LabeledSlider(
    label: String,
    valueText: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    steps: Int = 0,
    onValueChange: (Float) -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(label, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface)
            Text(valueText, style = MaterialTheme.typography.labelLarge, color = LocalReadableAccent.current)
        }
        Slider(value = value, onValueChange = onValueChange, valueRange = range, steps = steps)
    }
}

@Composable
internal fun ThemeAndSkinStudioCard(
    prefs: AppPreferences,
    onSetThemeMode: (ThemeModeOption) -> Unit,
    onSetAccentOption: (AccentOption) -> Unit,
    onSetNpBgStyle: (NowPlayingBgStyle) -> Unit,
    onUpdateSkin: ((SkinConfig) -> SkinConfig) -> Unit
) {
    val skin = prefs.skin
    var hexInput by remember(skin.customAccentHex) { mutableStateOf(skin.customAccentHex) }
    val parsedHex = remember(hexInput) { parseHexColorOrNull(hexInput) }

    SettingsGroupCard(title = "Look & Feel / Skin Studio", icon = Icons.Rounded.Palette) {
        Text("Theme Mode", style = MaterialTheme.typography.titleSmall)
        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            ThemeModeOption.entries.forEach { mode ->
                FilterChip(
                    selected = prefs.themeMode == mode,
                    onClick = { onSetThemeMode(mode) },
                    label = { Text(mode.label) }
                )
            }
        }

        Text("Accent Color", style = MaterialTheme.typography.titleSmall)
        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            AccentOption.entries.forEach { accent ->
                val swatch = when (accent) {
                    AccentOption.CYAN -> com.example.ui.theme.AccentCyan
                    AccentOption.VIBRANT_BLUE -> AccentVibrantBlue
                    AccentOption.PURPLE -> AccentElectricPurple
                    AccentOption.EMERALD -> AccentEmerald
                    AccentOption.CRIMSON -> AccentCrimson
                    AccentOption.DYNAMIC -> MaterialTheme.colorScheme.primary
                }
                FilterChip(
                    selected = skin.customAccentHex.isBlank() && prefs.accentOption == accent,
                    onClick = {
                        hexInput = ""
                        onUpdateSkin { it.copy(customAccentHex = "") }
                        onSetAccentOption(accent)
                    },
                    leadingIcon = {
                        Box(modifier = Modifier.size(12.dp).clip(CircleShape).background(swatch))
                    },
                    label = { Text(accent.label) }
                )
            }
        }

        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(
                value = hexInput,
                onValueChange = { raw ->
                    val trimmed = raw.take(9)
                    hexInput = trimmed
                    if (trimmed.isBlank() || parseHexColorOrNull(trimmed) != null) {
                        onUpdateSkin { it.copy(customAccentHex = trimmed.trim()) }
                    }
                },
                label = { Text("Custom HEX Accent (e.g. #2E7DFF)") },
                singleLine = true,
                modifier = Modifier.weight(1f).testTag("custom_hex_input")
            )
            if (parsedHex != null) {
                Box(modifier = Modifier.size(32.dp).clip(CircleShape).background(parsedHex))
            }
        }

        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        LabeledSlider(
            label = "Global Corner Radius",
            valueText = "${skin.cornerRadiusDp.roundToInt()} dp",
            value = skin.cornerRadiusDp,
            range = 4f..28f,
            onValueChange = { v -> onUpdateSkin { it.copy(cornerRadiusDp = v) } }
        )
        LabeledSlider(
            label = "UI Density Scale",
            valueText = String.format("%.2fx", skin.densityScale),
            value = skin.densityScale,
            range = 0.85f..1.20f,
            onValueChange = { v -> onUpdateSkin { it.copy(densityScale = v) } }
        )
        LabeledSlider(
            label = "Typography Scale",
            valueText = String.format("%.2fx", skin.fontScale),
            value = skin.fontScale,
            range = 0.85f..1.20f,
            onValueChange = { v -> onUpdateSkin { it.copy(fontScale = v) } }
        )

        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        Text(
            text = "Text & Readability",
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
            color = LocalReadableAccent.current
        )
        val liveRatio = contrastRatio(MaterialTheme.colorScheme.onSurface, MaterialTheme.colorScheme.surface)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Text Color Mode",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = MaterialTheme.colorScheme.primaryContainer
            ) {
                Text(
                    text = "Contrast ${formatContrastBadge(liveRatio)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                )
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            TextColorMode.entries.forEach { mode ->
                FilterChip(
                    selected = skin.textColorMode == mode,
                    onClick = { onUpdateSkin { it.copy(textColorMode = mode) } },
                    label = { Text(mode.label) },
                    modifier = Modifier.testTag("text_color_mode_${mode.name.lowercase()}")
                )
            }
        }

        if (skin.textColorMode == TextColorMode.CUSTOM_HEX) {
            var primaryTextHex by remember(skin.customPrimaryTextHex) { mutableStateOf(skin.customPrimaryTextHex) }
            var secondaryTextHex by remember(skin.customSecondaryTextHex) { mutableStateOf(skin.customSecondaryTextHex) }
            val parsedPrimary = remember(primaryTextHex) { parseHexColorOrNull(primaryTextHex) }
            val parsedSecondary = remember(secondaryTextHex) { parseHexColorOrNull(secondaryTextHex) }

            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = primaryTextHex,
                    onValueChange = { raw ->
                        val trimmed = raw.take(9)
                        primaryTextHex = trimmed
                        if (trimmed.isBlank() || parseHexColorOrNull(trimmed) != null) {
                            onUpdateSkin { it.copy(customPrimaryTextHex = trimmed.trim()) }
                        }
                    },
                    label = { Text("Primary Text HEX (e.g. #FFFFFF)") },
                    singleLine = true,
                    modifier = Modifier.weight(1f).testTag("custom_primary_text_hex_input")
                )
                if (parsedPrimary != null) {
                    Box(modifier = Modifier.size(32.dp).clip(CircleShape).background(parsedPrimary))
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = secondaryTextHex,
                    onValueChange = { raw ->
                        val trimmed = raw.take(9)
                        secondaryTextHex = trimmed
                        if (trimmed.isBlank() || parseHexColorOrNull(trimmed) != null) {
                            onUpdateSkin { it.copy(customSecondaryTextHex = trimmed.trim()) }
                        }
                    },
                    label = { Text("Secondary Text HEX (e.g. #CBD0DC)") },
                    singleLine = true,
                    modifier = Modifier.weight(1f).testTag("custom_secondary_text_hex_input")
                )
                if (parsedSecondary != null) {
                    Box(modifier = Modifier.size(32.dp).clip(CircleShape).background(parsedSecondary))
                }
            }
        }

        LabeledSlider(
            label = "Now Playing Scrim / Dimmer",
            valueText = "${(skin.npScrimOpacity * 100f).roundToInt()}%",
            value = skin.npScrimOpacity,
            range = 0f..0.85f,
            onValueChange = { v -> onUpdateSkin { it.copy(npScrimOpacity = v) } }
        )

        ToggleRow(
            title = "High-Contrast Text Boost",
            subtitle = "Strengthen secondary text contrast and add subtle backdrop pills behind Now Playing metadata for bright sunlight or vivid covers",
            checked = skin.highContrastTextBoost,
            onCheckedChange = { enabled -> onUpdateSkin { it.copy(highContrastTextBoost = enabled) } }
        )
    }
}

@Composable
internal fun NowPlayingLayoutCard(
    prefs: AppPreferences,
    onSetNpBgStyle: (NowPlayingBgStyle) -> Unit,
    onUpdateSkin: ((SkinConfig) -> SkinConfig) -> Unit
) {
    val skin = prefs.skin
    SettingsGroupCard(title = "Now Playing Layout & Visualizer", icon = Icons.Rounded.Tune) {
        Text("Album Art Style", style = MaterialTheme.typography.titleSmall)
        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            AlbumArtStyle.entries.forEach { style ->
                FilterChip(
                    selected = skin.albumArtStyle == style,
                    onClick = { onUpdateSkin { it.copy(albumArtStyle = style) } },
                    label = { Text(style.label) }
                )
            }
        }

        Text("Background Style", style = MaterialTheme.typography.titleSmall)
        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            NowPlayingBgStyle.entries.forEach { style ->
                FilterChip(
                    selected = prefs.nowPlayingBgStyle == style,
                    onClick = { onSetNpBgStyle(style) },
                    label = { Text(style.label) }
                )
            }
        }

        Text("Album Art Transition", style = MaterialTheme.typography.titleSmall)
        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            ArtTransitionStyle.entries.forEach { style ->
                FilterChip(
                    selected = skin.artTransitionStyle == style,
                    onClick = { onUpdateSkin { it.copy(artTransitionStyle = style) } },
                    label = { Text(style.label) }
                )
            }
        }

        ToggleRow(
            title = "Pro Buttons Transport Layout",
            subtitle = "Compact Poweramp-style row with quick seek ±10s and skip buttons",
            checked = skin.proButtonsLayout,
            onCheckedChange = { v -> onUpdateSkin { it.copy(proButtonsLayout = v) } }
        )

        Text("Seekbar Style", style = MaterialTheme.typography.titleSmall)
        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            SeekbarStyle.entries.forEach { style ->
                FilterChip(
                    selected = skin.seekbarStyle == style,
                    onClick = { onUpdateSkin { it.copy(seekbarStyle = style) } },
                    label = { Text(style.label) }
                )
            }
        }

        if (skin.seekbarStyle != SeekbarStyle.THIN_LINE) {
            LabeledSlider(
                label = "Seekbar Thickness",
                valueText = "${skin.seekbarThicknessDp.roundToInt()} dp",
                value = skin.seekbarThicknessDp,
                range = 4f..18f,
                onValueChange = { v -> onUpdateSkin { it.copy(seekbarThicknessDp = v) } }
            )
            LabeledSlider(
                label = "Seekbar Corner Radius",
                valueText = "${skin.seekbarCornerRadiusDp.roundToInt()} dp",
                value = skin.seekbarCornerRadiusDp,
                range = 2f..20f,
                onValueChange = { v -> onUpdateSkin { it.copy(seekbarCornerRadiusDp = v) } }
            )
        }

        Text("Icon Style", style = MaterialTheme.typography.titleSmall)
        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            IconStyleOption.entries.forEach { style ->
                FilterChip(
                    selected = skin.iconStyle == style,
                    onClick = { onUpdateSkin { it.copy(iconStyle = style) } },
                    label = { Text(style.label) }
                )
            }
        }

        Text("Real-Time Visualizer", style = MaterialTheme.typography.titleSmall)
        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            VisualizerMode.entries.forEach { mode ->
                FilterChip(
                    selected = skin.visualizerMode == mode,
                    onClick = { onUpdateSkin { it.copy(visualizerMode = mode) } },
                    label = { Text(mode.label) }
                )
            }
        }

        if (skin.visualizerMode != VisualizerMode.OFF) {
            LabeledSlider(
                label = "Visualizer Opacity",
                valueText = "${(skin.visualizerOpacity * 100).roundToInt()}%",
                value = skin.visualizerOpacity,
                range = 0.15f..1.0f,
                onValueChange = { v -> onUpdateSkin { it.copy(visualizerOpacity = v) } }
            )
            LabeledSlider(
                label = "Visualizer Fade",
                valueText = "${(skin.visualizerFade * 100).roundToInt()}%",
                value = skin.visualizerFade,
                range = 0.2f..1.0f,
                onValueChange = { v -> onUpdateSkin { it.copy(visualizerFade = v) } }
            )
        }

        ToggleRow(
            title = "Hi-Res Signal Path Badge",
            subtitle = "Show codec, sample rate, bit-depth & output route pill on Now Playing",
            checked = skin.showSignalPathBadge,
            onCheckedChange = { v -> onUpdateSkin { it.copy(showSignalPathBadge = v) } }
        )

        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        Text("Action Buttons (Order & Visibility)", style = MaterialTheme.typography.titleSmall)
        skin.npButtonOrder.forEachIndexed { idx, btn ->
            val visible = btn in skin.npVisibleButtons
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(
                    btn.label,
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (visible) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f)
                )
                IconButton(
                    onClick = {
                        val next = skin.npVisibleButtons.toMutableSet()
                        if (visible && next.size > 1) next.remove(btn) else next.add(btn)
                        onUpdateSkin { it.copy(npVisibleButtons = next) }
                    }
                ) {
                    Icon(
                        imageVector = if (visible) Icons.Rounded.Visibility else Icons.Rounded.VisibilityOff,
                        contentDescription = if (visible) "Hide ${btn.label}" else "Show ${btn.label}"
                    )
                }
                IconButton(
                    enabled = idx > 0,
                    onClick = {
                        val next = skin.npButtonOrder.toMutableList()
                        val item = next.removeAt(idx)
                        next.add(idx - 1, item)
                        onUpdateSkin { it.copy(npButtonOrder = next) }
                    }
                ) {
                    Icon(Icons.Rounded.KeyboardArrowUp, contentDescription = "Move up")
                }
                IconButton(
                    enabled = idx < skin.npButtonOrder.lastIndex,
                    onClick = {
                        val next = skin.npButtonOrder.toMutableList()
                        val item = next.removeAt(idx)
                        next.add(idx + 1, item)
                        onUpdateSkin { it.copy(npButtonOrder = next) }
                    }
                ) {
                    Icon(Icons.Rounded.KeyboardArrowDown, contentDescription = "Move down")
                }
            }
        }
    }
}

@Composable
internal fun LibraryGridAndMetadataCard(
    skin: SkinConfig,
    onUpdateSkin: ((SkinConfig) -> SkinConfig) -> Unit
) {
    SettingsGroupCard(title = "Library List & Grid", icon = Icons.Rounded.Tune) {
        Text("Album Grid Columns", style = MaterialTheme.typography.titleSmall)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(2, 3, 4).forEach { cols ->
                FilterChip(
                    selected = skin.gridColumns == cols,
                    onClick = { onUpdateSkin { it.copy(gridColumns = cols) } },
                    label = { Text("$cols Columns") }
                )
            }
        }
        Text("Track Row Density", style = MaterialTheme.typography.titleSmall)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            ListDensityOption.entries.forEach { d ->
                FilterChip(
                    selected = skin.listDensity == d,
                    onClick = { onUpdateSkin { it.copy(listDensity = d) } },
                    label = { Text(d.label) }
                )
            }
        }
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        ToggleRow("Show Format Badge", "Display FLAC / WAV / ALAC / OPUS pill", skin.showFormatBadge) { v ->
            onUpdateSkin { it.copy(showFormatBadge = v) }
        }
        ToggleRow("Show Bitrate", "Include kbps in track subtitle", skin.showBitrateInList) { v ->
            onUpdateSkin { it.copy(showBitrateInList = v) }
        }
        ToggleRow("Show Duration", "Include track length in subtitle", skin.showDurationInList) { v ->
            onUpdateSkin { it.copy(showDurationInList = v) }
        }
        ToggleRow("Show Release Year", "Display album year when tagged", skin.showYearInList) { v ->
            onUpdateSkin { it.copy(showYearInList = v) }
        }
        ToggleRow("Show Folder / File Path", "Include parent folder path in track list metadata", skin.showPathInList) { v ->
            onUpdateSkin { it.copy(showPathInList = v) }
        }
        ToggleRow("Hierarchical Folder Browser", "Group Folders tab by nested parent directory tree", skin.folderHierarchyMode) { v ->
            onUpdateSkin { it.copy(folderHierarchyMode = v) }
        }
    }
}

@Composable
internal fun LyricsAndWidgetCards(
    skin: SkinConfig,
    onUpdateSkin: ((SkinConfig) -> SkinConfig) -> Unit
) {
    SettingsGroupCard(title = "Synced Lyrics Customizer", icon = Icons.Rounded.Lyrics) {
        LabeledSlider(
            label = "Lyrics Font Size",
            valueText = "${skin.lyricsFontSizeSp.roundToInt()} sp",
            value = skin.lyricsFontSizeSp,
            range = 13f..28f,
            onValueChange = { v -> onUpdateSkin { it.copy(lyricsFontSizeSp = v) } }
        )
        Text("Text Alignment", style = MaterialTheme.typography.titleSmall)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            LyricsAlignment.entries.forEach { align ->
                FilterChip(
                    selected = skin.lyricsAlignment == align,
                    onClick = { onUpdateSkin { it.copy(lyricsAlignment = align) } },
                    label = { Text(align.label) }
                )
            }
        }
        LabeledSlider(
            label = "Global Sync Offset",
            valueText = "${if (skin.lyricsOffsetMs >= 0) "+" else ""}${skin.lyricsOffsetMs} ms",
            value = skin.lyricsOffsetMs.toFloat(),
            range = -1000f..1000f,
            onValueChange = { v -> onUpdateSkin { it.copy(lyricsOffsetMs = (v / 50f).roundToInt() * 50) } }
        )
    }

    SettingsGroupCard(title = "Home Screen Widget Style", icon = Icons.Rounded.Widgets) {
        Text("Widget Theme", style = MaterialTheme.typography.titleSmall)
        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            WidgetThemeOption.entries.forEach { theme ->
                FilterChip(
                    selected = skin.widgetTheme == theme,
                    onClick = { onUpdateSkin { it.copy(widgetTheme = theme) } },
                    label = { Text(theme.label) }
                )
            }
        }
        LabeledSlider(
            label = "Background Opacity",
            valueText = "${(skin.widgetAlpha * 100).roundToInt()}%",
            value = skin.widgetAlpha,
            range = 0.2f..1.0f,
            onValueChange = { v -> onUpdateSkin { it.copy(widgetAlpha = v) } }
        )
        LabeledSlider(
            label = "Widget Corner Radius",
            valueText = "${skin.widgetCornerRadiusDp.roundToInt()} dp",
            value = skin.widgetCornerRadiusDp,
            range = 0f..32f,
            onValueChange = { v -> onUpdateSkin { it.copy(widgetCornerRadiusDp = v) } }
        )
        Text("Widget Layout", style = MaterialTheme.typography.titleSmall)
        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            WidgetLayoutOption.entries.forEach { layout ->
                FilterChip(
                    selected = skin.widgetLayout == layout,
                    onClick = { onUpdateSkin { it.copy(widgetLayout = layout) } },
                    label = { Text(layout.label) }
                )
            }
        }
        var widgetHex by remember(skin.widgetAccentHex) { mutableStateOf(skin.widgetAccentHex) }
        val widgetParsed = remember(widgetHex) { parseHexColorOrNull(widgetHex) }
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(
                value = widgetHex,
                onValueChange = { raw ->
                    val trimmed = raw.take(9)
                    widgetHex = trimmed
                    if (trimmed.isBlank() || parseHexColorOrNull(trimmed) != null) {
                        onUpdateSkin { it.copy(widgetAccentHex = trimmed.trim()) }
                    }
                },
                label = { Text("Widget Accent HEX (optional)") },
                singleLine = true,
                modifier = Modifier.weight(1f)
            )
            if (widgetParsed != null) {
                Box(modifier = Modifier.size(28.dp).clip(CircleShape).background(widgetParsed))
            }
        }
    }
}

@Composable
internal fun GestureMapperCard(
    gestures: GestureMap,
    onUpdateGestures: ((GestureMap) -> GestureMap) -> Unit
) {
    SettingsGroupCard(title = "Custom Gesture Mapper", icon = Icons.Rounded.TouchApp) {
        Text("Album Art Gestures", style = MaterialTheme.typography.titleSmall, color = LocalReadableAccent.current)
        GestureSelectorRow("Swipe Left", gestures.artSwipeLeft) { a -> onUpdateGestures { it.copy(artSwipeLeft = a) } }
        GestureSelectorRow("Swipe Right", gestures.artSwipeRight) { a -> onUpdateGestures { it.copy(artSwipeRight = a) } }
        GestureSelectorRow("Swipe Up", gestures.artSwipeUp) { a -> onUpdateGestures { it.copy(artSwipeUp = a) } }
        GestureSelectorRow("Swipe Down", gestures.artSwipeDown) { a -> onUpdateGestures { it.copy(artSwipeDown = a) } }
        GestureSelectorRow("Double Tap", gestures.artDoubleTap) { a -> onUpdateGestures { it.copy(artDoubleTap = a) } }
        GestureSelectorRow("Long Press", gestures.artLongPress) { a -> onUpdateGestures { it.copy(artLongPress = a) } }

        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        Text("Mini Player Gestures", style = MaterialTheme.typography.titleSmall, color = LocalReadableAccent.current)
        GestureSelectorRow("Swipe Left", gestures.miniSwipeLeft) { a -> onUpdateGestures { it.copy(miniSwipeLeft = a) } }
        GestureSelectorRow("Swipe Right", gestures.miniSwipeRight) { a -> onUpdateGestures { it.copy(miniSwipeRight = a) } }
        GestureSelectorRow("Swipe Up", gestures.miniSwipeUp) { a -> onUpdateGestures { it.copy(miniSwipeUp = a) } }
        GestureSelectorRow("Swipe Down", gestures.miniSwipeDown) { a -> onUpdateGestures { it.copy(miniSwipeDown = a) } }
        GestureSelectorRow("Double Tap", gestures.miniDoubleTap) { a -> onUpdateGestures { it.copy(miniDoubleTap = a) } }
        GestureSelectorRow("Long Press", gestures.miniLongPress) { a -> onUpdateGestures { it.copy(miniLongPress = a) } }
    }
}

@Composable
private fun GestureSelectorRow(
    triggerLabel: String,
    selected: GestureAction,
    onSelect: (GestureAction) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(triggerLabel, style = MaterialTheme.typography.bodyMedium)
        Box {
            OutlinedButton(
                onClick = { expanded = true },
                shape = RoundedCornerShape(16.dp)
            ) {
                Text(selected.label, style = MaterialTheme.typography.labelMedium)
            }
            DropdownMenu(
                expanded = expanded,
                onDismissRequest = { expanded = false },
                containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
            ) {
                GestureAction.entries.forEach { action ->
                    DropdownMenuItem(
                        text = {
                            Text(
                                action.label,
                                color = if (action == selected) MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.onSurface
                            )
                        },
                        onClick = {
                            onSelect(action)
                            expanded = false
                        }
                    )
                }
            }
        }
    }
}
