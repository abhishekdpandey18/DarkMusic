package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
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
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SkipNext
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.domain.model.GestureAction
import com.example.domain.model.GestureMap
import com.example.domain.model.Track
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
    modifier: Modifier = Modifier
) {
    val skin = LocalSkinConfig.current
    var hDrag by remember { mutableFloatStateOf(0f) }
    var vDrag by remember { mutableFloatStateOf(0f) }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 8.dp)
            .pointerInput(track.id, gestures) {
                detectTapGestures(
                    onTap = { onTap() },
                    onDoubleTap = { onExecuteGesture(gestures.miniDoubleTap) },
                    onLongPress = { onExecuteGesture(gestures.miniLongPress) }
                )
            }
            .pointerInput(track.id, gestures) {
                detectHorizontalDragGestures(
                    onDragStart = { hDrag = 0f },
                    onHorizontalDrag = { _, d -> hDrag += d },
                    onDragEnd = {
                        if (hDrag < -80f) onExecuteGesture(gestures.miniSwipeLeft)
                        else if (hDrag > 80f) onExecuteGesture(gestures.miniSwipeRight)
                        hDrag = 0f
                    }
                )
            }
            .pointerInput(track.id, gestures) {
                detectVerticalDragGestures(
                    onDragStart = { vDrag = 0f },
                    onVerticalDrag = { _, d -> vDrag += d },
                    onDragEnd = {
                        if (vDrag < -60f) onExecuteGesture(gestures.miniSwipeUp)
                        else if (vDrag > 60f) onExecuteGesture(gestures.miniSwipeDown)
                        vDrag = 0f
                    }
                )
            }
            .testTag("mini_player_bar"),
        shape = RoundedCornerShape(skin.cornerRadiusDp.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.96f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.6f)),
        tonalElevation = 8.dp,
        shadowElevation = 10.dp
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            MiniPlayerProgressLine(
                positionMsFlow = positionMsFlow,
                durationMs = durationMs
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 10.dp, end = 6.dp, top = 7.dp, bottom = 9.dp),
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
                IconButton(onClick = onPlayPause, modifier = Modifier.testTag("mini_play_pause_button")) {
                    Icon(
                        if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                        contentDescription = stringResource(if (isPlaying) R.string.action_pause else R.string.action_play),
                        tint = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.size(28.dp)
                    )
                }
                IconButton(onClick = onNext, modifier = Modifier.testTag("mini_next_button")) {
                    Icon(
                        Icons.Rounded.SkipNext,
                        contentDescription = stringResource(R.string.action_next),
                        tint = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.size(26.dp)
                    )
                }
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
    LinearProgressIndicator(
        progress = { progress },
        color = MaterialTheme.colorScheme.primary,
        trackColor = Color.Transparent,
        modifier = Modifier
            .fillMaxWidth()
            .height(2.5.dp)
            .padding(horizontal = 16.dp)
            .clip(RoundedCornerShape(2.dp))
    )
}
