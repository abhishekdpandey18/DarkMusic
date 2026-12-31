package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.model.CoverDoubleTapAction
import com.example.domain.model.IconStyleOption
import com.example.domain.model.LandscapeSplitRatio
import com.example.domain.model.LauncherIconStyle
import com.example.domain.model.NotificationActionType
import com.example.domain.model.NotificationBgStyle
import com.example.domain.model.NotificationRenderMode
import com.example.domain.model.NotificationTimeFormat
import com.example.domain.model.RotationLockMode
import com.example.domain.model.RotationTransitionStyle
import com.example.domain.model.SkinConfig
import com.example.domain.model.StudioConfig
import com.example.domain.model.VolumeBoostPreset
import com.example.domain.model.VolumeBoostStatus
import com.example.ui.theme.OneUiDarkCard
import kotlin.math.roundToInt

/** Menu 1: Samsung One UI Launcher Icon Switcher (activity-alias) + Internal Icon Pack */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AppIconAndThemeIconsCard(
    studio: StudioConfig,
    skin: SkinConfig,
    onSwitchLauncherIcon: (LauncherIconStyle) -> Unit,
    onUpdateSkin: ((SkinConfig) -> SkinConfig) -> Unit
) {
    OneUiHighlightCard(highlighted = false) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(
                text = "App Icon & Theme Icons",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                text = "Switch home screen launcher icon (uses Android activity-alias) and internal One UI icon packs.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                LauncherIconStyle.entries.forEach { style ->
                    val selected = studio.launcherIconStyle == style
                    val (bgBrush, fgTint) = launcherPreviewPalette(style)
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(18.dp))
                            .background(if (selected) MaterialTheme.colorScheme.primary.copy(alpha = 0.14f) else Color.White.copy(alpha = 0.04f))
                            .border(
                                width = if (selected) 1.5.dp else 1.dp,
                                color = if (selected) MaterialTheme.colorScheme.primary else Color.White.copy(alpha = 0.08f),
                                shape = RoundedCornerShape(18.dp)
                            )
                            .clickable { onSwitchLauncherIcon(style) }
                            .padding(vertical = 10.dp, horizontal = 4.dp)
                            .testTag("launcher_icon_${style.name.lowercase()}"),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(46.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(bgBrush),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.GraphicEq,
                                contentDescription = style.label,
                                tint = fgTint,
                                modifier = Modifier.size(26.dp)
                            )
                            if (selected) {
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.BottomEnd)
                                        .padding(2.dp)
                                        .size(16.dp)
                                        .clip(CircleShape)
                                        .background(MaterialTheme.colorScheme.primary),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        Icons.Rounded.Check,
                                        contentDescription = null,
                                        tint = Color.White,
                                        modifier = Modifier.size(11.dp)
                                    )
                                }
                            }
                        }
                        Text(
                            text = style.label.substringBefore(" "),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))

            Text(
                text = "Internal UI Icon Pack",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                IconStyleOption.entries.forEach { pack ->
                    FilterChip(
                        selected = skin.iconStyle == pack,
                        onClick = { onUpdateSkin { it.copy(iconStyle = pack) } },
                        label = { Text(pack.label) },
                        modifier = Modifier.testTag("icon_pack_${pack.name.lowercase()}")
                    )
                }
            }
        }
    }
}

private fun launcherPreviewPalette(style: LauncherIconStyle): Pair<Brush, Color> = when (style) {
    LauncherIconStyle.ONE_UI_DARK ->
        Brush.linearGradient(listOf(Color(0xFF0A0F1A), Color(0xFF1A2A4A))) to Color(0xFF4FA3FF)
    LauncherIconStyle.AMOLED_PULSE ->
        Brush.linearGradient(listOf(Color(0xFF000000), Color(0xFF1E1038))) to Color(0xFFA78BFA)
    LauncherIconStyle.TITANIUM_GRAY ->
        Brush.linearGradient(listOf(Color(0xFF1C1C1E), Color(0xFF3A3A40))) to Color(0xFFE5E7EB)
    LauncherIconStyle.CRIMSON_VINYL ->
        Brush.linearGradient(listOf(Color(0xFF14090B), Color(0xFF3B1218))) to Color(0xFFFF5A5F)
}

