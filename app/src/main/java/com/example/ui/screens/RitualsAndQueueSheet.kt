package com.example.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Loop
import androidx.compose.material.icons.rounded.Radio
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.local.TrackBookmarkEntity
import com.example.domain.model.Track
import com.example.ui.util.formatDuration

/**
 * Modular One UI tools sheet housing Batch 3 Queue & Listening Rituals:
 * - A-B Loop Section Repeater
 * - Timestamped Track Bookmarks
 * - Half-Star Track Rating (0.5★..5.0★)
 * - Offline Smart Mood/Energy Radio
 * - Pomodoro Focus Timer
 * - Morning Music Alarm
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RitualsAndLoopSheet(
    currentTrack: Track?,
    currentPositionMs: Long,
    loopStartMs: Long?,
    loopEndMs: Long?,
    bookmarks: List<TrackBookmarkEntity>,
    currentHalfStars: Int,
    pomodoroActive: Boolean,
    pomodoroRemainingLabel: String,
    alarmEnabled: Boolean,
    alarmHour: Int,
    alarmMinute: Int,
    onSetLoopA: (Long) -> Unit,
    onSetLoopB: (Long) -> Unit,
    onClearLoop: () -> Unit,
    onAddBookmark: (Long, String) -> Unit,
    onDeleteBookmark: (Long) -> Unit,
    onSeek: (Long) -> Unit,
    onSetRating: (Int) -> Unit,
    onStartMoodRadio: (String) -> Unit,
    onTogglePomodoro: (Int, Int) -> Unit,
    onSetAlarm: (Boolean, Int, Int) -> Unit,
    onUndoQueue: () -> Unit,
    onDismiss: () -> Unit
) {
    var noteText by remember { mutableStateOf("") }
    var workMin by remember { mutableIntStateOf(25) }
    var breakMin by remember { mutableIntStateOf(5) }
    var hr by remember { mutableIntStateOf(alarmHour) }
    var mn by remember { mutableIntStateOf(alarmMinute) }

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "A-B Loop, Bookmarks & Rituals",
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)
            )

            // A-B Loop Card
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Loop, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("A-B Section Repeater", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                    }
                    Text(
                        text = "A: ${loopStartMs?.let(::formatDuration) ?: "—"}   •   B: ${loopEndMs?.let(::formatDuration) ?: "—"}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedButton(onClick = { onSetLoopA(currentPositionMs) }, modifier = Modifier.weight(1f)) { Text("Set A") }
                        OutlinedButton(onClick = { onSetLoopB(currentPositionMs) }, modifier = Modifier.weight(1f)) { Text("Set B") }
                        OutlinedButton(onClick = onClearLoop, modifier = Modifier.weight(1f)) { Text("Clear") }
                    }
                }
            }

            // Half-Star Rating
            if (currentTrack != null) {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.Star, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                "Rating: ${if (currentHalfStars > 0) "${currentHalfStars / 2.0} ★" else "Unrated"}",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                            )
                        }
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            (2..10 step 2).forEach { hs ->
                                FilterChip(
                                    selected = currentHalfStars == hs,
                                    onClick = { onSetRating(hs) },
                                    label = { Text("${hs / 2}★") }
                                )
                            }
                            FilterChip(
                                selected = currentHalfStars == 0,
                                onClick = { onSetRating(0) },
                                label = { Text("Clear") }
                            )
                        }
                    }
                }

                // Timestamped Bookmarks
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.BookmarkAdd, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Timestamped Bookmarks", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                        }
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = noteText,
                                onValueChange = { noteText = it },
                                label = { Text("Note at ${formatDuration(currentPositionMs)}") },
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            Button(onClick = {
                                onAddBookmark(currentPositionMs, noteText.ifBlank { "Saved moment" })
                                noteText = ""
                            }) { Text("Save") }
                        }
                        bookmarks.forEach { bm ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onSeek(bm.positionMs) }
                                    .padding(vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = formatDuration(bm.positionMs),
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Text(bm.note, style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
                                IconButton(onClick = { onDeleteBookmark(bm.id) }) {
                                    Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete bookmark", modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                    }
                }
            }

            // Offline Mood / Energy Radio
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Radio, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Offline Mood Radio", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                    }
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf("Chill", "Focus", "Energy", "Acoustic", "Favorites").forEach { mood ->
                            FilterChip(
                                selected = false,
                                onClick = { onStartMoodRadio(mood) },
                                label = { Text(mood) }
                            )
                        }
                    }
                }
            }

            // Pomodoro Focus Timer
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.Timer, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Pomodoro Focus Timer", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                        }
                        Text(
                            text = if (pomodoroActive) pomodoroRemainingLabel else "${workMin}/${breakMin}m",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(25 to 5, 45 to 10, 50 to 10).forEach { (w, b) ->
                            FilterChip(
                                selected = workMin == w,
                                onClick = { workMin = w; breakMin = b },
                                label = { Text("${w}/${b}m") }
                            )
                        }
                        Spacer(modifier = Modifier.weight(1f))
                        Button(onClick = { onTogglePomodoro(workMin, breakMin) }) {
                            Text(if (pomodoroActive) "Stop" else "Start")
                        }
                    }
                }
            }

            // Morning Music Alarm
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.Alarm, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Morning Music Alarm", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                        }
                        Switch(checked = alarmEnabled, onCheckedChange = { onSetAlarm(it, hr, mn) })
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        OutlinedButton(onClick = { hr = (hr + 1) % 24; onSetAlarm(alarmEnabled, hr, mn) }) {
                            Text(String.format("%02d hr", hr))
                        }
                        OutlinedButton(onClick = { mn = (mn + 5) % 60; onSetAlarm(alarmEnabled, hr, mn) }) {
                            Text(String.format("%02d min", mn))
                        }
                        Spacer(modifier = Modifier.weight(1f))
                        OutlinedButton(onClick = onUndoQueue) {
                            Icon(Icons.Rounded.History, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Undo Queue")
                        }
                    }
                }
            }
        }
    }
}
