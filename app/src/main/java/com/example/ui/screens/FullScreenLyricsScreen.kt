package com.example.ui.screens

import android.view.WindowManager
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.domain.model.AppPreferences
import com.example.domain.model.LyricAnimationPreset
import com.example.domain.model.LyricFontWeightOption
import com.example.domain.model.LyricsAlignment
import com.example.domain.model.StudioConfig
import com.example.ui.components.AlbumArtImage
import com.example.ui.components.HudWaveformVisualizer
import com.example.ui.components.KineticLyricLine
import com.example.ui.components.LocalAdaptiveLayoutInfo
import com.example.ui.components.findHostActivity
import com.example.ui.theme.AccentCyan
import com.example.ui.theme.AmoledBackground
import com.example.ui.theme.AmoledSurface
import com.example.ui.viewmodel.PlaybackUiState
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.StateFlow
import kotlin.math.abs

/**
 * 100% distraction-free Full-Screen Animated Lyrics Mode.
 * - Pure AMOLED #000000 canvas with subtle pulsing cyan ambient glow.
 * - In landscape/wide mode, renders Concept 04 split HUD: glowing album art + live visualizer
 *   on the left, kinetic scrolling synced lyrics on the right.
 * - Keeps screen awake (FLAG_KEEP_SCREEN_ON) and hides system bars while active.
 * - Tap anywhere to temporarily reveal minimal playback controls + live style customizer (auto-hides).
 */
