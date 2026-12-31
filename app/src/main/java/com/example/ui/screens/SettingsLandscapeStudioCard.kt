package com.example.ui.screens

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.domain.model.LandscapeLibrarySplitRatio
import com.example.domain.model.LandscapePlayerExpandAnim
import com.example.domain.model.LandscapePreviewDensity
import com.example.domain.model.LandscapeSplitRatio
import com.example.domain.model.LandscapeTabBarStyle
import com.example.domain.model.StudioConfig
import kotlin.math.roundToInt

/**
 * Clean Samsung One UI Horizontal / Landscape settings grouped into minimal cards
 * with zero verbose filler text and a live proportional schematic.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun LandscapeSplitStudioCard(
    studio: StudioConfig,
    highlighted: Boolean,
    onUpdateStudio: ((StudioConfig) -> StudioConfig) -> Unit
) {
    Column(
        modifier = Modifier.animateContentSize(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Live schematic + master toggle
        OneUiHighlightCard(highlighted = highlighted) {
            LandscapeLiveSchematic(studio = studio)
            OneUiDivider()
            OneUiToggleRow(
                title = "Split view in landscape",
                checked = studio.landscapeSplitEnabled,
                onCheckedChange = { v -> onUpdateStudio { it.copy(landscapeSplitEnabled = v) } }
            )
        }

        if (studio.landscapeSplitEnabled) {
            // Group 1: Layout
            OneUiSectionHeader("Horizontal Layout")
            OneUiHighlightCard(highlighted = false) {
                OneUiLabel("List / Preview ratio")
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    LandscapeLibrarySplitRatio.entries.forEach { ratio ->
                        FilterChip(
                            selected = studio.landscapeLibrarySplitRatio == ratio,
                            onClick = { onUpdateStudio { it.copy(landscapeLibrarySplitRatio = ratio) } },
                            label = { Text(ratio.label.replace(" ", "")) },
                            modifier = Modifier.testTag("landscape_lib_ratio_${ratio.name.lowercase()}")
                        )
                    }
                }
                OneUiDivider()
                OneUiToggleRow(
                    title = "Swap sides",
                    checked = studio.landscapeSwapLibraryPreview,
                    onCheckedChange = { v -> onUpdateStudio { it.copy(landscapeSwapLibraryPreview = v) } }
                )
                OneUiDivider()
                OneUiToggleRow(
                    title = "Show player preview",
                    checked = studio.landscapeShowPreviewCard,
                    onCheckedChange = { v -> onUpdateStudio { it.copy(landscapeShowPreviewCard = v) } }
                )
                OneUiDivider()
                OneUiLabel("Tabs")
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    LandscapeTabBarStyle.entries.forEach { style ->
                        val shortLabel = when (style) {
                            LandscapeTabBarStyle.PILL_CHIPS -> "Pills"
                            LandscapeTabBarStyle.ICON_ONLY -> "Icons"
                            LandscapeTabBarStyle.HIDDEN -> "Off"
                        }
                        FilterChip(
                            selected = studio.landscapeTabBarStyle == style,
                            onClick = { onUpdateStudio { it.copy(landscapeTabBarStyle = style) } },
                            label = { Text(shortLabel) },
                            modifier = Modifier.testTag("landscape_tab_style_${style.name.lowercase()}")
                        )
                    }
                }
                OneUiDivider()
                OneUiToggleRow(
                    title = "Compact header",
                    checked = studio.landscapeCompactHeader,
                    onCheckedChange = { v -> onUpdateStudio { it.copy(landscapeCompactHeader = v) } }
                )
                OneUiDivider()
                OneUiToggleRow(
                    title = "Text Banner shortcut",
                    checked = studio.landscapeShowTextBannerShortcut,
                    onCheckedChange = { v -> onUpdateStudio { it.copy(landscapeShowTextBannerShortcut = v) } }
                )
            }

            // Group 2: Preview Card
            if (studio.landscapeShowPreviewCard) {
                OneUiSectionHeader("Preview Card")
                OneUiHighlightCard(highlighted = false) {
                    OneUiLabel("Layout")
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        LandscapePreviewDensity.entries.forEach { density ->
                            val shortLabel = when (density) {
                                LandscapePreviewDensity.COMFORTABLE -> "Full"
                                LandscapePreviewDensity.COMPACT -> "Compact"
                                LandscapePreviewDensity.MINIMAL -> "Minimal"
                            }
                            FilterChip(
                                selected = studio.landscapePreviewDensity == density,
                                onClick = { onUpdateStudio { it.copy(landscapePreviewDensity = density) } },
                                label = { Text(shortLabel) },
                                modifier = Modifier.testTag("landscape_preview_density_${density.name.lowercase()}")
                            )
                        }
                    }
                    OneUiDivider()
                    OneUiSliderRow(
                        label = "Artwork size",
                        valueText = "${(studio.landscapePreviewArtworkScale * 100f).roundToInt()}%",
                        value = studio.landscapePreviewArtworkScale,
                        range = 0.75f..1.35f,
                        onValueChange = { v ->
                            onUpdateStudio { it.copy(landscapePreviewArtworkScale = v.coerceIn(0.75f, 1.35f)) }
                        }
                    )
                    OneUiDivider()
                    OneUiToggleRow(
                        title = "Ambient tint",
                        checked = studio.landscapePreviewAmbientTint,
                        onCheckedChange = { v -> onUpdateStudio { it.copy(landscapePreviewAmbientTint = v) } }
                    )
                    OneUiDivider()
                    OneUiToggleRow(
                        title = "Visualizer bars",
                        checked = studio.landscapePreviewShowVisualizer,
                        onCheckedChange = { v -> onUpdateStudio { it.copy(landscapePreviewShowVisualizer = v) } }
                    )
                    OneUiDivider()
                    OneUiToggleRow(
                        title = "Seekbar & time",
                        checked = studio.landscapePreviewShowSeekbar,
                        onCheckedChange = { v -> onUpdateStudio { it.copy(landscapePreviewShowSeekbar = v) } }
                    )
                    OneUiDivider()
                    OneUiToggleRow(
                        title = "Shuffle & repeat",
                        checked = studio.landscapePreviewShowShuffleRepeat,
                        onCheckedChange = { v -> onUpdateStudio { it.copy(landscapePreviewShowShuffleRepeat = v) } }
                    )
                    OneUiDivider()
                    OneUiToggleRow(
                        title = "Volume booster pill",
                        checked = studio.landscapePreviewShowBoostPill,
                        onCheckedChange = { v -> onUpdateStudio { it.copy(landscapePreviewShowBoostPill = v) } }
                    )
                }
            }

            // Group 3: Motion
            OneUiSectionHeader("Motion")
            OneUiHighlightCard(highlighted = false) {
                OneUiLabel("Open animation")
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    LandscapePlayerExpandAnim.entries.forEach { anim ->
                        val shortLabel = when (anim) {
                            LandscapePlayerExpandAnim.ZOOM_FROM_PREVIEW -> "Zoom"
                            LandscapePlayerExpandAnim.SLIDE_SCALE -> "Slide"
                            LandscapePlayerExpandAnim.CINEMATIC_FADE -> "Fade"
                            LandscapePlayerExpandAnim.POP_REVEAL -> "Pop"
                            LandscapePlayerExpandAnim.INSTANT -> "Instant"
                        }
                        FilterChip(
                            selected = studio.landscapeExpandAnimation == anim,
                            onClick = { onUpdateStudio { it.copy(landscapeExpandAnimation = anim) } },
                            label = { Text(shortLabel) },
                            modifier = Modifier.testTag("landscape_expand_anim_${anim.name.lowercase()}")
                        )
                    }
                }
                OneUiDivider()
                OneUiToggleRow(
                    title = "Background parallax",
                    checked = studio.landscapeBgDepthParallax,
                    onCheckedChange = { v -> onUpdateStudio { it.copy(landscapeBgDepthParallax = v) } }
                )
            }
        }

        // Group 4: Screen & Lyrics
        OneUiSectionHeader("Screen & Lyrics")
        OneUiHighlightCard(highlighted = false) {
            OneUiToggleRow(
                title = "Hide system bars",
                checked = studio.landscapeImmersiveHideBars,
                onCheckedChange = { v -> onUpdateStudio { it.copy(landscapeImmersiveHideBars = v) } }
            )
            OneUiDivider()
            OneUiLabel("Lyrics split ratio")
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                LandscapeSplitRatio.entries.forEach { ratio ->
                    FilterChip(
                        selected = studio.landscapeLyricsSplitRatio == ratio,
                        onClick = { onUpdateStudio { it.copy(landscapeLyricsSplitRatio = ratio) } },
                        label = { Text(ratio.label.replace(" ", "")) },
                        modifier = Modifier.testTag("landscape_lyrics_ratio_${ratio.name.lowercase()}")
                    )
                }
            }
            Spacer(modifier = Modifier.height(4.dp))
            OutlinedButton(
                onClick = {
                    onUpdateStudio { cur ->
                        cur.copy(
                            landscapeSplitEnabled = true,
                            landscapeLibrarySplitRatio = LandscapeLibrarySplitRatio.SPLIT_60_40,
                            landscapeSwapLibraryPreview = false,
                            landscapeShowPreviewCard = true,
                            landscapeTabBarStyle = LandscapeTabBarStyle.PILL_CHIPS,
                            landscapeCompactHeader = false,
                            landscapeShowTextBannerShortcut = true,
                            landscapeImmersiveHideBars = false,
                            landscapePreviewDensity = LandscapePreviewDensity.COMFORTABLE,
                            landscapePreviewArtworkScale = 1.0f,
                            landscapePreviewAmbientTint = true,
                            landscapePreviewShowVisualizer = true,
                            landscapePreviewShowSeekbar = true,
                            landscapePreviewShowShuffleRepeat = true,
                            landscapePreviewShowBoostPill = true,
                            landscapeExpandAnimation = LandscapePlayerExpandAnim.ZOOM_FROM_PREVIEW,
                            landscapeBgDepthParallax = true,
                            landscapeLyricsSplitRatio = LandscapeSplitRatio.SPLIT_40_60,
                            landscapeSwapPanes = false,
                            landscapeSplitRatio = LandscapeSplitRatio.SPLIT_50_50,
                            landscapeShowLyricsTab = true,
                            landscapeShowQueueTab = true
                        )
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("reset_landscape_defaults_btn")
            ) {
                Icon(
                    Icons.Rounded.RestartAlt,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text("Reset landscape")
            }
        }
    }
}

@Composable
private fun OneUiLabel(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )
}

@Composable
private fun OneUiDivider() {
    HorizontalDivider(
        thickness = 0.5.dp,
        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
    )
}

@Composable
private fun LandscapeLiveSchematic(studio: StudioConfig) {
    val primary = MaterialTheme.colorScheme.primary
    val container = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
    val high = MaterialTheme.colorScheme.surfaceContainerHigh
    val outline = MaterialTheme.colorScheme.outline.copy(alpha = 0.28f)
    val ratio = studio.landscapeLibrarySplitRatio
    val showPreview = studio.landscapeSplitEnabled && studio.landscapeShowPreviewCard

    val listPane: @Composable (Modifier) -> Unit = { mod ->
        Column(
            modifier = mod
                .fillMaxHeight()
                .clip(RoundedCornerShape(10.dp))
                .background(container)
                .padding(8.dp),
            verticalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(0.36f)
                    .height(if (studio.landscapeCompactHeader) 5.dp else 7.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.55f))
            )
            if (studio.landscapeTabBarStyle != LandscapeTabBarStyle.HIDDEN) {
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    repeat(3) { i ->
                        Box(
                            modifier = Modifier
                                .height(if (studio.landscapeTabBarStyle == LandscapeTabBarStyle.ICON_ONLY) 8.dp else 10.dp)
                                .width(if (studio.landscapeTabBarStyle == LandscapeTabBarStyle.ICON_ONLY) 10.dp else 24.dp)
                                .clip(CircleShape)
                                .background(if (i == 0) primary else outline)
                        )
                    }
                }
            }
            repeat(3) { idx ->
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(12.dp)
                            .clip(RoundedCornerShape(3.dp))
                            .background(if (idx == 0) primary.copy(alpha = 0.65f) else outline)
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(if (idx == 1) 0.68f else 0.85f)
                            .height(5.dp)
                            .clip(CircleShape)
                            .background(if (idx == 0) primary.copy(alpha = 0.55f) else outline)
                    )
                }
            }
        }
    }

    val previewPane: @Composable (Modifier) -> Unit = { mod ->
        val bgBrush = if (studio.landscapePreviewAmbientTint) {
            Brush.verticalGradient(listOf(primary.copy(alpha = 0.20f), Color.Transparent, primary.copy(alpha = 0.08f)))
        } else {
            Brush.verticalGradient(listOf(Color.Transparent, Color.Transparent))
        }
        Box(
            modifier = mod
                .fillMaxHeight()
                .clip(RoundedCornerShape(10.dp))
                .background(high)
                .background(bgBrush)
                .border(1.dp, primary.copy(alpha = 0.35f), RoundedCornerShape(10.dp))
                .padding(6.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size((24f * studio.landscapePreviewArtworkScale.coerceIn(0.8f, 1.25f)).dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(primary.copy(alpha = 0.25f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        Icons.Rounded.Album,
                        contentDescription = null,
                        tint = primary,
                        modifier = Modifier.size(14.dp)
                    )
                }
                if (studio.landscapePreviewShowVisualizer && studio.landscapePreviewDensity == LandscapePreviewDensity.COMFORTABLE) {
                    Icon(
                        Icons.Rounded.GraphicEq,
                        contentDescription = null,
                        tint = primary.copy(alpha = 0.8f),
                        modifier = Modifier.size(14.dp)
                    )
                }
                if (studio.landscapePreviewShowSeekbar && studio.landscapePreviewDensity != LandscapePreviewDensity.MINIMAL) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(0.75f)
                            .height(3.dp)
                            .clip(CircleShape)
                            .background(outline)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(0.45f)
                                .height(3.dp)
                                .clip(CircleShape)
                                .background(primary)
                        )
                    }
                }
                Box(
                    modifier = Modifier
                        .size(16.dp)
                        .clip(CircleShape)
                        .background(primary),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        Icons.Rounded.PlayArrow,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.size(11.dp)
                    )
                }
            }
        }
    }

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, outline.copy(alpha = 0.7f), RoundedCornerShape(14.dp))
            .padding(8.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(86.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (!showPreview) {
                    listPane(Modifier.weight(1f))
                } else if (studio.landscapeSwapLibraryPreview) {
                    previewPane(Modifier.weight(ratio.previewWeight))
                    listPane(Modifier.weight(ratio.listWeight))
                } else {
                    listPane(Modifier.weight(ratio.listWeight))
                    previewPane(Modifier.weight(ratio.previewWeight))
                }
            }
            Text(
                text = when {
                    !studio.landscapeSplitEnabled -> "Full list"
                    !studio.landscapeShowPreviewCard -> "Preview hidden"
                    studio.landscapeSwapLibraryPreview -> "${(ratio.previewWeight * 100).roundToInt()} / ${(ratio.listWeight * 100).roundToInt()}"
                    else -> "${(ratio.listWeight * 100).roundToInt()} / ${(ratio.previewWeight * 100).roundToInt()}"
                },
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.align(Alignment.CenterHorizontally)
            )
        }
    }
}
