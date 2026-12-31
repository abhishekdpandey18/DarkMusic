package com.example.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.HudBorder
import com.example.ui.theme.HudCyan
import com.example.ui.theme.HudCyanDim
import com.example.ui.theme.HudPanelElevated
import com.example.ui.theme.HudTextPrimary
import com.example.ui.theme.HudTextSecondary
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.sin

/**
 * Draws futuristic HUD-style glowing cyan corner brackets around a panel or card.
 */
fun Modifier.hudCornerBrackets(
    bracketColor: Color = HudCyan,
    bracketLength: Dp = 14.dp,
    strokeWidth: Dp = 2.dp,
    inset: Dp = 1.dp,
    glowAlpha: Float = 0.28f
): Modifier = this.drawWithContent {
    drawContent()
    val len = bracketLength.toPx()
    val stroke = strokeWidth.toPx()
    val pad = inset.toPx()
    val w = size.width
    val h = size.height

    fun drawBracketPass(color: Color, widthPx: Float) {
        // Top-left
        drawLine(color, Offset(pad, pad), Offset(pad + len, pad), widthPx, StrokeCap.Square)
        drawLine(color, Offset(pad, pad), Offset(pad, pad + len), widthPx, StrokeCap.Square)
        // Top-right
        drawLine(color, Offset(w - pad - len, pad), Offset(w - pad, pad), widthPx, StrokeCap.Square)
        drawLine(color, Offset(w - pad, pad), Offset(w - pad, pad + len), widthPx, StrokeCap.Square)
        // Bottom-left
        drawLine(color, Offset(pad, h - pad), Offset(pad + len, h - pad), widthPx, StrokeCap.Square)
        drawLine(color, Offset(pad, h - pad - len), Offset(pad, h - pad), widthPx, StrokeCap.Square)
        // Bottom-right
        drawLine(color, Offset(w - pad - len, h - pad), Offset(w - pad, h - pad), widthPx, StrokeCap.Square)
        drawLine(color, Offset(w - pad, h - pad - len), Offset(w - pad, h - pad), widthPx, StrokeCap.Square)
    }

    if (glowAlpha > 0f) {
        drawBracketPass(bracketColor.copy(alpha = glowAlpha), stroke * 3.2f)
    }
    drawBracketPass(bracketColor, stroke)
}

/**
 * Live reactive frequency bar waveform visualizer in glowing neon cyan, powered by
 * ExoPlayer/Media3 DSP visualizer levels with graceful idle breathing when paused.
 */
@Composable
fun HudWaveformVisualizer(
    levels: FloatArray,
    isPlaying: Boolean,
    barCount: Int = 28,
    accentColor: Color = HudCyan,
    modifier: Modifier = Modifier
) {
    val infinite = rememberInfiniteTransition(label = "hud_viz_idle")
    val phase by infinite.animateFloat(
        initialValue = 0f,
        targetValue = (2.0 * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1600, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "hud_viz_phase"
    )

    Canvas(modifier = modifier) {
        val count = barCount.coerceAtLeast(8)
        val gap = 3.dp.toPx()
        val totalGap = gap * (count - 1)
        val barWidth = max(2.dp.toPx(), (size.width - totalGap) / count)
        val centerY = size.height / 2f
        val maxHalfHeight = (size.height * 0.44f).coerceAtLeast(6f)
        val minBarHalf = 2.dp.toPx()

        for (i in 0 until count) {
            val rawLevel = if (levels.isNotEmpty()) {
                val srcIdx = ((i.toFloat() / count) * levels.size).toInt().coerceIn(0, levels.lastIndex)
                abs(levels[srcIdx]).coerceIn(0f, 1f)
            } else {
                0f
            }

            val animatedHeight = if (isPlaying) {
                val synth = (sin(phase * 1.4f + i * 0.62f) * 0.5f + 0.5f) * 0.55f +
                    (sin(phase * 2.3f - i * 0.41f) * 0.5f + 0.5f) * 0.25f
                val blended = if (rawLevel > 0.04f) (rawLevel * 0.72f + synth * 0.28f) else synth * 0.75f
                (blended.coerceIn(0.08f, 1f) * maxHalfHeight)
            } else {
                val breath = (sin(phase + i * 0.45f) * 0.5f + 0.5f) * 0.16f + 0.08f
                breath * maxHalfHeight
            }

            val h = max(minBarHalf, animatedHeight)
            val x = i * (barWidth + gap)
            val alpha = if (isPlaying) (0.55f + 0.45f * (h / maxHalfHeight)).coerceIn(0.45f, 1f) else 0.35f

            // Subtle outer glow
            if (isPlaying) {
                drawRoundRect(
                    color = accentColor.copy(alpha = alpha * 0.22f),
                    topLeft = Offset(x - 1.dp.toPx(), centerY - h - 2.dp.toPx()),
                    size = Size(barWidth + 2.dp.toPx(), (h + 2.dp.toPx()) * 2f),
                    cornerRadius = CornerRadius(barWidth, barWidth)
                )
            }
            // Core crisp cyan bar
            drawRoundRect(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        Color.White.copy(alpha = if (isPlaying) 0.9f else 0.45f),
                        accentColor.copy(alpha = alpha),
                        accentColor.copy(alpha = alpha * 0.65f)
                    ),
                    startY = centerY - h,
                    endY = centerY + h
                ),
                topLeft = Offset(x, centerY - h),
                size = Size(barWidth, h * 2f),
                cornerRadius = CornerRadius(barWidth / 2f, barWidth / 2f)
            )
        }
    }
}

