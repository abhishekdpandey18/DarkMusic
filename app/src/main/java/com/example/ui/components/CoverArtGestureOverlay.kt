package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FastForward
import androidx.compose.material.icons.rounded.FastRewind
import androidx.compose.material.icons.rounded.Lyrics
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.domain.model.CoverDoubleTapAction
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Interactive left/right double-tap overlay for Now Playing cover art.
 * Shows a smooth radial ripple and floating pill feedback badge on trigger.
 */
@Composable
fun CoverArtGestureOverlay(
    enabled: Boolean,
    seekSeconds: Int,
    leftAction: CoverDoubleTapAction,
    rightAction: CoverDoubleTapAction,
    onActionTriggered: (CoverDoubleTapAction) -> Unit,
    onSingleTap: (() -> Unit)? = null,
    onLongPress: (() -> Unit)? = null,
    hudStyle: Boolean = false,
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    val scope = rememberCoroutineScope()
    val haptic = LocalHapticFeedback.current

    var feedbackSide by remember { mutableIntStateOf(0) } // -1 left, 1 right, 0 none
    var feedbackAction by remember { mutableStateOf<CoverDoubleTapAction?>(null) }
    var tapCount by remember { mutableIntStateOf(0) }
    val rippleRadius = remember { Animatable(0f) }
    val rippleAlpha = remember { Animatable(0f) }

    fun triggerSide(side: Int, action: CoverDoubleTapAction) {
        if (!enabled || action == CoverDoubleTapAction.NONE) return
        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        onActionTriggered(action)
        feedbackSide = side
        feedbackAction = action
        tapCount++
        val currentToken = tapCount
        scope.launch {
            rippleRadius.snapTo(0.18f)
            rippleAlpha.snapTo(0.45f)
            launch {
                rippleRadius.animateTo(1.25f, tween(420, easing = FastOutSlowInEasing))
            }
            launch {
                rippleAlpha.animateTo(0f, tween(460, easing = FastOutSlowInEasing))
            }
            delay(650)
            if (tapCount == currentToken) {
                feedbackSide = 0
                feedbackAction = null
            }
        }
    }

    Box(
        modifier = modifier
            .testTag("cover_art_gesture_overlay")
            .pointerInput(enabled, leftAction, rightAction, onSingleTap, onLongPress) {
                detectTapGestures(
                    onTap = { onSingleTap?.invoke() },
                    onLongPress = { onLongPress?.invoke() },
                    onDoubleTap = { offset ->
                        if (!enabled) return@detectTapGestures
                        if (offset.x < size.width / 2f) {
                            triggerSide(-1, leftAction)
                        } else {
                            triggerSide(1, rightAction)
                        }
                    }
                )
            }
    ) {
        content()

        // Radial ripple overlay on triggered half
        if (feedbackSide != 0 && rippleAlpha.value > 0.01f) {
            val accent = MaterialTheme.colorScheme.primary
            Canvas(modifier = Modifier.fillMaxSize()) {
                val centerX = if (feedbackSide < 0) size.width * 0.22f else size.width * 0.78f
                val maxR = size.height * 0.85f
                drawCircle(
                    color = accent.copy(alpha = rippleAlpha.value * 0.65f),
                    radius = maxR * rippleRadius.value,
                    center = Offset(centerX, size.height / 2f)
                )
                drawCircle(
                    color = Color.White.copy(alpha = rippleAlpha.value * 0.35f),
                    radius = maxR * rippleRadius.value * 0.55f,
                    center = Offset(centerX, size.height / 2f)
                )
            }
        }

        // Pill badge on Left / Right half
        Row(modifier = Modifier.fillMaxSize()) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight(),
                contentAlignment = Alignment.Center
            ) {
                androidx.compose.animation.AnimatedVisibility(
                    visible = feedbackSide == -1 && feedbackAction != null,
                    enter = fadeIn(tween(120)) + scaleIn(tween(140), initialScale = 0.85f),
                    exit = fadeOut(tween(180)) + scaleOut(tween(180), targetScale = 0.9f)
                ) {
                    feedbackAction?.let { GestureFeedbackPill(it, seekSeconds, hudStyle) }
                }
            }
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight(),
                contentAlignment = Alignment.Center
            ) {
                androidx.compose.animation.AnimatedVisibility(
                    visible = feedbackSide == 1 && feedbackAction != null,
                    enter = fadeIn(tween(120)) + scaleIn(tween(140), initialScale = 0.85f),
                    exit = fadeOut(tween(180)) + scaleOut(tween(180), targetScale = 0.9f)
                ) {
                    feedbackAction?.let { GestureFeedbackPill(it, seekSeconds, hudStyle) }
                }
            }
        }
    }
}

@Composable
private fun GestureFeedbackPill(
    action: CoverDoubleTapAction,
    seekSeconds: Int,
    hudStyle: Boolean = false
) {
    val (icon, label) = remember(action, seekSeconds, hudStyle) {
        when (action) {
            CoverDoubleTapAction.SEEK_BACKWARD -> Icons.Rounded.FastRewind to if (hudStyle) "<< -${seekSeconds}s" else "-${seekSeconds}s"
            CoverDoubleTapAction.SEEK_FORWARD -> Icons.Rounded.FastForward to if (hudStyle) "+${seekSeconds}s >>" else "+${seekSeconds}s"
            CoverDoubleTapAction.PLAY_PAUSE -> Icons.Rounded.PlayArrow to "Play/Pause"
            CoverDoubleTapAction.PREV_TRACK -> Icons.Rounded.SkipPrevious to "Previous"
            CoverDoubleTapAction.NEXT_TRACK -> Icons.Rounded.SkipNext to "Next"
            CoverDoubleTapAction.TOGGLE_FAVORITE -> Icons.Rounded.Favorite to "Favorite"
            CoverDoubleTapAction.TOGGLE_LYRICS -> Icons.Rounded.Lyrics to "Lyrics"
            CoverDoubleTapAction.NONE -> Icons.Rounded.PlayArrow to ""
        }
    }
    val tint = if (hudStyle) Color(0xFF00E5FF) else Color.White
    Column(
        modifier = Modifier
            .clip(RoundedCornerShape(if (hudStyle) 12.dp else 20.dp))
            .background(Color.Black.copy(alpha = if (hudStyle) 0.84f else 0.74f))
            .padding(horizontal = 12.dp, vertical = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = tint,
            modifier = Modifier.size(if (hudStyle) 22.dp else 28.dp)
        )
        Text(
            text = label,
            style = if (hudStyle) MaterialTheme.typography.labelMedium else MaterialTheme.typography.labelLarge,
            color = tint,
            fontWeight = FontWeight.Bold
        )
    }
}