/** Menu 6: Cover Art Double-Tap Gestures & Intervals */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CoverArtGesturesCard(
    studio: StudioConfig,
    onUpdateStudio: ((StudioConfig) -> StudioConfig) -> Unit
) {
    OneUiHighlightCard(highlighted = false) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Interactive Cover Art Gestures",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = "Double-tap left or right half of the album cover art to seek or trigger actions.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Switch(
                    checked = studio.doubleTapSeekEnabled,
                    onCheckedChange = { enabled -> onUpdateStudio { it.copy(doubleTapSeekEnabled = enabled) } },
                    modifier = Modifier.testTag("cover_double_tap_switch")
                )
            }

            if (studio.doubleTapSeekEnabled) {
                Text(
                    text = "Double-Tap Seek Interval",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(5, 10, 15, 30).forEach { sec ->
                        FilterChip(
                            selected = studio.doubleTapSeekSeconds == sec,
                            onClick = { onUpdateStudio { it.copy(doubleTapSeekSeconds = sec) } },
                            label = { Text("${sec}s") },
                            modifier = Modifier.testTag("cover_seek_interval_${sec}s")
                        )
                    }
                }

                CoverDoubleTapDropdownRow(
                    label = "Left Half Double-Tap",
                    selected = studio.doubleTapLeftAction,
                    testTag = "cover_left_action_picker",
                    onSelect = { act -> onUpdateStudio { it.copy(doubleTapLeftAction = act) } }
                )
                CoverDoubleTapDropdownRow(
                    label = "Right Half Double-Tap",
                    selected = studio.doubleTapRightAction,
                    testTag = "cover_right_action_picker",
                    onSelect = { act -> onUpdateStudio { it.copy(doubleTapRightAction = act) } }
                )
            }
        }
    }
}

@Composable
private fun CoverDoubleTapDropdownRow(
    label: String,
    selected: CoverDoubleTapAction,
    testTag: String,
    onSelect: (CoverDoubleTapAction) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium)
        Box {
            OutlinedButton(
                onClick = { expanded = true },
                modifier = Modifier.testTag(testTag)
            ) {
                Text(selected.label, maxLines = 1)
            }
            DropdownMenu(
                expanded = expanded,
                onDismissRequest = { expanded = false }
            ) {
                CoverDoubleTapAction.entries.forEach { action ->
                    DropdownMenuItem(
                        text = { Text(action.label) },
                        onClick = {
                            expanded = false
                            onSelect(action)
                        }
                    )
                }
            }
        }
    }
}