/**
 * Compact 3-bar animated cyan waveform icon rendered inside the active playing track card.
 */
@Composable
fun MiniWaveformIcon(
    isPlaying: Boolean,
    color: Color = HudCyan,
    modifier: Modifier = Modifier
) {
    val infinite = rememberInfiniteTransition(label = "mini_hud_wave")
    val phase by infinite.animateFloat(
        initialValue = 0f,
        targetValue = (2.0 * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 900, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "mini_hud_phase"
    )
    Canvas(modifier = modifier.size(16.dp)) {
        val bars = 3
        val gap = 2.dp.toPx()
        val bw = (size.width - gap * (bars - 1)) / bars
        for (i in 0 until bars) {
            val frac = if (isPlaying) {
                0.28f + 0.72f * (sin(phase + i * 1.45f) * 0.5f + 0.5f)
            } else {
                when (i) { 0 -> 0.35f; 1 -> 0.65f; else -> 0.45f }
            }
            val bh = size.height * frac
            drawRoundRect(
                color = color,
                topLeft = Offset(i * (bw + gap), size.height - bh),
                size = Size(bw, bh),
                cornerRadius = CornerRadius(bw / 2f, bw / 2f)
            )
        }
    }
}

/**
 * Circular HUD Volume Booster gauge (100%–500% SAFE with soft-knee DynamicsProcessing limiter).
 */
@Composable
fun HudVolumeBoosterSection(
    boostEnabled: Boolean,
    boostPercent: Int,
    limiterLabel: String,
    onSetBoostPercent: (Int) -> Unit,
    onToggleBoost: () -> Unit,
    onOpenFullSheet: () -> Unit,
    modifier: Modifier = Modifier
) {
    val displayPercent = if (boostEnabled) boostPercent.coerceIn(100, 500) else 100
    val sweepFraction = ((displayPercent - 100f) / 400f).coerceIn(0f, 1f)
    val gaugeColor = when {
        !boostEnabled || displayPercent <= 100 -> HudTextSecondary
        displayPercent <= 300 -> HudCyan
        displayPercent <= 420 -> Color(0xFF00E676)
        else -> Color(0xFFFFB74D)
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(HudPanelElevated)
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Circular HUD Ring Gauge (tap to toggle boost on/off)
        Box(
            modifier = Modifier
                .size(52.dp)
                .clip(RoundedCornerShape(26.dp))
                .clickable(onClick = onToggleBoost)
                .testTag("hud_booster_gauge_toggle"),
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val stroke = 4.dp.toPx()
                val inset = stroke / 2f + 2.dp.toPx()
                val arcSize = Size(size.width - inset * 2f, size.height - inset * 2f)
                // Base track ring
                drawArc(
                    color = HudBorder,
                    startAngle = 135f,
                    sweepAngle = 270f,
                    useCenter = false,
                    topLeft = Offset(inset, inset),
                    size = arcSize,
                    style = Stroke(width = stroke, cap = StrokeCap.Round)
                )
                // Active glow ring
                if (sweepFraction > 0.01f) {
                    drawArc(
                        color = gaugeColor.copy(alpha = 0.28f),
                        startAngle = 135f,
                        sweepAngle = 270f * sweepFraction,
                        useCenter = false,
                        topLeft = Offset(inset, inset),
                        size = arcSize,
                        style = Stroke(width = stroke * 2.2f, cap = StrokeCap.Round)
                    )
                    drawArc(
                        color = gaugeColor,
                        startAngle = 135f,
                        sweepAngle = 270f * sweepFraction,
                        useCenter = false,
                        topLeft = Offset(inset, inset),
                        size = arcSize,
                        style = Stroke(width = stroke, cap = StrokeCap.Round)
                    )
                }
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = "$displayPercent%",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Black,
                    color = if (boostEnabled && displayPercent > 100) gaugeColor else HudTextPrimary
                )
                Text(
                    text = "BOOST",
                    fontSize = 6.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = HudTextSecondary
                )
            }
        }

        Column(modifier = Modifier.weight(1f)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onOpenFullSheet),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.VolumeUp,
                        contentDescription = "Volume Booster",
                        tint = if (boostEnabled) gaugeColor else HudCyan,
                        modifier = Modifier.size(15.dp)
                    )
                    Spacer(modifier = Modifier.width(5.dp))
                    Text(
                        text = "Volume Booster",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = HudTextPrimary
                    )
                }
                Text(
                    text = if (boostEnabled) "$displayPercent% • LIMITER" else "100% • $limiterLabel",
                    fontSize = 9.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = if (boostEnabled) gaugeColor else HudTextSecondary
                )
            }
            Slider(
                value = displayPercent.toFloat(),
                onValueChange = { raw ->
                    onSetBoostPercent(((raw / 10f).toInt() * 10).coerceIn(100, 500))
                },
                valueRange = 100f..500f,
                colors = SliderDefaults.colors(
                    thumbColor = gaugeColor,
                    activeTrackColor = gaugeColor,
                    inactiveTrackColor = HudCyanDim
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(26.dp)
                    .testTag("hud_booster_slider")
            )
        }
    }
}

