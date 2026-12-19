package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.viewmodel.PlaybackUiState
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Ambient Desk Clock Stand Mode with subtle OLED pixel-shift burn-in guard.
 */
@Composable
fun DeskClockStandScreen(
    playback: PlaybackUiState,
    pixelShiftEnabled: Boolean,
    onPlayPause: () -> Unit,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    onClose: () -> Unit
) {
    BackHandler(onBack = onClose)
    var clockText by remember { mutableStateOf(formatClockNow()) }
    var dateText by remember { mutableStateOf(formatDateNow()) }
    var shiftTick by remember { mutableIntStateOf(0) }

    LaunchedEffect(Unit) {
        while (true) {
            clockText = formatClockNow()
            dateText = formatDateNow()
            delay(15_000L)
            shiftTick++
        }
    }

    val offsetX = if (pixelShiftEnabled) ((shiftTick % 5) - 2) * 3 else 0
    val offsetY = if (pixelShiftEnabled) (((shiftTick / 2) % 5) - 2) * 3 else 0

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
            .padding(24.dp)
    ) {
        IconButton(
            onClick = onClose,
            modifier = Modifier.align(Alignment.TopEnd)
        ) {
            Icon(Icons.Rounded.Close, contentDescription = "Exit stand mode", tint = Color.White.copy(alpha = 0.72f))
        }

        Column(
            modifier = Modifier
                .align(Alignment.Center)
                .offset { IntOffset(offsetX, offsetY) },
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = dateText.uppercase(Locale.getDefault()),
                style = MaterialTheme.typography.labelLarge,
                color = Color(0xFFF59E0B).copy(alpha = 0.85f),
                letterSpacing = 2.sp
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = clockText,
                fontSize = 84.sp,
                fontWeight = FontWeight.Light,
                color = Color.White.copy(alpha = 0.92f),
                style = MaterialTheme.typography.displayLarge.copy(fontFeatureSettings = "tnum")
            )
            Spacer(modifier = Modifier.height(20.dp))
            playback.currentTrack?.let { track ->
                Text(
                    text = track.title,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = Color.White.copy(alpha = 0.88f)
                )
                Text(
                    text = track.artist,
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color.White.copy(alpha = 0.6f)
                )
            }
            Spacer(modifier = Modifier.height(28.dp))
            Row(
                horizontalArrangement = Arrangement.spacedBy(24.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onPrevious) {
                    Icon(Icons.Rounded.SkipPrevious, contentDescription = "Previous", tint = Color.White.copy(alpha = 0.85f), modifier = Modifier.size(34.dp))
                }
                Surface(
                    shape = CircleShape,
                    color = Color.White.copy(alpha = 0.14f),
                    modifier = Modifier.size(68.dp).clickable(onClick = onPlayPause)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = if (playback.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                            contentDescription = "Play or pause",
                            tint = Color.White,
                            modifier = Modifier.size(38.dp)
                        )
                    }
                }
                IconButton(onClick = onNext) {
                    Icon(Icons.Rounded.SkipNext, contentDescription = "Next", tint = Color.White.copy(alpha = 0.85f), modifier = Modifier.size(34.dp))
                }
            }
        }
    }
}

private fun formatClockNow(): String =
    SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date())

private fun formatDateNow(): String =
    SimpleDateFormat("EEE, MMM d", Locale.getDefault()).format(Date())
