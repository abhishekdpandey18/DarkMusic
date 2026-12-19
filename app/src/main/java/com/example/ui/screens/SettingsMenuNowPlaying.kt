package com.example.ui.screens

import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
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
import com.example.domain.model.AlbumArtStyle
import com.example.domain.model.AppPreferences
import com.example.domain.model.KeepScreenOnMode
import com.example.domain.model.NowPlayingBgStyle
import com.example.domain.model.NowPlayingLayoutPreset
import com.example.domain.model.PhysicalDeckSkin
import com.example.domain.model.PlayButtonShape
import com.example.domain.model.SeekbarThumbStyle
import com.example.domain.model.SkinConfig
import com.example.domain.model.StudioConfig
import com.example.domain.model.TitleMarqueeMode
import com.example.domain.model.VinylRpm
import com.example.ui.theme.LocalReadableAccent
import androidx.compose.material3.OutlinedButton

@Composable
internal fun SettingsMenuNowPlayingScreen(
    prefs: AppPreferences,
    highlightId: String?,
    listState: LazyListState,
    onBack: () -> Unit,
    onSetNpBgStyle: (NowPlayingBgStyle) -> Unit,
    onUpdateSkin: ((SkinConfig) -> SkinConfig) -> Unit,
    onUpdateStudio: ((StudioConfig) -> StudioConfig) -> Unit = {},
    onOpenStandMode: () -> Unit = {},
    onResetSection: () -> Unit
) {
    val skin = prefs.skin
    val keys = listOf("preview", "m2_layout_preset", "m2_vinyl", "m2_waveform", "m2_play_button", "m2_meta_badges", "m2_legacy", "m2_keep_screen")
    LaunchedEffect(highlightId) {
        val mapped = when (highlightId) {
            "m2_art_style", "m2_art_transition", "m2_seekbar_style", "m2_action_buttons",
            "m2_visualizer_mode", "m2_viz_opacity", "m2_pro_buttons" -> "m2_legacy"
            "m2_art_glow" -> "m2_vinyl"
            "m2_seekbar_thumb" -> "m2_waveform"
            "m2_marquee" -> "m2_meta_badges"
            else -> highlightId
        }
        val idx = keys.indexOf(mapped)
        if (idx >= 0) listState.animateScrollToItem(idx)
    }

    OneUiSubpageScaffold(
        menu = SettingsMenuId.NOW_PLAYING,
        onBack = onBack,
        onResetSection = onResetSection,
        listState = listState
    ) {
        item(key = "preview") {
            NowPlayingLivePreviewCard(skin = skin)
        }

        item(key = "m2_layout_preset") {
            OneUiSectionHeader("Layout & Artwork")
            Spacer(modifier = Modifier.height(4.dp))
            OneUiHighlightCard(highlighted = highlightId == "m2_layout_preset") {
                OneUiChipSelectorRow(
                    label = "Layout Preset",
                    options = NowPlayingLayoutPreset.entries.map { it.label },
                    selectedIndex = NowPlayingLayoutPreset.entries.indexOf(skin.npLayoutPreset),
                    onSelect = { i -> onUpdateSkin { it.copy(npLayoutPreset = NowPlayingLayoutPreset.entries[i]) } }
                )
            }
        }

        item(key = "m2_vinyl") {
            OneUiHighlightCard(highlighted = highlightId in listOf("m2_vinyl", "m2_art_glow")) {
                OneUiChipSelectorRow(
                    label = "Vinyl Spin Speed",
                    options = VinylRpm.entries.map { it.label },
                    selectedIndex = VinylRpm.entries.indexOf(skin.vinylRpm),
                    onSelect = { i -> onUpdateSkin { it.copy(vinylRpm = VinylRpm.entries[i]) } }
                )
                OneUiToggleRow(
                    title = "Vinyl Smooth Pause Deceleration",
                    subtitle = "Gradually slows the turntable instead of stopping abruptly",
                    checked = skin.vinylPauseDeceleration,
                    onCheckedChange = { v -> onUpdateSkin { it.copy(vinylPauseDeceleration = v) } }
                )
                OneUiSliderRow(
                    label = "Album Art Shadow Glow",
                    valueText = "${(skin.artShadowGlow * 100).toInt()}%",
                    value = skin.artShadowGlow,
                    range = 0f..1f,
                    onValueChange = { v -> onUpdateSkin { it.copy(artShadowGlow = v) } }
                )
            }
        }

        item(key = "m2_waveform") {
            OneUiSectionHeader("Seekbar & Waveform")
            Spacer(modifier = Modifier.height(4.dp))
            OneUiHighlightCard(highlighted = highlightId in listOf("m2_waveform", "m2_seekbar_thumb")) {
                OneUiChipSelectorRow(
                    label = "Seekbar Thumb Style",
                    options = SeekbarThumbStyle.entries.map { it.label },
                    selectedIndex = SeekbarThumbStyle.entries.indexOf(skin.seekbarThumbStyle),
                    onSelect = { i -> onUpdateSkin { it.copy(seekbarThumbStyle = SeekbarThumbStyle.entries[i]) } }
                )
                OneUiSliderRow(
                    label = "Waveform Detail (Bars)",
                    valueText = "${skin.waveformDetail}",
                    value = skin.waveformDetail.toFloat(),
                    range = 24f..96f,
                    onValueChange = { v -> onUpdateSkin { it.copy(waveformDetail = v.toInt()) } }
                )
                OneUiSliderRow(
                    label = "Waveform Smoothing",
                    valueText = "${(skin.waveformSmoothing * 100).toInt()}%",
                    value = skin.waveformSmoothing,
                    range = 0f..1f,
                    onValueChange = { v -> onUpdateSkin { it.copy(waveformSmoothing = v) } }
                )
                OneUiToggleRow(
                    title = "Accent Played Waveform",
                    subtitle = "Highlight elapsed audio bars with the active theme accent",
                    checked = skin.waveformPlayedAccent,
                    onCheckedChange = { v -> onUpdateSkin { it.copy(waveformPlayedAccent = v) } }
                )
            }
        }

        item(key = "m2_play_button") {
            OneUiSectionHeader("Controls")
            Spacer(modifier = Modifier.height(4.dp))
            OneUiHighlightCard(highlighted = highlightId == "m2_play_button") {
                OneUiChipSelectorRow(
                    label = "Play/Pause Button Shape",
                    options = PlayButtonShape.entries.map { it.label },
                    selectedIndex = PlayButtonShape.entries.indexOf(skin.playButtonShape),
                    onSelect = { i -> onUpdateSkin { it.copy(playButtonShape = PlayButtonShape.entries[i]) } }
                )
                OneUiSliderRow(
                    label = "Play/Pause Button Scale",
                    valueText = "${(skin.playButtonScale * 100).toInt()}%",
                    value = skin.playButtonScale,
                    range = 0.8f..1.3f,
                    onValueChange = { v -> onUpdateSkin { it.copy(playButtonScale = v) } }
                )
            }
        }

        item(key = "m2_meta_badges") {
            OneUiSectionHeader("Badges & Title")
            Spacer(modifier = Modifier.height(4.dp))
            OneUiHighlightCard(highlighted = highlightId in listOf("m2_meta_badges", "m2_marquee")) {
                OneUiToggleRow("Show Sample Rate Badge", "Display 44.1 / 48 / 96 kHz pill", skin.showSampleRateBadge) { v -> onUpdateSkin { it.copy(showSampleRateBadge = v) } }
                OneUiToggleRow("Show Bit Depth Badge", "Display 16-bit / 24-bit indicator", skin.showBitDepthBadge) { v -> onUpdateSkin { it.copy(showBitDepthBadge = v) } }
                OneUiToggleRow("Show Track Number Badge", "Display #01 album track index", skin.showTrackNumberBadge) { v -> onUpdateSkin { it.copy(showTrackNumberBadge = v) } }
                OneUiChipSelectorRow(
                    label = "Title Marquee Behavior",
                    options = TitleMarqueeMode.entries.map { it.label },
                    selectedIndex = TitleMarqueeMode.entries.indexOf(skin.titleMarqueeMode),
                    onSelect = { i -> onUpdateSkin { it.copy(titleMarqueeMode = TitleMarqueeMode.entries[i]) } }
                )
            }
        }

        item(key = "m2_legacy") {
            NowPlayingLayoutCard(
                prefs = prefs,
                onSetNpBgStyle = onSetNpBgStyle,
                onUpdateSkin = onUpdateSkin
            )
        }

        item(key = "m2_keep_screen") {
            OneUiHighlightCard(highlighted = highlightId == "m2_keep_screen") {
                OneUiChipSelectorRow(
                    label = "Keep Screen On (Now Playing)",
                    options = KeepScreenOnMode.entries.map { it.label },
                    selectedIndex = KeepScreenOnMode.entries.indexOf(skin.keepScreenOnMode),
                    onSelect = { i -> onUpdateSkin { it.copy(keepScreenOnMode = KeepScreenOnMode.entries[i]) } }
                )
            }
        }

        item(key = "m2_decks_physics") {
            OneUiSectionHeader("Physical Deck Skins, Haptics & Stand Mode")
            Spacer(modifier = Modifier.height(4.dp))
            OneUiHighlightCard(highlighted = highlightId == "m2_decks_physics") {
                OneUiChipSelectorRow(
                    label = "Physical Deck Skin",
                    options = PhysicalDeckSkin.entries.map { it.label },
                    selectedIndex = PhysicalDeckSkin.entries.indexOf(prefs.studio.physicalDeckSkin),
                    onSelect = { i -> onUpdateStudio { it.copy(physicalDeckSkin = PhysicalDeckSkin.entries[i]) } }
                )
                OneUiToggleRow("3D Parallax Card Tilt", "Subtle gyroscope tilt on Now Playing artwork", prefs.studio.parallaxTiltEnabled) { v -> onUpdateStudio { it.copy(parallaxTiltEnabled = v) } }
                OneUiToggleRow("Interactive Lyric-Card Flip", "Flip artwork to inspect sleeve liner notes", prefs.studio.lyricCardFlipEnabled) { v -> onUpdateStudio { it.copy(lyricCardFlipEnabled = v) } }
                OneUiToggleRow("Micro-Haptic Scrubber Ticks", "Crisp feedback ticks while scrubbing & jumping lyrics", prefs.studio.microHapticScrubberEnabled) { v -> onUpdateStudio { it.copy(microHapticScrubberEnabled = v) } }
                OneUiToggleRow("Beat-Synced Pulse Haptics", "Ultra-light haptic thump on sub-80 Hz bass peaks", prefs.studio.beatPulseHapticsEnabled) { v -> onUpdateStudio { it.copy(beatPulseHapticsEnabled = v) } }
                OneUiToggleRow("Rotary Knob Detent Snap", "Haptic click when EQ knobs cross 0 dB / center", prefs.studio.rotaryDetentSnapEnabled) { v -> onUpdateStudio { it.copy(rotaryDetentSnapEnabled = v) } }
                OneUiToggleRow("Edge-Pull Quick Scrub", "Slide screen edge for precision 1s/mm scrubbing", prefs.studio.edgePullQuickScrubEnabled) { v -> onUpdateStudio { it.copy(edgePullQuickScrubEnabled = v) } }
                OneUiToggleRow("Pocket-Guard Touch Shield", "Proximity sensor lock preventing pocket skips", prefs.studio.pocketGuardShieldEnabled) { v -> onUpdateStudio { it.copy(pocketGuardShieldEnabled = v) } }
                OneUiToggleRow("Camera-Cutout Visualizer Ring", "Subtle glowing progress ring near front camera", prefs.studio.cameraCutoutRingEnabled) { v -> onUpdateStudio { it.copy(cameraCutoutRingEnabled = v) } }
                Spacer(modifier = Modifier.height(6.dp))
                OutlinedButton(
                    onClick = onOpenStandMode,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Launch Ambient Desk Clock Stand Mode")
                }
            }
        }
    }
}

