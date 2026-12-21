package com.example.ui.components

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp

/**
 * Standardized critically-damped Samsung One UI spring physics specs (Layer 3).
 * Zero bouncy overshoot; pure GPU RenderThread feel at 60/120Hz.
 */
@Immutable
object OneUiSprings {
    val Sheet = spring<Float>(
        dampingRatio = Spring.DampingRatioNoBouncy,
        stiffness = Spring.StiffnessMediumLow
    )

    val SheetOffset = spring<IntOffset>(
        dampingRatio = Spring.DampingRatioNoBouncy,
        stiffness = Spring.StiffnessMediumLow
    )

    val Press = spring<Float>(
        dampingRatio = Spring.DampingRatioNoBouncy,
        stiffness = Spring.StiffnessMedium
    )

    val SliderThumb = spring<Float>(
        dampingRatio = Spring.DampingRatioNoBouncy,
        stiffness = Spring.StiffnessHigh
    )
}

/**
 * Tactile 0.98f press-scale feedback executed strictly in the GPU draw phase
 * (graphicsLayer) so pressing cards or controls triggers zero layout passes.
 */
fun Modifier.oneUiPressScale(
    interactionSource: InteractionSource,
    pressedScale: Float = 0.98f
): Modifier = composed {
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed) pressedScale else 1f,
        animationSpec = OneUiSprings.Press,
        label = "oneUiPressScale"
    )
    this.graphicsLayer {
        scaleX = scale
        scaleY = scale
        transformOrigin = TransformOrigin.Center
    }
}

/**
 * Draw-phase Predictive Back scaling + directional parallax shift for Android 14+.
 * Scales the foreground surface down cleanly to 0.93f while translating slightly
 * toward the gesture direction without triggering any measure/layout pass.
 */
fun Modifier.oneUiPredictiveBack(
    progress: Float,
    swipeEdge: Int
): Modifier = this.graphicsLayer {
    val p = progress.coerceIn(0f, 1f)
    val scale = 1f - (p * 0.07f)
    val direction = if (swipeEdge == 0) 1f else -1f
    scaleX = scale
    scaleY = scale
    translationX = direction * p * 28.dp.toPx()
    alpha = 1f - (p * 0.14f)
    transformOrigin = TransformOrigin.Center
}
