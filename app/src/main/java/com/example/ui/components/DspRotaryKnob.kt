package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun DspRotaryKnob(
    label: String,
    valueText: String,
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    onValueChange: (Float) -> Unit,
    enabled: Boolean = true,
    size: Dp = 68.dp,
    modifier: Modifier = Modifier
) {
    val span = (valueRange.endInclusive - valueRange.start).coerceAtLeast(0.001f)
    val norm = ((value - valueRange.start) / span).coerceIn(0f, 1f)
    val zeroNorm = ((0f - valueRange.start) / span).coerceIn(0f, 1f)
    val isBipolar = valueRange.start < 0f && valueRange.endInclusive > 0f

    val accent = if (enabled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f)
    val trackColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.65f)
    val bgColor = MaterialTheme.colorScheme.surfaceVariant

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
    ) {
        Canvas(
            modifier = Modifier
                .size(size)
                .pointerInput(enabled, value, valueRange) {
                    if (!enabled) return@pointerInput
                    detectVerticalDragGestures { change, dragAmount ->
                        change.consume()
                        val delta = (-dragAmount / 180f) * span
                        onValueChange((value + delta).coerceIn(valueRange.start, valueRange.endInclusive))
                    }
                }
        ) {
            val strokeW = 5.dp.toPx()
            val pad = strokeW + 2.dp.toPx()
            val arcSize = Size(this.size.width - pad * 2f, this.size.height - pad * 2f)
            val topLeft = Offset(pad, pad)
            val startAngle = 135f
            val sweepTotal = 270f

            // Inner dial face
            drawCircle(
                color = bgColor,
                radius = arcSize.width * 0.41f,
                center = center
            )

            // Base track arc
            drawArc(
                color = trackColor,
                startAngle = startAngle,
                sweepAngle = sweepTotal,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = strokeW, cap = StrokeCap.Round)
            )

            // Active value arc
            if (isBipolar) {
                val zeroDeg = startAngle + sweepTotal * zeroNorm
                val valDeg = startAngle + sweepTotal * norm
                drawArc(
                    color = accent,
                    startAngle = minOf(zeroDeg, valDeg),
                    sweepAngle = kotlin.math.abs(valDeg - zeroDeg),
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(width = strokeW, cap = StrokeCap.Round)
                )
            } else {
                drawArc(
                    color = accent,
                    startAngle = startAngle,
                    sweepAngle = sweepTotal * norm,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(width = strokeW, cap = StrokeCap.Round)
                )
            }

            // Indicator needle dot
            val angleRad = ((startAngle + sweepTotal * norm) * PI / 180.0)
            val dotR = arcSize.width * 0.30f
            val dotCenter = Offset(
                center.x + (cos(angleRad) * dotR).toFloat(),
                center.y + (sin(angleRad) * dotR).toFloat()
            )
            drawCircle(color = accent, radius = 3.5.dp.toPx(), center = dotCenter)
        }
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
            color = MaterialTheme.colorScheme.onSurface
        )
        Text(
            text = valueText,
            style = MaterialTheme.typography.labelSmall,
            color = accent
        )
    }
}