@Composable
private fun NowPlayingLivePreviewCard(skin: SkinConfig) {
    val artShape = when (skin.albumArtStyle) {
        AlbumArtStyle.CIRCULAR_VINYL -> CircleShape
        AlbumArtStyle.EDGE_TO_EDGE -> RoundedCornerShape(6.dp)
        else -> RoundedCornerShape(skin.cornerRadiusDp.coerceIn(6f, 24f).dp)
    }
    val playShape = when (skin.playButtonShape) {
        PlayButtonShape.CIRCLE -> CircleShape
        PlayButtonShape.SQUIRCLE -> RoundedCornerShape(14.dp)
        PlayButtonShape.PILL -> RoundedCornerShape(22.dp)
        PlayButtonShape.OUTLINE_RING -> CircleShape
    }
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 2.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                Box(
                    modifier = Modifier.size(60.dp).clip(artShape).background(MaterialTheme.colorScheme.primaryContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Rounded.Album, contentDescription = null, tint = MaterialTheme.colorScheme.onPrimaryContainer, modifier = Modifier.size(30.dp))
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(skin.npLayoutPreset.label, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = MaterialTheme.colorScheme.onSurface)
                    Text("${skin.seekbarStyle.label} · ${skin.visualizerMode.label}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    if (skin.showSampleRateBadge || skin.showBitDepthBadge) {
                        Text(
                            buildString {
                                if (skin.showFormatBadge) append("FLAC")
                                if (skin.showBitDepthBadge) append(" · 24-bit")
                                if (skin.showSampleRateBadge) append(" · 96 kHz")
                            }.trimStart(' ', '·'),
                            style = MaterialTheme.typography.labelSmall,
                            color = LocalReadableAccent.current
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.height(10.dp))
            LinearProgressIndicator(
                progress = { 0.42f },
                color = MaterialTheme.colorScheme.primary,
                trackColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f),
                modifier = Modifier.fillMaxWidth().height(skin.seekbarThicknessDp.coerceIn(3f, 10f).dp).clip(RoundedCornerShape(8.dp))
            )
            Spacer(modifier = Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(18.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.SkipPrevious, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                Surface(
                    shape = playShape,
                    color = if (skin.playButtonShape == PlayButtonShape.OUTLINE_RING) MaterialTheme.colorScheme.primaryContainer
                    else MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size((42f * skin.playButtonScale).coerceIn(36f, 54f).dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            Icons.Rounded.PlayArrow,
                            contentDescription = null,
                            tint = if (skin.playButtonShape == PlayButtonShape.OUTLINE_RING) MaterialTheme.colorScheme.onPrimaryContainer
                            else MaterialTheme.colorScheme.onPrimary
                        )
                    }
                }
                Icon(Icons.Rounded.SkipNext, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}