@Composable
fun FullScreenLyricsScreen(
    playback: PlaybackUiState,
    positionMsFlow: StateFlow<Long>,
    prefs: AppPreferences,
    onPlayPause: () -> Unit,
    onNext: () -> Unit,
    onPrevious: () -> Unit,
    onSeek: (Long) -> Unit,
    onUpdateStudio: ((StudioConfig) -> StudioConfig) -> Unit,
    onClose: () -> Unit,
    visualizerLevels: FloatArray = FloatArray(0)
) {
    val context = LocalContext.current
    val view = LocalView.current
    val adaptive = LocalAdaptiveLayoutInfo.current

    // Keep screen awake and immerse system bars while full-screen lyrics are open
    DisposableEffect(Unit) {
        val activity = context.findHostActivity()
        val window = activity?.window
        val hadKeepOn = window?.attributes?.flags?.and(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON) != 0
        window?.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        val controller = window?.let { WindowCompat.getInsetsController(it, view) }
        controller?.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        controller?.hide(WindowInsetsCompat.Type.systemBars())

        onDispose {
            if (!hadKeepOn) {
                window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
            }
            controller?.show(WindowInsetsCompat.Type.systemBars())
        }
    }

    var controlsVisible by remember { mutableStateOf(true) }
    var showCustomizer by remember { mutableStateOf(false) }
    var interactionTick by remember { mutableIntStateOf(0) }

    BackHandler {
        if (showCustomizer) showCustomizer = false else onClose()
    }

    // Auto-hide controls after 3.5s when customizer drawer is closed
    LaunchedEffect(controlsVisible, showCustomizer, interactionTick) {
        if (controlsVisible && !showCustomizer) {
            delay(3500L)
            controlsVisible = false
        }
    }

    val studio = prefs.studio
    val skin = prefs.skin
    val pro = studio.proOptions
    val hideBlankBreaks = pro.getBool("lyr_hide_instrumental")
    val showTimestamps = pro.getBool("lyr_show_timestamps")
    val tapToSeek = pro.getBool("lyr_tap_to_seek")
    val lyrics = remember(playback.lyrics, hideBlankBreaks) {
        if (hideBlankBreaks) playback.lyrics.filter { it.text.isNotBlank() } else playback.lyrics
    }
    val track = playback.currentTrack
    val rawPosMs by positionMsFlow.collectAsStateWithLifecycle()
    val adjustedPosMs = rawPosMs + skin.lyricsOffsetMs
    val isSynced = remember(lyrics) { lyrics.any { it.timeMs >= 0L } }
    val activeIdx by remember(lyrics, adjustedPosMs, isSynced) {
        derivedStateOf {
            if (!isSynced) -1 else lyrics.indexOfLast { it.timeMs <= adjustedPosMs }
        }
    }

    val listState = rememberLazyListState()
    LaunchedEffect(activeIdx) {
        if (activeIdx >= 0) {
            listState.animateScrollToItem(index = (activeIdx - 2).coerceAtLeast(0))
        }
    }

    // Ambient cyan breathing pulse behind active line
    val infinite = rememberInfiniteTransition(label = "fs_lyrics_ambient")
    val glowAlpha by infinite.animateFloat(
        initialValue = 0.08f,
        targetValue = 0.22f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 3600, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "fs_lyrics_glow"
    )
    val allowBlur = !prefs.lightweightMode && prefs.ramTier.allowRealTimeBlur

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(AmoledBackground)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null
            ) {
                if (showCustomizer) {
                    showCustomizer = false
                    interactionTick++
                } else {
                    controlsVisible = !controlsVisible
                    if (controlsVisible) interactionTick++
                }
            }
            .testTag("fullscreen_lyrics_root")
    ) {
        // Subtle cyan center ambient aura
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.radialGradient(
                        colors = listOf(
                            AccentCyan.copy(alpha = glowAlpha),
                            Color.Transparent
                        )
                    )
                )
        )

        val tabletScaleBoost = if (adaptive.isExpandedWidth) 6f else if (adaptive.isMediumOrExpandedWidth) 3f else 0f
        val effectiveSizeSp = (studio.fullScreenLyricsSizeSp + tabletScaleBoost).coerceIn(18f, 52f)
        val horizontalPad = if (adaptive.isLandscape) 24.dp else if (adaptive.isExpandedWidth) 88.dp else if (adaptive.isMediumOrExpandedWidth) 48.dp else 28.dp

        val lyricsListContent: @Composable (Modifier) -> Unit = { listMod ->
            if (lyrics.isEmpty()) {
                Box(
                    modifier = listMod.padding(horizontal = horizontalPad),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = if (playback.isLoadingLyrics) "Syncing lyrics…" else "No synced lyrics found",
                            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                            color = Color.White
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "Add a .lrc file next to this song or embed lyrics tags.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = Color.White.copy(alpha = 0.65f)
                        )
                    }
                }
            } else {
                LazyColumn(
                    state = listState,
                    contentPadding = PaddingValues(
                        start = horizontalPad,
                        end = horizontalPad,
                        top = if (adaptive.isLandscape) 96.dp else 200.dp,
                        bottom = if (adaptive.isLandscape) 120.dp else 260.dp
                    ),
                    verticalArrangement = Arrangement.spacedBy(24.dp),
                    modifier = listMod
                ) {
                    itemsIndexed(
                        items = lyrics,
                        key = { idx, line -> "${line.timeMs}_$idx" },
                        contentType = { _, _ -> "fs_lyric_line" }
                    ) { idx, line ->
                        val isActive = if (isSynced) idx == activeIdx else false
                        val isPast = if (isSynced) idx < activeIdx else false
                        val dist = if (isSynced && activeIdx >= 0) abs(idx - activeIdx) else 1
                        val nextTime = lyrics.getOrNull(idx + 1)?.timeMs ?: (line.timeMs + 4200L)
                        val span = (nextTime - line.timeMs).coerceAtLeast(800L)
                        val progress = if (isActive) {
                            ((adjustedPosMs - line.timeMs).toFloat() / span.toFloat()).coerceIn(0f, 1f)
                        } else if (isPast) 1f else 0f

                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = null
                                ) {
                                    if (tapToSeek && isSynced && line.timeMs >= 0L) {
                                        onSeek((line.timeMs - skin.lyricsOffsetMs).coerceAtLeast(0L))
                                    } else {
                                        controlsVisible = !controlsVisible
                                    }
                                    interactionTick++
                                },
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            if (showTimestamps && isSynced && line.timeMs >= 0L) {
                                Text(
                                    text = com.example.ui.util.formatDuration(line.timeMs),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = AccentCyan.copy(alpha = if (isActive) 0.95f else 0.45f)
                                )
                            }
                            KineticLyricLine(
                                text = line.text,
                                translation = if (studio.dualLanguageLyricsEnabled) line.translation else "",
                                isActive = isActive || !isSynced,
                                isPast = isPast,
                                distanceFromActive = dist,
                                lineProgress = progress,
                                preset = studio.fullScreenLyricsPreset,
                                fontWeightOption = studio.fullScreenLyricsWeight,
                                fontSizeSp = effectiveSizeSp,
                                alignment = studio.fullScreenLyricsAlignment,
                                accentColor = AccentCyan,
                                allowBlur = allowBlur
                            )
                        }
                    }
                }
            }
        }

        if (adaptive.isLandscape) {
            val primaryAccent = MaterialTheme.colorScheme.primary
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 24.dp, vertical = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(20.dp)
            ) {
                Column(
                    modifier = Modifier
                        .weight(studio.landscapeLyricsSplitRatio.artWeight)
                        .clip(RoundedCornerShape(prefs.skin.cornerRadiusDp.coerceIn(16f, 28f).dp))
                        .background(MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.72f))
                        .padding(18.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    AlbumArtImage(
                        artUri = track?.albumArtUri,
                        contentDescription = track?.album ?: "Cover art",
                        cornerRadius = (prefs.skin.cornerRadiusDp * 0.9f).coerceIn(12f, 24f).dp,
                        targetSizePx = 420,
                        preferRgb565 = false,
                        modifier = Modifier.size(if (adaptive.isExpandedWidth) 200.dp else 148.dp)
                    )
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = track?.title ?: "Lyrics",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = track?.artist ?: "",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White.copy(alpha = 0.72f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    HudWaveformVisualizer(
                        levels = visualizerLevels,
                        isPlaying = playback.isPlaying,
                        barCount = 24,
                        accentColor = primaryAccent,
                        modifier = Modifier.fillMaxWidth().height(40.dp)
                    )
                }

                lyricsListContent(Modifier.weight(studio.landscapeLyricsSplitRatio.controlsWeight).fillMaxSize())
            }
        } else {
            lyricsListContent(Modifier.fillMaxSize())
        }

        // Top auto-hiding minimal bar
        AnimatedVisibility(
            visible = controlsVisible,
            enter = fadeIn(tween(220)) + slideInVertically { -it / 2 },
            exit = fadeOut(tween(280)) + slideOutVertically { -it / 2 },
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.verticalGradient(
                            listOf(AmoledBackground.copy(alpha = 0.92f), Color.Transparent)
                        )
                    )
                    .statusBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = track?.title ?: "Lyrics",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${track?.artist ?: ""} • ${studio.fullScreenLyricsPreset.label}",
                            style = MaterialTheme.typography.bodySmall,
                            color = AccentCyan.copy(alpha = 0.9f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    IconButton(
                        onClick = {
                            showCustomizer = !showCustomizer
                            interactionTick++
                        },
                        modifier = Modifier.testTag("fs_lyrics_customize_btn")
                    ) {
                        Icon(
                            Icons.Rounded.Tune,
                            contentDescription = "Customize lyrics style",
                            tint = if (showCustomizer) AccentCyan else Color.White
                        )
                    }
                    IconButton(
                        onClick = onClose,
                        modifier = Modifier.testTag("fs_lyrics_close_btn")
                    ) {
                        Icon(
                            Icons.Rounded.Close,
                            contentDescription = "Exit full-screen lyrics",
                            tint = Color.White
                        )
                    }
                }
            }
        }

        // Bottom auto-hiding playback pill & live style customizer
        AnimatedVisibility(
            visible = controlsVisible,
            enter = fadeIn(tween(220)) + slideInVertically { it / 2 },
            exit = fadeOut(tween(280)) + slideOutVertically { it / 2 },
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 16.dp, vertical = 16.dp)
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                AnimatedVisibility(visible = showCustomizer) {
                    Surface(
                        shape = RoundedCornerShape(24.dp),
                        color = AmoledSurface.copy(alpha = 0.96f),
                        tonalElevation = 4.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 560.dp)
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null
                            ) { interactionTick++ }
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = "Animation Preset",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = AccentCyan
                            )
                            Row(
                                modifier = Modifier.horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                LyricAnimationPreset.entries.forEach { preset ->
                                    val selected = studio.fullScreenLyricsPreset == preset
                                    FilterChip(
                                        selected = selected,
                                        onClick = {
                                            onUpdateStudio { it.copy(fullScreenLyricsPreset = preset) }
                                            interactionTick++
                                        },
                                        label = { Text(preset.label, maxLines = 1) },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = AccentCyan.copy(alpha = 0.22f),
                                            selectedLabelColor = AccentCyan
                                        )
                                    )
                                }
                            }

                            Text(
                                text = "Font Weight",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = AccentCyan
                            )
                            Row(
                                modifier = Modifier.horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                LyricFontWeightOption.entries.forEach { weight ->
                                    val selected = studio.fullScreenLyricsWeight == weight
                                    FilterChip(
                                        selected = selected,
                                        onClick = {
                                            onUpdateStudio { it.copy(fullScreenLyricsWeight = weight) }
                                            interactionTick++
                                        },
                                        label = { Text(weight.label, maxLines = 1) },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = AccentCyan.copy(alpha = 0.22f),
                                            selectedLabelColor = AccentCyan
                                        )
                                    )
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Text Size",
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    color = AccentCyan
                                )
                                Text(
                                    text = "${studio.fullScreenLyricsSizeSp.toInt()} sp",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = Color.White
                                )
                            }
                            Slider(
                                value = studio.fullScreenLyricsSizeSp,
                                onValueChange = { v ->
                                    onUpdateStudio { it.copy(fullScreenLyricsSizeSp = v.coerceIn(18f, 44f)) }
                                    interactionTick++
                                },
                                valueRange = 18f..44f,
                                colors = SliderDefaults.colors(
                                    thumbColor = AccentCyan,
                                    activeTrackColor = AccentCyan
                                )
                            )

                            Text(
                                text = "Alignment",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = AccentCyan
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                LyricsAlignment.entries.forEach { align ->
                                    val selected = studio.fullScreenLyricsAlignment == align
                                    FilterChip(
                                        selected = selected,
                                        onClick = {
                                            onUpdateStudio { it.copy(fullScreenLyricsAlignment = align) }
                                            interactionTick++
                                        },
                                        label = { Text(align.label) },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = AccentCyan.copy(alpha = 0.22f),
                                            selectedLabelColor = AccentCyan
                                        )
                                    )
                                }
                            }
                        }
                    }
                }

                // Compact floating playback bar
                Surface(
                    shape = RoundedCornerShape(28.dp),
                    color = AmoledSurface.copy(alpha = 0.88f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 420.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        val dur = playback.durationMs.coerceAtLeast(1L)
                        LinearProgressIndicator(
                            progress = { (rawPosMs.toFloat() / dur.toFloat()).coerceIn(0f, 1f) },
                            color = AccentCyan,
                            trackColor = Color.White.copy(alpha = 0.16f),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(3.dp)
                                .clip(RoundedCornerShape(2.dp))
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(20.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            IconButton(
                                onClick = { onPrevious(); interactionTick++ },
                                modifier = Modifier.testTag("fs_lyrics_prev_btn")
                            ) {
                                Icon(Icons.Rounded.SkipPrevious, contentDescription = "Previous", tint = Color.White, modifier = Modifier.size(30.dp))
                            }
                            Surface(
                                shape = CircleShape,
                                color = AccentCyan,
                                modifier = Modifier
                                    .size(50.dp)
                                    .clip(CircleShape)
                                    .clickable { onPlayPause(); interactionTick++ }
                                    .testTag("fs_lyrics_play_pause_btn")
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        if (playback.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                        contentDescription = if (playback.isPlaying) "Pause" else "Play",
                                        tint = AmoledBackground,
                                        modifier = Modifier.size(30.dp)
                                    )
                                }
                            }
                            IconButton(
                                onClick = { onNext(); interactionTick++ },
                                modifier = Modifier.testTag("fs_lyrics_next_btn")
                            ) {
                                Icon(Icons.Rounded.SkipNext, contentDescription = "Next", tint = Color.White, modifier = Modifier.size(30.dp))
                            }
                        }
                    }
                }
            }
        }
    }
}
