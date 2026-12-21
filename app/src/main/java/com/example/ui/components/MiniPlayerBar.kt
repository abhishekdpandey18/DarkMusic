package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.foundation.background
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.domain.model.GestureAction
import com.example.domain.model.GestureMap
import com.example.domain.model.MiniPlayerStyle
import com.example.domain.model.MiniProgressPosition
import com.example.domain.model.Track
import com.example.ui.theme.LocalReadableAccent
import com.example.ui.theme.LocalSkinConfig
import kotlinx.coroutines.flow.StateFlow

@Composable
fun MiniPlayerBar(
    track: Track,
    isPlaying: Boolean,
    positionMsFlow: StateFlow<Long>,
    durationMs: Long,
    gestures: GestureMap,
    onTap: () -> Unit,
    onPlayPause: () -> Unit,
    onNext: () -> Unit,
    onExecuteGesture: (GestureAction) -> Unit,
    onPrevious: () -> Unit = {},
    onToggleFavorite: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val skin = LocalSkinConfig.current
    val density = LocalDensity.current
    val swipePx = remember(skin.swipeThresholdDp, density) {
        with(density) { skin.swipeThresholdDp.coerceIn(32f, 120f).dp.toPx() }
    }
    var hDrag by remember { mutableFloatStateOf(0f) }
    var vDrag by remember { mutableFloatStateOf(0f) }

    val horizontalPad = when (skin.miniPlayerStyle) {
        MiniPlayerStyle.FULL_WIDTH -> 0.dp
        MiniPlayerStyle.DOCKED_PILL -> 12.dp
        MiniPlayerStyle.FLOATING_GLASS -> 16.dp
    }
    val shape = when (skin.miniPlayerStyle) {
        MiniPlayerStyle.FULL_WIDTH -> RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp)
        MiniPlayerStyle.DOCKED_PILL -> RoundedCornerShape(skin.cornerRadiusDp.dp)
        MiniPlayerStyle.FLOATING_GLASS -> RoundedCornerShape(28.dp)
    }
    val bgAlpha = when (skin.miniPlayerStyle) {
        MiniPlayerStyle.FLOATING_GLASS -> 0.78f
        else -> 0.96f
    }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .padding(
                start = horizontalPad,
                end = horizontalPad,
                top = 6.dp,
                bottom = skin.miniPlayerBottomMarginDp.coerceIn(0f, 32f).dp
            )
            .pointerInput(track.id, gestures, swipePx) {
                detectTapGestures(
                    onTap = { onTap() },
                    onDoubleTap = { onExecuteGesture(gestures.miniDoubleTap) },
                    onLongPress = { onExecuteGesture(gestures.miniLongPress) }
                )
            }
            .pointerInput(track.id, gestures, swipePx) {
                detectHorizontalDragGestures(
                    onDragStart = { hDrag = 0f },
                    onHorizontalDrag = { _, d -> hDrag += d },
                    onDragEnd = {
                        if (hDrag < -swipePx) onExecuteGesture(gestures.miniSwipeLeft)
                        else if (hDrag > swipePx) onExecuteGesture(gestures.miniSwipeRight)
                        hDrag = 0f
                    }
                )
            }
            .pointerInput(track.id, gestures, swipePx) {
                detectVerticalDragGestures(
                    onDragStart = { vDrag = 0f },
                    onVerticalDrag = { _, d -> vDrag += d },
                    onDragEnd = {
                        if (vDrag < -swipePx * 0.75f) onExecuteGesture(gestures.miniSwipeUp)
                        else if (vDrag > swipePx * 0.75f) onExecuteGesture(gestures.miniSwipeDown)
                        vDrag = 0f
                    }
                )
            }
            .testTag("mini_player_bar"),
        shape = shape,
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = bgAlpha),
        border = BorderStroke(
            width = if (skin.miniPlayerStyle == MiniPlayerStyle.FLOATING_GLASS) 1.dp else 0.75.dp,
            color = MaterialTheme.colorScheme.outline.copy(alpha = if (skin.miniPlayerStyle == MiniPlayerStyle.FLOATING_GLASS) 0.85f else 0.5f)
        ),
        tonalElevation = if (skin.miniPlayerStyle == MiniPlayerStyle.FLOATING_GLASS) 12.dp else 8.dp,
        shadowElevation = if (skin.miniPlayerStyle == MiniPlayerStyle.FLOATING_GLASS) 14.dp else 10.dp
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            if (skin.miniProgressPosition == MiniProgressPosition.TOP) {
                MiniPlayerProgressLine(positionMsFlow = positionMsFlow, durationMs = durationMs)
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 10.dp, end = 4.dp, top = 7.dp, bottom = 7.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                AlbumArtImage(
                    artUri = track.albumArtUri,
                    contentDescription = track.album,
                    cornerRadius = (skin.cornerRadiusDp * 0.55f).coerceIn(4f, 16f).dp,
                    targetSizePx = 144,
                    preferRgb565 = true,
                    modifier = Modifier.size(46.dp)
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = track.title,
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = track.artist,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (skin.miniShowFavorite) {
                    IconButton(onClick = onToggleFavorite, modifier = Modifier.testTag("mini_fav_button")) {
                        Icon(
                            if (track.isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                            contentDescription = "Toggle favorite",
                            tint = if (track.isFavorite) LocalReadableAccent.current else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(21.dp)
                        )
                    }
                }
                if (skin.miniShowPrev) {
                    IconButton(onClick = onPrevious, modifier = Modifier.testTag("mini_prev_button")) {
                        Icon(
                            Icons.Rounded.SkipPrevious,
                            contentDescription = "Previous track",
                            tint = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                }
                Box(contentAlignment = Alignment.Center) {
                    if (skin.miniProgressPosition == MiniProgressPosition.CIRCULAR_RING) {
                        val pos by positionMsFlow.collectAsStateWithLifecycle()
                        val progress = if (durationMs > 0L) (pos.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f) else 0f
                        CircularProgressIndicator(
                            progress = { progress },
                            strokeWidth = 2.5.dp,
                            color = MaterialTheme.colorScheme.primary,
                            trackColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f),
                            modifier = Modifier.size(40.dp)
                        )
                    }
                    IconButton(onClick = onPlayPause, modifier = Modifier.testTag("mini_play_pause_button")) {
                        Icon(
                            if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                            contentDescription = stringResource(if (isPlaying) R.string.action_pause else R.string.action_play),
                            tint = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.size(27.dp)
                        )
                    }
                }
                if (skin.miniShowNext) {
                    IconButton(onClick = onNext, modifier = Modifier.testTag("mini_next_button")) {
                        Icon(
                            Icons.Rounded.SkipNext,
                            contentDescription = stringResource(R.string.action_next),
                            tint = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.size(25.dp)
                        )
                    }
                }
            }
            if (skin.miniProgressPosition == MiniProgressPosition.BOTTOM) {
                MiniPlayerProgressLine(positionMsFlow = positionMsFlow, durationMs = durationMs)
            }
        }
    }
}

@Composable
private fun MiniPlayerProgressLine(
    positionMsFlow: StateFlow<Long>,
    durationMs: Long
) {
    val positionMs by positionMsFlow.collectAsStateWithLifecycle()
    val progress = if (durationMs > 0L) (positionMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f) else 0f
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .height(2.5.dp)
            .clip(RoundedCornerShape(2.dp))
            .background(MaterialTheme.colorScheme.outline.copy(alpha = 0.16f))
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(2.5.dp)
                .graphicsLayer {
                    scaleX = progress
                    transformOrigin = TransformOrigin(0f, 0.5f)
                }
                .background(MaterialTheme.colorScheme.primary)
        )
    }
}
