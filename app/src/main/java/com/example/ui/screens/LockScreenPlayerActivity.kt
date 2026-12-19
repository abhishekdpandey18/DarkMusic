package com.example.ui.screens

import android.content.ComponentName
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.view.KeyEvent
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.example.DarkPlayerApplication
import com.example.domain.model.ThemeModeOption
import com.example.service.DarkPlayerMediaService
import com.example.ui.components.AlbumArtImage
import com.example.ui.theme.AdaptiveDarkScrim
import com.example.ui.theme.DarkPlayerTheme
import com.example.ui.theme.LightReadableInk
import com.example.ui.theme.ensureReadableOn
import com.google.common.util.concurrent.ListenableFuture
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Optional lock-screen player Activity (off by default in Settings).
 * Uses standard Activity window flags — zero overlay or accessibility permissions required.
 */
class LockScreenPlayerActivity : ComponentActivity() {

    private var controllerFuture: ListenableFuture<MediaController>? = null
    private var mediaController: MediaController? = null

    private var trackTitle by mutableStateOf("DARK-PLAYER")
    private var trackArtist by mutableStateOf("")
    private var artUri by mutableStateOf<Uri?>(null)
    private var isPlaying by mutableStateOf(false)
    private var volumeLongPressEnabled = false

    private val playerListener = object : Player.Listener {
        override fun onIsPlayingChanged(playing: Boolean) {
            isPlaying = playing
        }
        override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
            syncMeta()
        }
        override fun onPlaybackStateChanged(playbackState: Int) {
            syncMeta()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
            setShowWhenLocked(true)
            setTurnScreenOn(true)
        } else {
            @Suppress("DEPRECATION")
            window.addFlags(
                WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED or
                    WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON
            )
        }

        val app = application as DarkPlayerApplication
        connectController()

        setContent {
            val prefs by app.preferencesRepository.preferences.collectAsStateWithLifecycle(
                initialValue = com.example.domain.model.AppPreferences()
            )
            volumeLongPressEnabled = prefs.skin.volumeKeyLongPressSkip
            DarkPlayerTheme(
                themeMode = ThemeModeOption.AMOLED,
                accentOption = prefs.accentOption,
                skinConfig = prefs.skin
            ) {
                LockScreenCardContent(
                    title = trackTitle,
                    artist = trackArtist,
                    artUri = artUri,
                    isPlaying = isPlaying,
                    blurBackdrop = prefs.skin.lockScreenBlur && !prefs.lightweightMode,
                    onPrev = { mediaController?.seekToPreviousMediaItem() },
                    onPlayPause = {
                        mediaController?.let { c ->
                            if (c.isPlaying) c.pause() else c.play()
                        }
                    },
                    onNext = { mediaController?.seekToNextMediaItem() },
                    onDismiss = { finish() }
                )
            }
        }
    }

    override fun onKeyDown(keyCode: Int, event: KeyEvent?): Boolean {
        if (volumeLongPressEnabled &&
            (keyCode == KeyEvent.KEYCODE_VOLUME_UP || keyCode == KeyEvent.KEYCODE_VOLUME_DOWN)
        ) {
            event?.startTracking()
            return true
        }
        return super.onKeyDown(keyCode, event)
    }

    override fun onKeyLongPress(keyCode: Int, event: KeyEvent?): Boolean {
        if (volumeLongPressEnabled) {
            when (keyCode) {
                KeyEvent.KEYCODE_VOLUME_UP -> { mediaController?.seekToNextMediaItem(); return true }
                KeyEvent.KEYCODE_VOLUME_DOWN -> { mediaController?.seekToPreviousMediaItem(); return true }
            }
        }
        return super.onKeyLongPress(keyCode, event)
    }

    private fun connectController() {
        val token = SessionToken(this, ComponentName(this, DarkPlayerMediaService::class.java))
        controllerFuture = MediaController.Builder(this, token).buildAsync().also { future ->
            future.addListener({
                runCatching {
                    val controller = future.get()
                    mediaController = controller
                    controller.addListener(playerListener)
                    syncMeta()
                }
            }, ContextCompat.getMainExecutor(this))
        }
    }

    private fun syncMeta() {
        val c = mediaController ?: return
        val meta = c.currentMediaItem?.mediaMetadata
        trackTitle = meta?.title?.toString().orEmpty().ifBlank { "DARK-PLAYER" }
        trackArtist = meta?.artist?.toString().orEmpty()
        artUri = meta?.artworkUri
        isPlaying = c.isPlaying
    }

    override fun onDestroy() {
        mediaController?.removeListener(playerListener)
        controllerFuture?.let { MediaController.releaseFuture(it) }
        super.onDestroy()
    }
}