/** Menu 5: Distortion-Free Volume Booster (100%–500%) Card */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun VolumeBoosterSettingsCard(
    studio: StudioConfig,
    status: VolumeBoostStatus,
    onUpdateStudio: ((StudioConfig) -> StudioConfig) -> Unit,
    onOpenVolumeBooster: () -> Unit
) {
    val accent = MaterialTheme.colorScheme.primary
    OneUiHighlightCard(highlighted = false) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        Icons.AutoMirrored.Rounded.VolumeUp,
                        contentDescription = null,
                        tint = if (studio.volumeBoostEnabled) accent else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Column {
                        Text(
                            text = "Volume Booster (Up to 500%)",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = "${status.sessionLabel} • ${status.limiterEngineLabel}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Switch(
                    checked = studio.volumeBoostEnabled,
                    onCheckedChange = { enabled ->
                        onUpdateStudio { cur ->
                            cur.copy(
                                volumeBoostEnabled = enabled,
                                volumeBoostPercent = if (enabled && cur.volumeBoostPercent <= 100) 180 else cur.volumeBoostPercent
                            )
                        }
                    },
                    modifier = Modifier.testTag("settings_boost_switch")
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("Boost Level", style = MaterialTheme.typography.labelMedium)
                Text(
                    "${if (studio.volumeBoostEnabled) studio.volumeBoostPercent else 100}%",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = accent
                )
            }
            Slider(
                value = studio.volumeBoostPercent.toFloat(),
                onValueChange = { raw ->
                    val snapped = ((raw / 5f).roundToInt() * 5).coerceIn(100, 500)
                    val matched = VolumeBoostPreset.entries.firstOrNull { it.boostPercent == snapped }
                    onUpdateStudio { cur ->
                        cur.copy(
                            volumeBoostEnabled = snapped > 100,
                            volumeBoostPercent = snapped,
                            volumeBoostPreset = matched ?: cur.volumeBoostPreset
                        )
                    }
                },
                valueRange = 100f..500f,
                modifier = Modifier.testTag("settings_boost_slider")
            )

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                VolumeBoostPreset.entries.forEach { preset ->
                    FilterChip(
                        selected = studio.volumeBoostPercent == preset.boostPercent,
                        onClick = {
                            onUpdateStudio {
                                it.copy(
                                    volumeBoostEnabled = preset.boostPercent > 100,
                                    volumeBoostPercent = preset.boostPercent,
                                    volumeBoostPreset = preset
                                )
                            }
                        },
                        label = { Text("${preset.label} ${preset.boostPercent}%") }
                    )
                }
            }

            OneUiToggleRow(
                title = "Soft-Knee Anti-Distortion Limiter",
                subtitle = "3-band compressor + -1 dBFS brickwall limiter",
                checked = studio.volumeBoostSoftKneeLimiter,
                onCheckedChange = { v -> onUpdateStudio { it.copy(volumeBoostSoftKneeLimiter = v) } }
            )
            OneUiToggleRow(
                title = "Global System-Wide Boost Mode",
                subtitle = "Enhance other media apps via Foreground Service (session 0 where supported)",
                checked = studio.volumeBoostGlobalMode,
                onCheckedChange = { v -> onUpdateStudio { it.copy(volumeBoostGlobalMode = v) } }
            )

            status.fallbackNote?.let { note ->
                Text(
                    text = note,
                    style = MaterialTheme.typography.bodySmall,
                    color = Color(0xFFFFB74D)
                )
            }

            Button(
                onClick = onOpenVolumeBooster,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("open_full_booster_btn"),
                colors = ButtonDefaults.buttonColors(containerColor = accent)
            ) {
                Text("Open Volume Booster Gauge")
            }
        }
    }
}

