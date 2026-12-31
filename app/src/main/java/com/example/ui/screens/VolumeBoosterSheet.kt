package com.example.ui.screens

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.model.StudioConfig
import com.example.domain.model.VolumeBoostPreset
import com.example.domain.model.VolumeBoostStatus
import com.example.ui.theme.OneUiDarkCard
import kotlin.math.log10
import kotlin.math.roundToInt

/**
 * Samsung One UI Dark Theme modal sheet for the 100%–500% Distortion-Free Volume Booster.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun VolumeBoosterSheet(
    studio: StudioConfig,
    status: VolumeBoostStatus,
    onUpdateStudio: ((StudioConfig) -> StudioConfig) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val accent = MaterialTheme.colorScheme.primary
    val haptic = LocalHapticFeedback.current
    val targetPercent = if (studio.volumeBoostEnabled) studio.volumeBoostPercent else 100
    val animatedPercent by animateFloatAsState(
        targetValue = targetPercent.toFloat(),
        animationSpec = spring(dampingRatio = 0.78f, stiffness = 360f),
        label = "boost_arc"
    )
    val gainDb = (20.0 * log10((studio.volumeBoostPercent.coerceIn(100, 500)) / 100.0)).toFloat()
    val gaugeColor = when {
        !studio.volumeBoostEnabled || studio.volumeBoostPercent <= 100 -> MaterialTheme.colorScheme.outline
        studio.volumeBoostPercent <= 250 -> accent
        studio.volumeBoostPercent <= 350 -> Color(0xFFFFB74D)
        else -> Color(0xFFFF5A5F)
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = Color(0xFF0E0E10),
        contentColor = Color.White,
        dragHandle = {
            Box(
                modifier = Modifier
                    .padding(vertical = 12.dp)
                    .size(width = 38.dp, height = 4.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.22f))
            )
        }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 560.dp)
                .align(Alignment.CenterHorizontally)
                .heightIn(max = 680.dp)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(accent.copy(alpha = 0.16f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.VolumeUp,
                            contentDescription = null,
                            tint = accent
                        )
                    }
                    Column {
                        Text(
                            text = "Volume Booster",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Up to 500% • Soft-knee anti-clipping",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Switch(
                        checked = studio.volumeBoostEnabled,
                        onCheckedChange = { enabled ->
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onUpdateStudio { cur ->
                                cur.copy(
                                    volumeBoostEnabled = enabled,
                                    volumeBoostPercent = if (enabled && cur.volumeBoostPercent <= 100) 180 else cur.volumeBoostPercent,
                                    volumeBoostPreset = if (enabled && cur.volumeBoostPercent <= 100) VolumeBoostPreset.VOICE else cur.volumeBoostPreset
                                )
                            }
                        },
                        modifier = Modifier.testTag("volume_boost_master_switch"),
                        colors = SwitchDefaults.colors(
                            checkedTrackColor = accent,
                            checkedThumbColor = Color.White
                        )
                    )
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.testTag("volume_boost_close_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Close Volume Booster"
                        )
                    }
                }
            }

            // One UI Arc Gauge Card
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(26.dp))
                    .background(OneUiDarkCard)
                    .border(1.dp, Color.White.copy(alpha = 0.06f), RoundedCornerShape(26.dp))
                    .padding(vertical = 22.dp, horizontal = 20.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Box(
                        modifier = Modifier.size(180.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Canvas(modifier = Modifier.size(170.dp)) {
                            val strokeWidth = 14.dp.toPx()
                            val inset = strokeWidth / 2f
                            val arcSize = Size(size.width - strokeWidth, size.height - strokeWidth)
                            val topLeft = Offset(inset, inset)
                            drawArc(
                                color = Color.White.copy(alpha = 0.08f),
                                startAngle = 140f,
                                sweepAngle = 260f,
                                useCenter = false,
                                topLeft = topLeft,
                                size = arcSize,
                                style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                            )
                            val fraction = ((animatedPercent - 100f) / 400f).coerceIn(0f, 1f)
                            if (fraction > 0.005f) {
                                drawArc(
                                    brush = Brush.sweepGradient(
                                        colors = listOf(accent, gaugeColor, accent)
                                    ),
                                    startAngle = 140f,
                                    sweepAngle = 260f * fraction,
                                    useCenter = false,
                                    topLeft = topLeft,
                                    size = arcSize,
                                    style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                                )
                            }
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = "${if (studio.volumeBoostEnabled) studio.volumeBoostPercent else 100}%",
                                fontSize = 36.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (studio.volumeBoostEnabled) Color.White else Color.White.copy(alpha = 0.55f)
                            )
                            Text(
                                text = if (studio.volumeBoostEnabled) {
                                    "+${"%.1f".format(gainDb)} dB"
                                } else {
                                    "Bypassed"
                                },
                                style = MaterialTheme.typography.labelLarge,
                                color = gaugeColor,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(6.dp))

                    Slider(
                        value = studio.volumeBoostPercent.toFloat(),
                        onValueChange = { raw ->
                            val snapped = ((raw / 5f).roundToInt() * 5).coerceIn(100, 500)
                            val matchedPreset = VolumeBoostPreset.entries.firstOrNull { it.boostPercent == snapped }
                            onUpdateStudio { cur ->
                                cur.copy(
                                    volumeBoostEnabled = snapped > 100,
                                    volumeBoostPercent = snapped,
                                    volumeBoostPreset = matchedPreset ?: cur.volumeBoostPreset
                                )
                            }
                        },
                        valueRange = 100f..500f,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("volume_boost_slider"),
                        colors = SliderDefaults.colors(
                            thumbColor = Color.White,
                            activeTrackColor = gaugeColor,
                            inactiveTrackColor = Color.White.copy(alpha = 0.14f)
                        )
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("100%", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text("250%", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text("350%", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text("500%", style = MaterialTheme.typography.labelSmall, color = Color(0xFFFF5A5F))
                    }
                }
            }

            // Preset chips
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "BOOST PRESETS",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    letterSpacing = 0.8.sp
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    VolumeBoostPreset.entries.forEach { preset ->
                        val selected = studio.volumeBoostPercent == preset.boostPercent &&
                            (studio.volumeBoostEnabled || preset == VolumeBoostPreset.NORMAL)
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = if (selected) accent.copy(alpha = 0.22f) else OneUiDarkCard,
                            modifier = Modifier
                                .border(
                                    1.dp,
                                    if (selected) accent else Color.White.copy(alpha = 0.08f),
                                    RoundedCornerShape(16.dp)
                                )
                                .clip(RoundedCornerShape(16.dp))
                                .clickable {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onUpdateStudio { cur ->
                                        cur.copy(
                                            volumeBoostEnabled = preset.boostPercent > 100,
                                            volumeBoostPercent = preset.boostPercent,
                                            volumeBoostPreset = preset
                                        )
                                    }
                                }
                                .testTag("volume_boost_preset_${preset.name.lowercase()}")
                        ) {
                            Text(
                                text = "${preset.label} (${preset.boostPercent}%)",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                color = if (selected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)
                            )
                        }
                    }
                }
            }

            // Anti-Distortion & Global Service Toggles
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(24.dp))
                    .background(OneUiDarkCard)
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                BoosterToggleRow(
                    icon = Icons.Rounded.Shield,
                    title = "Soft-Knee Anti-Distortion Limiter",
                    subtitle = "3-band MBC compressor + -1 dBFS brickwall limiter",
                    checked = studio.volumeBoostSoftKneeLimiter,
                    testTag = "volume_boost_limiter_toggle",
                    onCheckedChange = { checked ->
                        onUpdateStudio { it.copy(volumeBoostSoftKneeLimiter = checked) }
                    }
                )
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(1.dp)
                        .background(Color.White.copy(alpha = 0.06f))
                )
                BoosterToggleRow(
                    icon = Icons.Rounded.Public,
                    title = "Global System-Wide Mode",
                    subtitle = "Apply boost via foreground service to other media apps (session 0 where supported)",
                    checked = studio.volumeBoostGlobalMode,
                    testTag = "volume_boost_global_toggle",
                    onCheckedChange = { checked ->
                        onUpdateStudio { it.copy(volumeBoostGlobalMode = checked) }
                    }
                )
            }

            // Live engine telemetry pill
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(Color.White.copy(alpha = 0.05f))
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.GraphicEq,
                    contentDescription = null,
                    tint = if (status.active) accent else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp)
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "${status.sessionLabel} • ${status.limiterEngineLabel}",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = Color.White
                    )
                    val detail = status.fallbackNote
                        ?: if (status.active) {
                            "Active at +${"%.1f".format(status.appliedGainDb)} dB (${status.boostPercent}%)"
                        } else {
                            "Speaker & headphone protection ready"
                        }
                    Text(
                        text = detail,
                        style = MaterialTheme.typography.bodySmall,
                        color = if (status.fallbackNote != null) Color(0xFFFFB74D) else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun BoosterToggleRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String,
    checked: Boolean,
    testTag: String,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (checked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(22.dp)
        )
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
                color = Color.White
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Spacer(modifier = Modifier.width(8.dp))
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            modifier = Modifier.testTag(testTag)
        )
    }
}
