package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Equalizer
import androidx.compose.material.icons.rounded.Lyrics
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ui.theme.LocalReadableAccent

private data class TourStep(
    val icon: ImageVector,
    val title: String,
    val body: String,
    val actionLabel: String
)

private val TOUR_STEPS = listOf(
    TourStep(
        icon = Icons.Rounded.MusicNote,
        title = "1. Instant Demo Music Pack",
        body = "Four offline tracks are bundled right in your library so you can test playback, EQ, crossfade, and deck skins immediately—even before scanning local storage.",
        actionLabel = "Try Demo Tracks"
    ),
    TourStep(
        icon = Icons.Rounded.Equalizer,
        title = "2. Analog DSP & Soundscape Sandbox",
        body = "Open Menu 5 to blend Headphone Crossfeed, Tube Warmth, Vinyl Crackle, Vocal Isolator, or ambient Rain / Café noise underneath any song in real time.",
        actionLabel = "Open Audio DSP"
    ),
    TourStep(
        icon = Icons.Rounded.Album,
        title = "3. Retro Decks & Sleeve Flip",
        body = "Switch Now Playing between Standard One UI, Cassette, Walkman, or CD Jewel-Case skins, tilt with parallax, and flip the sleeve for Liner Notes.",
        actionLabel = "Preview Deck Skins"
    ),
    TourStep(
        icon = Icons.Rounded.Lyrics,
        title = "4. Word-by-Word Karaoke & Quotes",
        body = "Tap Lyrics on any demo track for enhanced word-by-word karaoke fill, dual-language translations, and one-tap shareable quote cards.",
        actionLabel = "Got It"
    )
)

@Composable
fun GuidedTourDialog(
    onOpenAudioDsp: () -> Unit,
    onOpenNowPlayingMenu: () -> Unit,
    onFinish: () -> Unit,
    onDismiss: () -> Unit
) {
    var stepIndex by remember { mutableIntStateOf(0) }
    val step = TOUR_STEPS[stepIndex]
    val accent = LocalReadableAccent.current

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = accent.copy(alpha = 0.16f),
                    modifier = Modifier.size(40.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(step.icon, contentDescription = null, tint = accent, modifier = Modifier.size(22.dp))
                    }
                }
                Spacer(modifier = Modifier.width(12.dp))
                Text("Audiophile Sandbox Tour", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(step.title, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold), color = MaterialTheme.colorScheme.onSurface)
                Text(step.body, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(modifier = Modifier.height(4.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TOUR_STEPS.indices.forEach { idx ->
                        Box(
                            modifier = Modifier
                                .padding(horizontal = 4.dp)
                                .size(if (idx == stepIndex) 10.dp else 7.dp)
                                .clip(CircleShape)
                                .background(if (idx == stepIndex) accent else MaterialTheme.colorScheme.outlineVariant)
                        )
                    }
                }
                if (stepIndex == 1) {
                    OutlinedButton(
                        onClick = { onDismiss(); onOpenAudioDsp() },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Jump to Audio DSP Sandbox")
                    }
                } else if (stepIndex == 2) {
                    OutlinedButton(
                        onClick = { onDismiss(); onOpenNowPlayingMenu() },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Jump to Deck Skins")
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (stepIndex < TOUR_STEPS.lastIndex) stepIndex++ else onFinish()
                }
            ) {
                Text(if (stepIndex < TOUR_STEPS.lastIndex) "Next" else "Finish")
            }
        },
        dismissButton = {
            TextButton(onClick = { if (stepIndex > 0) stepIndex-- else onDismiss() }) {
                Text(if (stepIndex > 0) "Back" else "Close")
            }
        }
    )
}