/** Menu 2: Rotation & Full Player Split */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun OrientationAndLandscapeCard(
    studio: StudioConfig,
    onUpdateStudio: ((StudioConfig) -> StudioConfig) -> Unit
) {
    OneUiHighlightCard(highlighted = false) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("Rotation", style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium), color = MaterialTheme.colorScheme.onSurfaceVariant)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                RotationLockMode.entries.forEach { mode ->
                    val shortLabel = when (mode) {
                        RotationLockMode.AUTO -> "Auto"
                        RotationLockMode.PORTRAIT -> "Portrait"
                        RotationLockMode.LANDSCAPE -> "Landscape"
                    }
                    FilterChip(
                        selected = studio.rotationLockMode == mode,
                        onClick = { onUpdateStudio { it.copy(rotationLockMode = mode) } },
                        label = { Text(shortLabel) },
                        modifier = Modifier.testTag("rotation_lock_${mode.name.lowercase()}")
                    )
                }
            }

            HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))

            Text("Transition", style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium), color = MaterialTheme.colorScheme.onSurfaceVariant)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                RotationTransitionStyle.entries.forEach { style ->
                    val shortLabel = when (style) {
                        RotationTransitionStyle.MORPH_SLIDE -> "Morph"
                        RotationTransitionStyle.CROSSFADE -> "Fade"
                        RotationTransitionStyle.ELASTIC_SCALE -> "Elastic"
                        RotationTransitionStyle.INSTANT -> "Instant"
                    }
                    FilterChip(
                        selected = studio.rotationTransitionStyle == style,
                        onClick = { onUpdateStudio { it.copy(rotationTransitionStyle = style) } },
                        label = { Text(shortLabel) }
                    )
                }
            }

            HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))

            Text("Full player split", style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium), color = MaterialTheme.colorScheme.onSurfaceVariant)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                LandscapeSplitRatio.entries.forEach { ratio ->
                    FilterChip(
                        selected = studio.landscapeSplitRatio == ratio,
                        onClick = { onUpdateStudio { it.copy(landscapeSplitRatio = ratio) } },
                        label = { Text(ratio.label.replace(" ", "")) }
                    )
                }
            }

            HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))

            OneUiToggleRow(
                title = "Swap full player panes",
                checked = studio.landscapeSwapPanes,
                onCheckedChange = { v -> onUpdateStudio { it.copy(landscapeSwapPanes = v) } }
            )
            HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
            OneUiToggleRow(
                title = "Lyrics tab",
                checked = studio.landscapeShowLyricsTab,
                onCheckedChange = { v -> onUpdateStudio { it.copy(landscapeShowLyricsTab = v) } }
            )
            HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
            OneUiToggleRow(
                title = "Queue tab",
                checked = studio.landscapeShowQueueTab,
                onCheckedChange = { v -> onUpdateStudio { it.copy(landscapeShowQueueTab = v) } }
            )
        }
    }
}