@Composable
private fun LockScreenCardContent(
    title: String,
    artist: String,
    artUri: Uri?,
    isPlaying: Boolean,
    blurBackdrop: Boolean,
    onPrev: () -> Unit,
    onPlayPause: () -> Unit,
    onNext: () -> Unit,
    onDismiss: () -> Unit
) {
    val clockText = SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date())
    val bgColor = MaterialTheme.colorScheme.background
    val onLockPrimary = ensureReadableOn(bgColor, preferred = MaterialTheme.colorScheme.onBackground, lightCandidate = LightReadableInk)
    val onLockSecondary = ensureReadableOn(bgColor, preferred = MaterialTheme.colorScheme.onSurfaceVariant, lightCandidate = Color(0xFFD5DAE6))
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(bgColor)
    ) {
        if (blurBackdrop && artUri != null) {
            AlbumArtImage(
                artUri = artUri,
                contentDescription = null,
                cornerRadius = 0.dp,
                targetSizePx = 180,
                preferRgb565 = true,
                modifier = Modifier
                    .fillMaxSize()
                    .blur(48.dp)
                    .alpha(0.38f)
            )
            // Adaptive protective scrim so white/bright album covers never wash out lock-screen text
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            listOf(
                                AdaptiveDarkScrim.copy(alpha = 0.72f),
                                AdaptiveDarkScrim.copy(alpha = 0.48f),
                                AdaptiveDarkScrim.copy(alpha = 0.80f)
                            )
                        )
                    )
            )
        }
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 28.dp, vertical = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = clockText,
                style = MaterialTheme.typography.displayLarge.copy(fontWeight = FontWeight.Light),
                color = onLockPrimary
            )

            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                AlbumArtImage(
                    artUri = artUri,
                    contentDescription = title,
                    cornerRadius = 28.dp,
                    targetSizePx = 560,
                    preferRgb565 = true,
                    modifier = Modifier
                        .fillMaxWidth(0.76f)
                        .aspectRatio(1f)
                )
                Spacer(modifier = Modifier.height(24.dp))
                Text(
                    text = title,
                    style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                    color = onLockPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = artist,
                    style = MaterialTheme.typography.bodyLarge,
                    color = onLockSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(28.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = onPrev) {
                        Icon(Icons.Rounded.SkipPrevious, contentDescription = "Previous", tint = onLockPrimary, modifier = Modifier.size(38.dp))
                    }
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier
                            .size(72.dp)
                            .clip(CircleShape)
                            .clickable(onClick = onPlayPause)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                contentDescription = if (isPlaying) "Pause" else "Play",
                                tint = MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier.size(38.dp)
                            )
                        }
                    }
                    IconButton(onClick = onNext) {
                        Icon(Icons.Rounded.SkipNext, contentDescription = "Next", tint = onLockPrimary, modifier = Modifier.size(38.dp))
                    }
                }
            }

            OutlinedButton(
                onClick = onDismiss,
                shape = RoundedCornerShape(24.dp)
            ) {
                Icon(Icons.Rounded.LockOpen, contentDescription = null, tint = onLockPrimary, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.padding(4.dp))
                Text("Dismiss", color = onLockPrimary)
            }
        }
    }
}