/**
 * Styled thin neon cyan vertical scrollbar thumb synchronized with a LazyGridState.
 */
@Composable
fun HudThinCyanScrollbar(
    gridState: LazyGridState,
    totalItems: Int,
    columns: Int = 2,
    modifier: Modifier = Modifier
) {
    val thumbState by remember(gridState, totalItems, columns) {
        derivedStateOf {
            val layout = gridState.layoutInfo
            val visibleCount = layout.visibleItemsInfo.size
            if (totalItems <= 0 || visibleCount >= totalItems) {
                null
            } else {
                val totalRows = ((totalItems + columns - 1) / columns).coerceAtLeast(1)
                val firstRow = gridState.firstVisibleItemIndex / columns
                val visibleRows = ((visibleCount + columns - 1) / columns).coerceAtLeast(1)
                val fraction = (visibleRows.toFloat() / totalRows.toFloat()).coerceIn(0.14f, 0.85f)
                val maxFirstRow = (totalRows - visibleRows).coerceAtLeast(1)
                val offset = (firstRow.toFloat() / maxFirstRow.toFloat()).coerceIn(0f, 1f)
                fraction to offset
            }
        }
    }

    val pair = thumbState ?: return
    Canvas(
        modifier = modifier
            .width(4.dp)
            .fillMaxHeight()
    ) {
        val (fraction, offsetFrac) = pair
        // Track
        drawRoundRect(
            color = HudCyanDim.copy(alpha = 0.45f),
            topLeft = Offset.Zero,
            size = Size(size.width, size.height),
            cornerRadius = CornerRadius(size.width, size.width)
        )
        // Thumb
        val thumbH = size.height * fraction
        val thumbY = (size.height - thumbH) * offsetFrac
        drawRoundRect(
            color = HudCyan.copy(alpha = 0.92f),
            topLeft = Offset(0f, thumbY),
            size = Size(size.width, thumbH),
            cornerRadius = CornerRadius(size.width, size.width)
        )
    }
}