/** Menu 6: Ultimate Customizable Notification Player */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun NotificationPlayerStudioCard(
    studio: StudioConfig,
    skin: SkinConfig,
    onUpdateStudio: ((StudioConfig) -> StudioConfig) -> Unit,
    onUpdateSkin: ((SkinConfig) -> SkinConfig) -> Unit
) {
    OneUiHighlightCard(highlighted = false) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(
                text = "Customizable Notification Player",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold
            )

            // Live mini preview of the notification bar
            val previewBg = when (studio.notifBgStyle) {
                NotificationBgStyle.AMOLED_BLACK -> Brush.horizontalGradient(listOf(Color.Black, Color.Black))
                NotificationBgStyle.MATERIAL_YOU -> Brush.horizontalGradient(
                    listOf(MaterialTheme.colorScheme.primary.copy(alpha = 0.34f), OneUiDarkCard)
                )
                NotificationBgStyle.ALBUM_ART_BLUR -> Brush.horizontalGradient(
                    listOf(Color(0xFF1F2B4D), Color(0xFF111216), Color(0xFF2B193D))
                )
            }
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(20.dp))
                    .background(previewBg)
                    .border(1.dp, Color.White.copy(alpha = 0.1f), RoundedCornerShape(20.dp))
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.3f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Rounded.MusicNote, contentDescription = null, tint = Color.White)
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Midnight Drive (Hi-Res)", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 14.sp, maxLines = 1)
                        Text("Samsung One UI Preview", color = Color.White.copy(alpha = 0.72f), fontSize = 12.sp, maxLines = 1)
                    }
                    if (studio.notifTimeFormat != NotificationTimeFormat.HIDDEN) {
                        Text(
                            text = if (studio.notifTimeFormat == NotificationTimeFormat.ELAPSED_REMAINING) "1:24 / -2:10" else "1:24 / 3:34",
                            color = Color.White.copy(alpha = 0.72f),
                            fontSize = 10.sp
                        )
                    }
                }
                if (!studio.notifCompactView && skin.notifShowSeekbar) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(4.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.22f))
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(0.42f)
                                .height(4.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.primary)
                        )
                    }
                }
                val visibleOrdered = studio.notifActionOrder.filter { it in studio.notifVisibleActions }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    visibleOrdered.take(if (studio.notifCompactView) 3 else 7).forEach { act ->
                        Icon(
                            imageVector = when (act) {
                                NotificationActionType.PREVIOUS -> Icons.Rounded.SkipPrevious
                                NotificationActionType.PLAY_PAUSE -> Icons.Rounded.Pause
                                NotificationActionType.NEXT -> Icons.Rounded.SkipNext
                                NotificationActionType.FAVORITE -> Icons.Rounded.Favorite
                                NotificationActionType.VOLUME_BOOST -> Icons.AutoMirrored.Rounded.VolumeUp
                                else -> Icons.Rounded.GraphicEq
                            },
                            contentDescription = act.label,
                            tint = Color.White,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }

            Text("Render Mode", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                NotificationRenderMode.entries.forEach { mode ->
                    FilterChip(
                        selected = studio.notifRenderMode == mode,
                        onClick = { onUpdateStudio { it.copy(notifRenderMode = mode) } },
                        label = { Text(mode.label) }
                    )
                }
            }

            Text("Background Style", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                NotificationBgStyle.entries.forEach { bg ->
                    FilterChip(
                        selected = studio.notifBgStyle == bg,
                        onClick = { onUpdateStudio { it.copy(notifBgStyle = bg) } },
                        label = { Text(bg.label) }
                    )
                }
            }

            Text("Timestamp Format", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                NotificationTimeFormat.entries.forEach { tf ->
                    FilterChip(
                        selected = studio.notifTimeFormat == tf,
                        onClick = { onUpdateStudio { it.copy(notifTimeFormat = tf) } },
                        label = { Text(tf.label) }
                    )
                }
            }

            OneUiToggleRow(
                title = "Show Seekbar in Notification",
                subtitle = "Display playback progress bar in expanded view",
                checked = skin.notifShowSeekbar,
                onCheckedChange = { v -> onUpdateSkin { it.copy(notifShowSeekbar = v) } }
            )
            OneUiToggleRow(
                title = "Compact Notification View",
                subtitle = "Use compact 3-button layout instead of expanded deck",
                checked = studio.notifCompactView,
                onCheckedChange = { v -> onUpdateStudio { it.copy(notifCompactView = v) } }
            )

            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))
            Text("Buttons & Order", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)

            studio.notifActionOrder.forEachIndexed { idx, action ->
                val isVisible = action in studio.notifVisibleActions
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = action.label,
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (isVisible) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(
                        enabled = idx > 0,
                        onClick = {
                            onUpdateStudio { cur ->
                                val list = cur.notifActionOrder.toMutableList()
                                if (idx in 1..list.lastIndex) {
                                    val item = list.removeAt(idx)
                                    list.add(idx - 1, item)
                                }
                                cur.copy(notifActionOrder = list)
                            }
                        }
                    ) {
                        Icon(Icons.Rounded.ArrowUpward, contentDescription = "Move ${action.label} up")
                    }
                    IconButton(
                        enabled = idx < studio.notifActionOrder.lastIndex,
                        onClick = {
                            onUpdateStudio { cur ->
                                val list = cur.notifActionOrder.toMutableList()
                                if (idx in 0 until list.lastIndex) {
                                    val item = list.removeAt(idx)
                                    list.add(idx + 1, item)
                                }
                                cur.copy(notifActionOrder = list)
                            }
                        }
                    ) {
                        Icon(Icons.Rounded.ArrowDownward, contentDescription = "Move ${action.label} down")
                    }
                    IconButton(
                        onClick = {
                            onUpdateStudio { cur ->
                                val next = cur.notifVisibleActions.toMutableList()
                                if (isVisible && next.size > 1) {
                                    next.remove(action)
                                } else if (!isVisible) {
                                    next.add(action)
                                }
                                cur.copy(notifVisibleActions = next)
                            }
                        }
                    ) {
                        Icon(
                            if (isVisible) Icons.Rounded.Visibility else Icons.Rounded.VisibilityOff,
                            contentDescription = if (isVisible) "Hide ${action.label}" else "Show ${action.label}",
                            tint = if (isVisible) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}
