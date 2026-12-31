package com.example.ui.components

import android.content.Context
import android.media.AudioManager
import androidx.activity.compose.PredictiveBackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.PlaylistAdd
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Lyrics
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.Equalizer
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Lyrics
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.RepeatOne
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.Style
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.flow.StateFlow
import com.example.R
import com.example.domain.model.AlbumArtStyle
import com.example.domain.model.AppPreferences
import com.example.domain.model.ArtTransitionStyle
import com.example.domain.model.BgImageScope
import com.example.domain.model.CoverDoubleTapAction
import com.example.domain.model.GestureAction
import com.example.domain.model.IconStyleOption
import com.example.domain.model.LyricLine
import com.example.domain.model.LyricsAlignment
import com.example.domain.model.NowPlayingActionButton
import com.example.domain.model.NowPlayingBgStyle
import com.example.domain.model.RepeatModeOption
import com.example.domain.model.RotationTransitionStyle
import com.example.domain.model.SeekbarStyle
import com.example.domain.model.TextColorMode
import com.example.domain.model.VisualizerMode
import androidx.compose.material.icons.rounded.Forward10
import androidx.compose.material.icons.rounded.Replay10
import com.example.ui.theme.AdaptiveDarkScrim
import com.example.ui.theme.AdaptiveLightScrim
import com.example.ui.theme.HeartRed
import com.example.ui.theme.LightReadableInk
import com.example.ui.theme.LocalReadableAccent
import com.example.ui.theme.LocalReportSystemBarLight
import com.example.ui.theme.ensureAccentReadable
import com.example.ui.theme.ensureReadableOn
import com.example.ui.theme.isColorLight
import com.example.ui.theme.relativeLuminance
import com.example.ui.theme.resolveExplicitTextColor
import com.example.ui.theme.resolveSecondaryVariant
import com.example.data.media.DemoMusicCatalog
import com.example.domain.model.PhysicalDeckSkin
import com.example.ui.util.LyricQuoteExporter
import com.example.ui.util.formatDuration
import com.example.ui.util.shareAudioTrack
import com.example.ui.viewmodel.PlaybackUiState
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.graphics.toArgb
import com.example.ui.components.oneUiPredictiveBack
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

@Composable
fun NowPlayingScreen(
    playback: PlaybackUiState,
    positionMsFlow: StateFlow<Long>,
    prefs: AppPreferences,
    visualizerLevels: FloatArray,
    onBack: () -> Unit,
    onPlayPause: () -> Unit,
    onNext: () -> Unit,
    onPrevious: () -> Unit,
    onSeek: (Long) -> Unit,
    onToggleShuffle: () -> Unit,
    onCycleRepeat: () -> Unit,
    onToggleFavorite: () -> Unit,
    onAddToPlaylist: () -> Unit,
    onOpenQueue: () -> Unit,
    onOpenEqualizer: () -> Unit,
    onOpenDetails: () -> Unit,
    onOpenDrivingMode: () -> Unit,
    onChangeArtStyle: (AlbumArtStyle) -> Unit,
    onChangeLyricsOffset: (Int) -> Unit,
    onExecuteGesture: (GestureAction) -> Unit,
    beatPulseSeq: StateFlow<Long>? = null,
    onOpenVolumeBooster: () -> Unit = {},
    onSelectQueueIndex: (Int) -> Unit = {},
    onOpenFullScreenLyrics: () -> Unit = {}
) {
    var npBackProgress by remember { mutableFloatStateOf(0f) }
    var npBackEdge by remember { mutableStateOf(0) }
    PredictiveBackHandler { progress ->
        try {
            progress.collect { event ->
                npBackProgress = event.progress
                npBackEdge = event.swipeEdge
            }
            npBackProgress = 0f
            onBack()
        } catch (_: CancellationException) {
            npBackProgress = 0f
        }
    }
    val track = playback.currentTrack ?: return
    val skin = prefs.skin
    val studio = prefs.studio
    val context = LocalContext.current
    val uiScope = rememberCoroutineScope()
    val audioManager = remember { context.getSystemService(Context.AUDIO_SERVICE) as AudioManager }
    var showLyrics by remember { mutableStateOf(false) }
    var sleeveFlipped by remember { mutableStateOf(false) }
    var showVolumeSlider by remember { mutableStateOf(false) }
    var styleMenuExpanded by remember { mutableStateOf(false) }
    var hDragAccum by remember { mutableFloatStateOf(0f) }
    var vDragAccum by remember { mutableFloatStateOf(0f) }

    val gyroTilt by rememberGyroParallaxTilt(enabled = studio.parallaxTiltEnabled)
    val pocketBlocked by rememberPocketGuardBlocked(enabled = studio.pocketGuardShieldEnabled)
    if (beatPulseSeq != null) {
        BeatPulseHapticEffect(beatPulseSeq = beatPulseSeq, enabled = studio.beatPulseHapticsEnabled && playback.isPlaying)
    }
    var volumeLevel by remember {
        mutableFloatStateOf(
            audioManager.getStreamVolume(AudioManager.STREAM_MUSIC).toFloat() /
                audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
        )
    }

    val allowRealTimeBlur = !prefs.lightweightMode && prefs.ramTier.allowRealTimeBlur
    val allowAmbient = !prefs.lightweightMode && prefs.ramTier.allowAmbientAnimations
    val largeArtRgb565 = prefs.lightweightMode || prefs.ramTier.largeArtRgb565

    val dominantTarget = playback.paletteColors?.dominant ?: MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)
    val vibrantTarget = playback.paletteColors?.vibrant ?: MaterialTheme.colorScheme.primary
    val animatedDominant by animateColorAsState(dominantTarget, tween(250, easing = FastOutSlowInEasing), label = "npDom")
    val animatedVibrant by animateColorAsState(vibrantTarget, tween(250, easing = FastOutSlowInEasing), label = "npVib")

    val shouldAnimateBg = prefs.nowPlayingBgStyle == NowPlayingBgStyle.ANIMATED_GRADIENT && playback.isPlaying && allowAmbient
    val shouldSpinVinyl = skin.albumArtStyle == AlbumArtStyle.CIRCULAR_VINYL && playback.isPlaying

    val bgShift = if (shouldAnimateBg) {
        val bgTransition = rememberInfiniteTransition(label = "npBgAnim")
        bgTransition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(tween(5200, easing = LinearEasing), RepeatMode.Reverse),
            label = "bgShift"
        ).value
    } else 0.45f

    val vinylAngle = if (shouldSpinVinyl) {
        val vinylTransition = rememberInfiniteTransition(label = "npVinylAnim")
        vinylTransition.animateFloat(
            initialValue = 0f,
            targetValue = 360f,
            animationSpec = infiniteRepeatable(tween(18_000, easing = LinearEasing), RepeatMode.Restart),
            label = "vinylSpin"
        ).value
    } else 0f

    val liveEnergy = remember(visualizerLevels) { visualizerLevels.average().toFloat().coerceIn(0f, 1f) }
    val showEdgeGlow = !prefs.lightweightMode &&
        (skin.visualizerMode == VisualizerMode.EDGE_GLOW || skin.visualizerMode == VisualizerMode.BOTH)
    val showBars = !prefs.lightweightMode &&
        (skin.visualizerMode == VisualizerMode.SPECTRUM_BARS || skin.visualizerMode == VisualizerMode.BOTH)
    val showMilkdrop = !prefs.lightweightMode && skin.visualizerMode == VisualizerMode.MILKDROP_WAVE

    val edgeBorderModifier = if (showEdgeGlow && playback.isPlaying) {
        val alpha = (0.28f + liveEnergy * 0.72f).coerceIn(0.25f, 1f)
        Modifier.border(
            width = (2f + liveEnergy * 3f).dp,
            brush = Brush.sweepGradient(
                listOf(
                    animatedVibrant.copy(alpha = alpha),
                    MaterialTheme.colorScheme.primary.copy(alpha = alpha * 0.55f),
                    animatedDominant.copy(alpha = alpha),
                    animatedVibrant.copy(alpha = alpha)
                )
            ),
            shape = RoundedCornerShape(0.dp)
        )
    } else Modifier

    val handleGesture: (GestureAction) -> Unit = { action ->
        if (!pocketBlocked || action == GestureAction.COLLAPSE_PLAYER) {
            when (action) {
                GestureAction.TOGGLE_LYRICS -> showLyrics = !showLyrics
                GestureAction.COLLAPSE_PLAYER -> onBack()
                else -> onExecuteGesture(action)
            }
        }
    }

    val handleCoverDoubleTap: (CoverDoubleTapAction) -> Unit = { action ->
        if (!pocketBlocked) {
            val stepMs = studio.doubleTapSeekSeconds.coerceIn(5, 30) * 1000L
            when (action) {
                CoverDoubleTapAction.SEEK_BACKWARD -> onSeek((positionMsFlow.value - stepMs).coerceAtLeast(0L))
                CoverDoubleTapAction.SEEK_FORWARD -> onSeek((positionMsFlow.value + stepMs).coerceAtMost(playback.durationMs.coerceAtLeast(0L)))
                CoverDoubleTapAction.PLAY_PAUSE -> onPlayPause()
                CoverDoubleTapAction.PREV_TRACK -> onPrevious()
                CoverDoubleTapAction.NEXT_TRACK -> onNext()
                CoverDoubleTapAction.TOGGLE_FAVORITE -> onToggleFavorite()
                CoverDoubleTapAction.TOGGLE_LYRICS -> showLyrics = !showLyrics
                CoverDoubleTapAction.NONE -> Unit
            }
        }
    }

    val hasNpCustomBg = skin.customBgUri.isNotBlank() && skin.customBgScope == BgImageScope.NOW_PLAYING_ONLY
    val hasAnyCustomBg = skin.customBgUri.isNotBlank()
    val sampleBgUri: String? = when {
        hasAnyCustomBg -> skin.customBgUri
        prefs.nowPlayingBgStyle == NowPlayingBgStyle.BLURRED_ART -> track.albumArtUri?.toString()
        else -> null
    }
    val sampledLuminance = rememberImageLuminance(sampleBgUri)
    val themeBg = MaterialTheme.colorScheme.background
    val baseThemeBgIsLight = themeBg.alpha > 0.5f && isColorLight(themeBg)
    val effectiveBackdropLum = when {
        hasAnyCustomBg && sampledLuminance != null -> sampledLuminance.toDouble()
        prefs.nowPlayingBgStyle == NowPlayingBgStyle.BLURRED_ART && sampledLuminance != null -> sampledLuminance.toDouble()
        prefs.nowPlayingBgStyle == NowPlayingBgStyle.ANIMATED_GRADIENT -> animatedDominant.relativeLuminance()
        else -> themeBg.relativeLuminance()
    }
    val explicitPrimary = resolveExplicitTextColor(skin.textColorMode, skin.customPrimaryTextHex)
    val explicitSecondary = if (skin.textColorMode == TextColorMode.CUSTOM_HEX) {
        com.example.ui.theme.parseHexColorOrNull(skin.customSecondaryTextHex)
    } else null
    val hasRichBackdrop = hasAnyCustomBg || prefs.nowPlayingBgStyle != NowPlayingBgStyle.SOLID_DARK
    val scrimStrength = skin.npScrimOpacity.coerceIn(0f, 0.85f)
    // Decide whether dark or light text belongs on top of the active backdrop
    val useDarkTextOnNp = when {
        explicitPrimary != null -> !isColorLight(explicitPrimary)
        hasAnyCustomBg -> effectiveBackdropLum > 0.58 && scrimStrength < 0.55f
        baseThemeBgIsLight && effectiveBackdropLum > 0.48 -> true
        else -> false
    }
    val scrimColor = if (useDarkTextOnNp) AdaptiveLightScrim else AdaptiveDarkScrim
    val scrimBaseColor = if (useDarkTextOnNp) Color(0xFFF5F6FA) else Color(0xFF0A0A0D)
    val effectiveRefBg = if (hasRichBackdrop) scrimBaseColor else MaterialTheme.colorScheme.background
    val npPrimaryText = explicitPrimary ?: if (hasRichBackdrop) {
        if (useDarkTextOnNp) Color(0xFF121318) else LightReadableInk
    } else MaterialTheme.colorScheme.onBackground
    val npSecondaryText = explicitSecondary ?: if (hasRichBackdrop) {
        resolveSecondaryVariant(npPrimaryText, effectiveRefBg, skin.highContrastTextBoost)
    } else MaterialTheme.colorScheme.onSurfaceVariant
    val npReadableAccent = ensureAccentReadable(MaterialTheme.colorScheme.primary, effectiveRefBg, minRatio = 4.5)
    val boostPillColor = if (useDarkTextOnNp) {
        AdaptiveLightScrim.copy(alpha = 0.78f)
    } else {
        AdaptiveDarkScrim.copy(alpha = 0.70f)
    }
    val showTextPill = skin.highContrastTextBoost && hasRichBackdrop
    val textShadow = if (hasRichBackdrop && !useDarkTextOnNp) {
        Shadow(color = Color(0x99000000), offset = Offset(0f, 1.5f), blurRadius = 6f)
    } else if (hasRichBackdrop) {
        Shadow(color = Color(0x88FFFFFF), offset = Offset(0f, 1f), blurRadius = 4f)
    } else null

    val reportSystemBarLight = LocalReportSystemBarLight.current
    val effectiveStatusBarLight = if (hasRichBackdrop) useDarkTextOnNp else baseThemeBgIsLight
    DisposableEffect(effectiveStatusBarLight) {
        reportSystemBarLight(effectiveStatusBarLight)
        onDispose { reportSystemBarLight(null) }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .oneUiPredictiveBack(npBackProgress, npBackEdge)
            .background(if (hasAnyCustomBg) Color.Transparent else MaterialTheme.colorScheme.background)
            .then(edgeBorderModifier)
    ) {
        // Background Layer (custom gallery image overrides when scoped to Now Playing Only)
        if (hasNpCustomBg) {
            CustomGalleryBackdropLayer(
                skin = skin,
                allowRealTimeBlur = allowRealTimeBlur,
                dimBaseColor = scrimColor
            )
        } else when (prefs.nowPlayingBgStyle) {
            NowPlayingBgStyle.BLURRED_ART -> {
                if (allowRealTimeBlur) {
                    AlbumArtImage(
                        artUri = track.albumArtUri,
                        contentDescription = null,
                        cornerRadius = 0.dp,
                        targetSizePx = 180,
                        preferRgb565 = true,
                        modifier = Modifier.fillMaxSize().blur(64.dp).alpha(0.46f)
                    )
                }
                Box(
                    modifier = Modifier.fillMaxSize().background(
                        Brush.verticalGradient(
                            listOf(
                                animatedDominant.copy(alpha = if (allowRealTimeBlur) 0.42f else 0.56f),
                                MaterialTheme.colorScheme.background.copy(alpha = 0.78f),
                                MaterialTheme.colorScheme.background
                            )
                        )
                    )
                )
            }
            NowPlayingBgStyle.ANIMATED_GRADIENT -> {
                Box(
                    modifier = Modifier.fillMaxSize().background(
                        Brush.verticalGradient(
                            listOf(
                                animatedVibrant.copy(alpha = 0.25f + bgShift * 0.25f),
                                animatedDominant.copy(alpha = 0.36f),
                                MaterialTheme.colorScheme.background
                            )
                        )
                    )
                )
            }
            NowPlayingBgStyle.SOLID_DARK -> Unit
        }

        // Adaptive readability scrim behind top bar, title, artist, lyrics & controls
        if (hasRichBackdrop && scrimStrength > 0.01f) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            0f to scrimColor.copy(alpha = (scrimStrength * 1.12f).coerceAtMost(0.92f)),
                            0.24f to scrimColor.copy(alpha = (scrimStrength * 0.55f).coerceAtMost(0.80f)),
                            0.56f to scrimColor.copy(alpha = (scrimStrength * 0.65f).coerceAtMost(0.84f)),
                            1f to scrimColor.copy(alpha = (scrimStrength * 1.18f).coerceAtMost(0.95f))
                        )
                    )
            )
        }

        // Optional Milkdrop-style ambient audio-reactive wave canvas
        if (showMilkdrop && playback.isPlaying) {
            val phaseTransition = rememberInfiniteTransition(label = "milkdropPhase")
            val phase by phaseTransition.animateFloat(
                initialValue = 0f,
                targetValue = (Math.PI * 2).toFloat(),
                animationSpec = infiniteRepeatable(tween(4200, easing = LinearEasing), RepeatMode.Restart),
                label = "milkdropAngle"
            )
            Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .alpha((skin.visualizerOpacity * skin.visualizerFade).coerceIn(0.1f, 0.9f))
            ) {
                val cx = size.width / 2f
                val cy = size.height * 0.44f
                val maxR = minOf(size.width, size.height) * 0.52f
                val bass = visualizerLevels.take(5).average().toFloat().coerceIn(0f, 1f)
                val mid = visualizerLevels.drop(5).take(8).average().toFloat().coerceIn(0f, 1f)
                val high = visualizerLevels.drop(13).average().toFloat().coerceIn(0f, 1f)
                drawCircle(
                    brush = Brush.radialGradient(
                        listOf(
                            animatedVibrant.copy(alpha = 0.42f + bass * 0.45f),
                            Color.Transparent
                        ),
                        center = Offset(cx + kotlin.math.cos(phase) * 42f, cy + kotlin.math.sin(phase) * 32f),
                        radius = maxR * (0.58f + bass * 0.35f)
                    ),
                    center = Offset(cx + kotlin.math.cos(phase) * 42f, cy + kotlin.math.sin(phase) * 32f),
                    radius = maxR * (0.58f + bass * 0.35f)
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        listOf(
                            animatedDominant.copy(alpha = 0.36f + mid * 0.40f),
                            Color.Transparent
                        ),
                        center = Offset(cx - kotlin.math.sin(phase * 0.8f) * 58f, cy + kotlin.math.cos(phase * 0.8f) * 48f),
                        radius = maxR * (0.48f + mid * 0.32f + high * 0.14f)
                    ),
                    center = Offset(cx - kotlin.math.sin(phase * 0.8f) * 58f, cy + kotlin.math.cos(phase * 0.8f) * 48f),
                    radius = maxR * (0.48f + mid * 0.32f + high * 0.14f)
                )
            }
        }

        // Optional Live Bottom Frequency Spectrum Bars (driven by real PCM DSP stream!)
        if (showBars) {
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(110.dp)
                    .align(Alignment.BottomCenter)
                    .padding(horizontal = 16.dp)
                    .alpha((skin.visualizerOpacity * skin.visualizerFade).coerceIn(0.1f, 0.95f))
            ) {
                val count = visualizerLevels.size.coerceAtLeast(1)
                val gap = 4.dp.toPx()
                val barW = ((size.width - gap * (count - 1)) / count).coerceAtLeast(2f)
                for (i in 0 until count) {
                    val lvl = visualizerLevels[i].coerceIn(0.03f, 1f)
                    val h = size.height * lvl
                    drawRoundRect(
                        color = animatedVibrant,
                        topLeft = Offset(i * (barW + gap), size.height - h),
                        size = Size(barW, h),
                        cornerRadius = CornerRadius(barW / 2f, barW / 2f)
                    )
                }
            }
        }

        val isLandscape = LocalAdaptiveLayoutInfo.current.isLandscape
        AnimatedContent(
            targetState = isLandscape,
            transitionSpec = {
                when (studio.rotationTransitionStyle) {
                    RotationTransitionStyle.MORPH_SLIDE ->
                        (fadeIn(tween(300)) + slideInHorizontally(tween(320)) { if (targetState) it / 8 else -it / 8 }) togetherWith
                            (fadeOut(tween(220)) + slideOutHorizontally(tween(260)) { if (targetState) -it / 8 else it / 8 })
                    RotationTransitionStyle.CROSSFADE -> fadeIn(tween(280)) togetherWith fadeOut(tween(220))
                    RotationTransitionStyle.ELASTIC_SCALE ->
                        (fadeIn(tween(280)) + scaleIn(OneUiSprings.Sheet, initialScale = 0.90f)) togetherWith
                            (fadeOut(tween(200)) + scaleOut(tween(200), targetScale = 1.06f))
                    RotationTransitionStyle.INSTANT -> fadeIn(tween(1)) togetherWith fadeOut(tween(1))
                }
            },
            modifier = Modifier.fillMaxSize(),
            label = "npOrientationTransition"
        ) { landscape ->
            if (landscape) {
                NowPlayingLandscapePane(
                    track = track,
                    playback = playback,
                    positionMsFlow = positionMsFlow,
                    prefs = prefs,
                    animatedVibrant = animatedVibrant,
                    npPrimaryText = npPrimaryText,
                    npSecondaryText = npSecondaryText,
                    npReadableAccent = npReadableAccent,
                    boostPillColor = boostPillColor,
                    hasRichBackdrop = hasRichBackdrop,
                    textShadow = textShadow,
                    artworkContent = { mod ->
                        val coverFadeMs = if (allowAmbient) 250 else 0
                        if (studio.physicalDeckSkin != PhysicalDeckSkin.NONE) {
                            PhysicalDeckArtworkLive(
                                positionMsFlow = positionMsFlow,
                                durationMs = playback.durationMs,
                                skin = studio.physicalDeckSkin,
                                artUri = track.albumArtUri,
                                title = track.title,
                                artist = track.artist,
                                modifier = mod
                            )
                        } else if (skin.albumArtStyle == AlbumArtStyle.CIRCULAR_VINYL) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = mod
                                    .graphicsLayer { rotationZ = vinylAngle }
                                    .clip(CircleShape)
                                    .background(Color(0xFF0A0A0D))
                                    .border(8.dp, Color(0xFF1F2128), CircleShape)
                            ) {
                                AlbumArtImage(
                                    artUri = track.albumArtUri,
                                    contentDescription = track.album,
                                    cornerRadius = 180.dp,
                                    targetSizePx = 560,
                                    preferRgb565 = largeArtRgb565,
                                    modifier = Modifier.fillMaxSize(0.78f).clip(CircleShape)
                                )
                                Box(
                                    modifier = Modifier
                                        .size(28.dp)
                                        .clip(CircleShape)
                                        .background(MaterialTheme.colorScheme.background)
                                        .border(2.dp, MaterialTheme.colorScheme.outline, CircleShape)
                                )
                            }
                        } else {
                            AlbumArtImage(
                                artUri = track.albumArtUri,
                                contentDescription = track.album,
                                cornerRadius = skin.cornerRadiusDp.dp,
                                targetSizePx = 720,
                                preferRgb565 = largeArtRgb565,
                                crossfadeMs = coverFadeMs,
                                modifier = mod
                            )
                        }
                    },
                    seekbarContent = {
                        SeekbarSection(
                            positionMsFlow = positionMsFlow,
                            durationMs = playback.durationMs,
                            seekbarStyle = skin.seekbarStyle,
                            thicknessDp = skin.seekbarThicknessDp,
                            cornerRadiusDp = skin.seekbarCornerRadiusDp,
                            waveformPeaks = playback.waveformPeaks,
                            timeColor = npSecondaryText,
                            showBadgePill = showTextPill || hasAnyCustomBg,
                            pillColor = boostPillColor,
                            onSeek = onSeek
                        )
                    },
                    lyricsContent = { onDismiss ->
                        if (playback.lyrics.isNotEmpty() && (studio.enhancedKaraokeLrcEnabled || studio.dualLanguageLyricsEnabled || studio.kineticTypographyMode)) {
                            ExpressiveLyricsListLive(
                                positionMsFlow = positionMsFlow,
                                lyrics = playback.lyrics,
                                skin = skin,
                                studio = studio,
                                primaryText = npPrimaryText,
                                secondaryText = npSecondaryText,
                                accentColor = npReadableAccent,
                                onSeek = { rawTime -> onSeek((rawTime - skin.lyricsOffsetMs).coerceAtLeast(0L)) },
                                onShareQuote = { line ->
                                    val quoteAccentArgb = npReadableAccent.toArgb()
                                    uiScope.launch {
                                        LyricQuoteExporter.shareQuoteCard(
                                            context = context,
                                            quote = line.text,
                                            trackTitle = track.title,
                                            artist = track.artist,
                                            accentHex = quoteAccentArgb
                                        )
                                    }
                                },
                                modifier = Modifier.fillMaxSize()
                            )
                        } else {
                            SyncedLyricsPanel(
                                lyrics = playback.lyrics,
                                isLoading = playback.isLoadingLyrics,
                                positionMsFlow = positionMsFlow,
                                fontSizeSp = skin.lyricsFontSizeSp,
                                alignment = skin.lyricsAlignment,
                                offsetMs = skin.lyricsOffsetMs,
                                onAdjustOffset = { delta -> onChangeLyricsOffset(skin.lyricsOffsetMs + delta) },
                                onSeekToLine = { rawTime -> onSeek((rawTime - skin.lyricsOffsetMs).coerceAtLeast(0L)) },
                                onDismiss = onDismiss
                            )
                        }
                    },
                    onBack = onBack,
                    onPlayPause = onPlayPause,
                    onNext = onNext,
                    onPrevious = onPrevious,
                    onToggleShuffle = onToggleShuffle,
                    onCycleRepeat = onCycleRepeat,
                    onToggleFavorite = onToggleFavorite,
                    onOpenEqualizer = onOpenEqualizer,
                    onOpenVolumeBooster = onOpenVolumeBooster,
                    onSelectQueueIndex = onSelectQueueIndex,
                    onCoverDoubleTapAction = handleCoverDoubleTap,
                    onOpenFullScreenLyrics = onOpenFullScreenLyrics
                )
            } else {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .widthIn(max = 600.dp)
                .padding(horizontal = if (skin.albumArtStyle == AlbumArtStyle.EDGE_TO_EDGE) 12.dp else 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Top Bar with Quick Album Art Style Switcher
            Row(
                modifier = Modifier.fillMaxWidth().padding(top = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                IconButton(onClick = onBack, modifier = Modifier.testTag("np_collapse_button")) {
                    Icon(
                        Icons.Rounded.KeyboardArrowDown,
                        contentDescription = stringResource(R.string.action_back),
                        tint = npPrimaryText,
                        modifier = Modifier.size(30.dp)
                    )
                }
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = if (showTextPill) boostPillColor else Color.Transparent,
                    modifier = Modifier.weight(1f).padding(horizontal = 4.dp)
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.padding(horizontal = if (showTextPill) 10.dp else 0.dp, vertical = if (showTextPill) 4.dp else 0.dp)
                    ) {
                        Text(
                            text = if (playback.sleepTimerActive && playback.sleepTimerLabel != null)
                                "SLEEP · ${playback.sleepTimerLabel}" else "NOW PLAYING",
                            style = MaterialTheme.typography.labelSmall.copy(shadow = textShadow),
                            color = if (playback.sleepTimerActive) npReadableAccent else npSecondaryText,
                            letterSpacing = 1.2.sp
                        )
                        Text(
                            track.album,
                            style = MaterialTheme.typography.bodySmall.copy(shadow = textShadow),
                            color = npPrimaryText,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box {
                        IconButton(onClick = { styleMenuExpanded = true }, modifier = Modifier.testTag("np_style_button")) {
                            Icon(Icons.Rounded.Style, contentDescription = "Switch album art style", tint = npPrimaryText)
                        }
                        DropdownMenu(
                            expanded = styleMenuExpanded,
                            onDismissRequest = { styleMenuExpanded = false },
                            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
                        ) {
                            AlbumArtStyle.entries.forEach { st ->
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            st.label,
                                            color = if (skin.albumArtStyle == st) LocalReadableAccent.current
                                            else MaterialTheme.colorScheme.onSurface
                                        )
                                    },
                                    onClick = { onChangeArtStyle(st); styleMenuExpanded = false }
                                )
                            }
                        }
                    }
                    if (prefs.drivingModeEnabled) {
                        IconButton(onClick = onOpenDrivingMode) {
                            Icon(Icons.Rounded.DirectionsCar, contentDescription = "Driving mode", tint = npReadableAccent)
                        }
                    }
                    IconButton(onClick = onOpenEqualizer, modifier = Modifier.testTag("np_equalizer_button")) {
                        Icon(
                            if (playback.sleepTimerActive) Icons.Rounded.Timer else Icons.Rounded.Equalizer,
                            contentDescription = "Audio DSP & Equalizer",
                            tint = if (prefs.dsp.enabled || playback.sleepTimerActive) npReadableAccent else npPrimaryText
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Album Art / Synced Lyrics Area
            AnimatedContent(
                targetState = showLyrics,
                transitionSpec = { fadeIn(tween(240)) togetherWith fadeOut(tween(240)) },
                modifier = Modifier.weight(1f).fillMaxWidth(),
                label = "artLyricsCrossfade"
            ) { lyricsVisible ->
                if (!lyricsVisible) {
                    val artSwipeModifier = Modifier
                        .pointerInput(track.id, prefs.gestures) {
                            detectHorizontalDragGestures(
                                onDragStart = { hDragAccum = 0f },
                                onHorizontalDrag = { _, d -> hDragAccum += d },
                                onDragEnd = {
                                    if (hDragAccum < -95f) handleGesture(prefs.gestures.artSwipeLeft)
                                    else if (hDragAccum > 95f) handleGesture(prefs.gestures.artSwipeRight)
                                    hDragAccum = 0f
                                }
                            )
                        }
                        .pointerInput(track.id, prefs.gestures) {
                            detectVerticalDragGestures(
                                onDragStart = { vDragAccum = 0f },
                                onVerticalDrag = { _, d -> vDragAccum += d },
                                onDragEnd = {
                                    if (vDragAccum < -95f) handleGesture(prefs.gestures.artSwipeUp)
                                    else if (vDragAccum > 95f) handleGesture(prefs.gestures.artSwipeDown)
                                    vDragAccum = 0f
                                }
                            )
                        }

                    val artGestureModifier = artSwipeModifier

                    CoverArtGestureOverlay(
                        enabled = studio.doubleTapSeekEnabled,
                        seekSeconds = studio.doubleTapSeekSeconds,
                        leftAction = studio.doubleTapLeftAction,
                        rightAction = studio.doubleTapRightAction,
                        onActionTriggered = handleCoverDoubleTap,
                        onSingleTap = { showLyrics = true },
                        onLongPress = { handleGesture(prefs.gestures.artLongPress) },
                        modifier = Modifier
                            .fillMaxSize()
                            .graphicsLayer {
                                if (studio.parallaxTiltEnabled) {
                                    rotationX = gyroTilt.pitchDeg
                                    rotationY = gyroTilt.rollDeg
                                    cameraDistance = 12f * density
                                }
                            }
                    ) {
                        if (studio.lyricCardFlipEnabled && sleeveFlipped) {
                            LinerNotesSleeveCard(
                                title = track.title,
                                artist = track.artist,
                                album = track.album,
                                notes = if (track.isDemo) DemoMusicCatalog.demoLinerNotesFor(track.id)
                                else "Format: ${track.formatBadge} • ${track.bitrateKbps} kbps • ${track.sampleRateHz} Hz\nFolder: ${track.folderName}",
                                lyricsPreview = playback.lyrics,
                                onFlipBack = { sleeveFlipped = false },
                                modifier = Modifier.fillMaxWidth(0.92f).aspectRatio(1f)
                            )
                        } else {
                            AnimatedContent(
                                targetState = track,
                                transitionSpec = {
                                    when (skin.artTransitionStyle) {
                                        ArtTransitionStyle.CROSSFADE -> fadeIn(tween(280)) togetherWith fadeOut(tween(220))
                                        ArtTransitionStyle.SLIDE -> (slideInHorizontally(tween(300)) { it / 3 } + fadeIn(tween(240))) togetherWith
                                            (slideOutHorizontally(tween(240)) { -it / 3 } + fadeOut(tween(200)))
                                        ArtTransitionStyle.SCALE -> (scaleIn(tween(280), initialScale = 0.88f) + fadeIn(tween(240))) togetherWith
                                            (scaleOut(tween(220), targetScale = 0.92f) + fadeOut(tween(180)))
                                        ArtTransitionStyle.CUBE_ROTATE -> (slideInHorizontally(tween(340)) { it / 2 } + scaleIn(tween(340), initialScale = 0.78f) + fadeIn(tween(220))) togetherWith
                                            (slideOutHorizontally(tween(280)) { -it / 2 } + scaleOut(tween(280), targetScale = 0.78f) + fadeOut(tween(180)))
                                        ArtTransitionStyle.NONE -> fadeIn(tween(1)) togetherWith fadeOut(tween(1))
                                    }
                                },
                                contentKey = { it.id },
                                label = "albumArtTransition"
                            ) { displayedTrack ->
                                if (studio.physicalDeckSkin != PhysicalDeckSkin.NONE) {
                                    PhysicalDeckArtworkLive(
                                        positionMsFlow = positionMsFlow,
                                        durationMs = playback.durationMs,
                                        skin = studio.physicalDeckSkin,
                                        artUri = displayedTrack.albumArtUri,
                                        title = displayedTrack.title,
                                        artist = displayedTrack.artist,
                                        modifier = Modifier
                                            .fillMaxWidth(0.92f)
                                            .then(artGestureModifier)
                                            .testTag("np_album_art")
                                    )
                                } else {
                                    val coverFadeMs = if (allowAmbient) 250 else 0
                                    when (skin.albumArtStyle) {
                                        AlbumArtStyle.ROUNDED_SQUARE -> AlbumArtImage(
                                            artUri = displayedTrack.albumArtUri,
                                            contentDescription = displayedTrack.album,
                                            cornerRadius = skin.cornerRadiusDp.dp,
                                            targetSizePx = 720,
                                            preferRgb565 = largeArtRgb565,
                                            crossfadeMs = coverFadeMs,
                                            modifier = Modifier.fillMaxWidth(0.92f).aspectRatio(1f).then(artGestureModifier).testTag("np_album_art")
                                        )
                                        AlbumArtStyle.EDGE_TO_EDGE -> AlbumArtImage(
                                            artUri = displayedTrack.albumArtUri,
                                            contentDescription = displayedTrack.album,
                                            cornerRadius = (skin.cornerRadiusDp * 0.45f).dp,
                                            targetSizePx = 720,
                                            preferRgb565 = largeArtRgb565,
                                            crossfadeMs = coverFadeMs,
                                            modifier = Modifier.fillMaxWidth().aspectRatio(1f).then(artGestureModifier).testTag("np_album_art")
                                        )
                                        AlbumArtStyle.CIRCULAR_VINYL -> Box(
                                            contentAlignment = Alignment.Center,
                                            modifier = Modifier
                                                .fillMaxWidth(0.84f)
                                                .aspectRatio(1f)
                                                .graphicsLayer { rotationZ = vinylAngle }
                                                .clip(CircleShape)
                                                .background(Color(0xFF0A0A0D))
                                                .border(8.dp, Color(0xFF1F2128), CircleShape)
                                                .then(artGestureModifier)
                                                .testTag("np_album_art")
                                        ) {
                                            AlbumArtImage(
                                                artUri = displayedTrack.albumArtUri,
                                                contentDescription = displayedTrack.album,
                                                cornerRadius = 180.dp,
                                                targetSizePx = 560,
                                                preferRgb565 = largeArtRgb565,
                                                modifier = Modifier.fillMaxSize(0.78f).clip(CircleShape)
                                            )
                                            Box(
                                                modifier = Modifier
                                                    .size(34.dp)
                                                    .clip(CircleShape)
                                                    .background(MaterialTheme.colorScheme.background)
                                                    .border(2.dp, MaterialTheme.colorScheme.outline, CircleShape)
                                            )
                                        }
                                        AlbumArtStyle.COMPACT -> AlbumArtImage(
                                            artUri = displayedTrack.albumArtUri,
                                            contentDescription = displayedTrack.album,
                                            cornerRadius = skin.cornerRadiusDp.dp,
                                            targetSizePx = 512,
                                            preferRgb565 = largeArtRgb565,
                                            modifier = Modifier.fillMaxWidth(0.62f).aspectRatio(1f).then(artGestureModifier).testTag("np_album_art")
                                        )
                                    }
                                }
                            }
                        }
                        if (studio.lyricCardFlipEnabled && !sleeveFlipped) {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = Color.Black.copy(alpha = 0.56f),
                                modifier = Modifier
                                    .align(Alignment.BottomEnd)
                                    .padding(16.dp)
                                    .clickable { sleeveFlipped = true }
                            ) {
                                Text(
                                    text = "Liner Notes",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                )
                            }
                        }
                    }
                } else if (playback.lyrics.isNotEmpty() && (studio.enhancedKaraokeLrcEnabled || studio.dualLanguageLyricsEnabled || studio.kineticTypographyMode)) {
                    Column(modifier = Modifier.fillMaxSize()) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(bottom = 6.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Synced Lyrics • Tap line to seek", style = MaterialTheme.typography.labelSmall, color = npSecondaryText)
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = npReadableAccent.copy(alpha = 0.22f),
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(10.dp))
                                        .clickable(onClick = onOpenFullScreenLyrics)
                                        .testTag("np_lyrics_header_fullscreen_btn")
                                ) {
                                    Text(
                                        text = "Full-Screen",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = npReadableAccent,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                    )
                                }
                                Text(
                                    text = "Close",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = npReadableAccent,
                                    modifier = Modifier.clickable { showLyrics = false }.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                        }
                        val quoteAccentArgb = npReadableAccent.toArgb()
                        ExpressiveLyricsListLive(
                            positionMsFlow = positionMsFlow,
                            lyrics = playback.lyrics,
                            skin = skin,
                            studio = studio,
                            primaryText = npPrimaryText,
                            secondaryText = npSecondaryText,
                            accentColor = npReadableAccent,
                            onSeek = { rawTime -> onSeek((rawTime - skin.lyricsOffsetMs).coerceAtLeast(0L)) },
                            onShareQuote = { line ->
                                uiScope.launch {
                                    LyricQuoteExporter.shareQuoteCard(
                                        context = context,
                                        quote = line.text,
                                        trackTitle = track.title,
                                        artist = track.artist,
                                        accentHex = quoteAccentArgb
                                    )
                                }
                            },
                            modifier = Modifier.weight(1f)
                        )
                    }
                } else {
                    SyncedLyricsPanel(
                        lyrics = playback.lyrics,
                        isLoading = playback.isLoadingLyrics,
                        positionMsFlow = positionMsFlow,
                        fontSizeSp = skin.lyricsFontSizeSp,
                        alignment = skin.lyricsAlignment,
                        offsetMs = skin.lyricsOffsetMs,
                        onAdjustOffset = { delta -> onChangeLyricsOffset(skin.lyricsOffsetMs + delta) },
                        onSeekToLine = { rawTime -> onSeek((rawTime - skin.lyricsOffsetMs).coerceAtLeast(0L)) },
                        onDismiss = { showLyrics = false }
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Title + Artist + Hi-Res Signal Path Badge
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = if (showTextPill) boostPillColor else Color.Transparent,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(
                        horizontal = if (showTextPill) 12.dp else 0.dp,
                        vertical = if (showTextPill) 8.dp else 0.dp
                    )
                ) {
                    Text(
                        text = track.title,
                        style = MaterialTheme.typography.headlineSmall.copy(
                            fontWeight = FontWeight.Bold,
                            shadow = textShadow
                        ),
                        color = npPrimaryText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = track.artist,
                        style = MaterialTheme.typography.bodyLarge.copy(shadow = textShadow),
                        color = npSecondaryText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            if (skin.showSignalPathBadge || playback.lyrics.isNotEmpty()) {
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (skin.showSignalPathBadge) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (hasRichBackdrop) boostPillColor else MaterialTheme.colorScheme.primaryContainer
                        ) {
                            Text(
                                text = playback.signalPath.badgeText +
                                    if (prefs.dsp.enabled) " · DSP: ${prefs.dsp.activePresetName}" else "",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (hasRichBackdrop) npReadableAccent else MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    } else {
                        Spacer(modifier = Modifier.width(1.dp))
                    }
                    if (playback.lyrics.isNotEmpty()) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = npReadableAccent.copy(alpha = 0.22f),
                            modifier = Modifier
                                .clip(RoundedCornerShape(12.dp))
                                .clickable(onClick = onOpenFullScreenLyrics)
                                .testTag("np_fullscreen_lyrics_pill")
                        ) {
                            Text(
                                text = "Full-Screen Lyrics",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = npReadableAccent,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Customizable Action Row (visibility & order controlled in Skin Settings)
            val orderedVisible = skin.npButtonOrder.filter { it in skin.npVisibleButtons }
            if (orderedVisible.isNotEmpty()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    orderedVisible.forEach { btn ->
                        val outline = skin.iconStyle == IconStyleOption.MINIMAL_OUTLINE
                        when (btn) {
                            NowPlayingActionButton.FAVORITE -> IconButton(onClick = onToggleFavorite, modifier = Modifier.testTag("np_favorite_button")) {
                                Icon(
                                    if (track.isFavorite) Icons.Rounded.Favorite else Icons.Outlined.FavoriteBorder,
                                    contentDescription = "Favorite",
                                    tint = if (track.isFavorite) HeartRed else npPrimaryText
                                )
                            }
                            NowPlayingActionButton.PLAYLIST -> IconButton(onClick = onAddToPlaylist) {
                                Icon(Icons.AutoMirrored.Rounded.PlaylistAdd, contentDescription = "Add to playlist", tint = npPrimaryText)
                            }
                            NowPlayingActionButton.VOLUME -> IconButton(onClick = { showVolumeSlider = !showVolumeSlider }) {
                                Icon(
                                    Icons.AutoMirrored.Rounded.VolumeUp, contentDescription = "Volume",
                                    tint = if (showVolumeSlider) npReadableAccent else npPrimaryText
                                )
                            }
                            NowPlayingActionButton.LYRICS -> IconButton(onClick = { showLyrics = !showLyrics }, modifier = Modifier.testTag("np_lyrics_button")) {
                                Icon(
                                    if (outline) Icons.Outlined.Lyrics else Icons.Rounded.Lyrics,
                                    contentDescription = "Lyrics",
                                    tint = if (showLyrics) npReadableAccent else npPrimaryText
                                )
                            }
                            NowPlayingActionButton.EQ -> IconButton(onClick = onOpenEqualizer) {
                                Icon(
                                    Icons.Rounded.Equalizer, contentDescription = "Equalizer",
                                    tint = if (prefs.dsp.enabled) npReadableAccent else npPrimaryText
                                )
                            }
                            NowPlayingActionButton.SLEEP -> IconButton(onClick = onOpenEqualizer) {
                                Icon(
                                    if (outline) Icons.Outlined.Timer else Icons.Rounded.Timer,
                                    contentDescription = "Sleep timer",
                                    tint = if (playback.sleepTimerActive) npReadableAccent else npPrimaryText
                                )
                            }
                            NowPlayingActionButton.SHARE -> IconButton(onClick = { shareAudioTrack(context, track) }) {
                                Icon(if (outline) Icons.Outlined.Share else Icons.Rounded.Share, contentDescription = "Share", tint = npPrimaryText)
                            }
                            NowPlayingActionButton.INFO -> IconButton(onClick = onOpenDetails) {
                                Icon(if (outline) Icons.Outlined.Info else Icons.Rounded.Info, contentDescription = "Track info", tint = npPrimaryText)
                            }
                        }
                    }
                }
            }

            if (showVolumeSlider) {
                Slider(
                    value = volumeLevel,
                    onValueChange = { v ->
                        volumeLevel = v
                        val max = audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC)
                        audioManager.setStreamVolume(AudioManager.STREAM_MUSIC, (v * max).toInt(), 0)
                    },
                    modifier = Modifier.fillMaxWidth()
                )
            }

            // Isolated Seekbar & Time Labels (progress ticks recompose ONLY this leaf)
            SeekbarSection(
                positionMsFlow = positionMsFlow,
                durationMs = playback.durationMs,
                seekbarStyle = skin.seekbarStyle,
                thicknessDp = skin.seekbarThicknessDp,
                cornerRadiusDp = skin.seekbarCornerRadiusDp,
                waveformPeaks = playback.waveformPeaks,
                timeColor = npSecondaryText,
                showBadgePill = showTextPill || hasAnyCustomBg,
                pillColor = boostPillColor,
                onSeek = onSeek
            )

            Spacer(modifier = Modifier.height(8.dp))

            // Core Transport Controls (optionally with Pro Buttons compact ±10s layout)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onToggleShuffle, modifier = Modifier.testTag("np_shuffle_button")) {
                    Icon(
                        OneUiIcons.shuffle(skin.iconStyle), contentDescription = "Shuffle",
                        tint = if (playback.shuffleEnabled) npReadableAccent else npSecondaryText
                    )
                }
                IconButton(onClick = onPrevious, modifier = Modifier.testTag("np_prev_button")) {
                    Icon(OneUiIcons.skipPrev(skin.iconStyle), contentDescription = "Previous", tint = npPrimaryText, modifier = Modifier.size(if (skin.proButtonsLayout) 30.dp else 36.dp))
                }
                if (skin.proButtonsLayout) {
                    IconButton(onClick = { onExecuteGesture(GestureAction.SEEK_BACK_10) }) {
                        Icon(Icons.Rounded.Replay10, contentDescription = "Back 10 seconds", tint = npPrimaryText, modifier = Modifier.size(26.dp))
                    }
                }
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primary,
                    shadowElevation = 8.dp,
                    modifier = Modifier
                        .size(if (skin.proButtonsLayout) 64.dp else 72.dp)
                        .clip(CircleShape)
                        .clickable(onClick = onPlayPause)
                        .testTag("np_play_pause_button")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            if (playback.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                            contentDescription = if (playback.isPlaying) "Pause" else "Play",
                            tint = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.size(if (skin.proButtonsLayout) 34.dp else 38.dp)
                        )
                    }
                }
                if (skin.proButtonsLayout) {
                    IconButton(onClick = { onExecuteGesture(GestureAction.SEEK_FORWARD_10) }) {
                        Icon(Icons.Rounded.Forward10, contentDescription = "Forward 10 seconds", tint = npPrimaryText, modifier = Modifier.size(26.dp))
                    }
                }
                IconButton(onClick = onNext, modifier = Modifier.testTag("np_next_button")) {
                    Icon(OneUiIcons.skipNext(skin.iconStyle), contentDescription = "Next", tint = npPrimaryText, modifier = Modifier.size(if (skin.proButtonsLayout) 30.dp else 36.dp))
                }
                IconButton(onClick = onCycleRepeat, modifier = Modifier.testTag("np_repeat_button")) {
                    Icon(
                        OneUiIcons.repeat(skin.iconStyle, playback.repeatMode == RepeatModeOption.ONE),
                        contentDescription = "Repeat",
                        tint = if (playback.repeatMode != RepeatModeOption.OFF) npReadableAccent else npSecondaryText
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Up Next Queue & Volume Booster Shortcuts
            Row(
                modifier = Modifier.padding(bottom = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = if (hasRichBackdrop) boostPillColor else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.85f),
                    modifier = Modifier.clickable(onClick = onOpenQueue).testTag("np_queue_button")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(OneUiIcons.queue(skin.iconStyle), contentDescription = null, tint = npPrimaryText, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Up Next (${playback.queue.size})", style = MaterialTheme.typography.labelLarge, color = npPrimaryText)
                    }
                }
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = if (studio.volumeBoostEnabled) npReadableAccent.copy(alpha = 0.24f) else if (hasRichBackdrop) boostPillColor else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.85f),
                    modifier = Modifier.clickable(onClick = onOpenVolumeBooster).testTag("np_boost_button")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            OneUiIcons.volume(skin.iconStyle),
                            contentDescription = "Volume Booster",
                            tint = if (studio.volumeBoostEnabled) npReadableAccent else npPrimaryText,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (studio.volumeBoostEnabled) "${studio.volumeBoostPercent}%" else "Boost",
                            style = MaterialTheme.typography.labelLarge,
                            color = if (studio.volumeBoostEnabled) npReadableAccent else npPrimaryText
                        )
                    }
                }
            }
        }
                }
            }
        }
    }
}

@Composable
private fun SeekbarSection(
    positionMsFlow: StateFlow<Long>,
    durationMs: Long,
    seekbarStyle: SeekbarStyle,
    thicknessDp: Float,
    cornerRadiusDp: Float,
    waveformPeaks: FloatArray,
    timeColor: Color,
    showBadgePill: Boolean,
    pillColor: Color,
    onSeek: (Long) -> Unit
) {
    val haptics = androidx.compose.ui.platform.LocalHapticFeedback.current
    val positionMs by positionMsFlow.collectAsStateWithLifecycle()
    var isScrubbing by remember { mutableStateOf(false) }
    var scrubPosition by remember { mutableFloatStateOf(0f) }
    var lastHapticBucket by remember { mutableStateOf(-1) }

    val duration = durationMs.coerceAtLeast(1L)
    val rawPos = if (isScrubbing) scrubPosition else positionMs.toFloat()
    val smoothPos by animateFloatAsState(
        targetValue = rawPos.coerceIn(0f, duration.toFloat()),
        animationSpec = com.example.ui.components.OneUiSprings.SliderThumb,
        label = "npSeekThumb"
    )
    val displayPos = if (isScrubbing) scrubPosition else smoothPos
    val progress = (displayPos / duration.toFloat()).coerceIn(0f, 1f)

    when (seekbarStyle) {
        SeekbarStyle.THIN_LINE -> Slider(
            value = displayPos.coerceIn(0f, duration.toFloat()),
            onValueChange = {
                isScrubbing = true
                scrubPosition = it
                val bucket = ((it / duration.toFloat()) * 50f).toInt()
                if (bucket != lastHapticBucket) {
                    lastHapticBucket = bucket
                    haptics.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.TextHandleMove)
                }
            },
            onValueChangeFinished = {
                isScrubbing = false
                lastHapticBucket = -1
                onSeek(scrubPosition.toLong())
            },
            valueRange = 0f..duration.toFloat(),
            colors = SliderDefaults.colors(
                thumbColor = MaterialTheme.colorScheme.primary,
                activeTrackColor = MaterialTheme.colorScheme.primary,
                inactiveTrackColor = timeColor.copy(alpha = 0.34f)
            ),
            modifier = Modifier.fillMaxWidth().testTag("np_seekbar")
        )
        SeekbarStyle.THICK_ROUNDED -> ThickRoundedSeekbar(
            progress = progress,
            thicknessDp = thicknessDp,
            cornerRadiusDp = cornerRadiusDp,
            onSeekFraction = { f -> onSeek((f * duration).toLong()) },
            modifier = Modifier.fillMaxWidth().height(34.dp).padding(vertical = 8.dp).testTag("np_seekbar")
        )
        SeekbarStyle.WAVEFORM -> WaveformSeekbar(
            peaks = waveformPeaks,
            progress = progress,
            onSeekFraction = { f -> onSeek((f * duration).toLong()) },
            modifier = Modifier.fillMaxWidth().height((40f + thicknessDp * 1.4f).coerceIn(42f, 68f).dp).padding(vertical = 4.dp).testTag("np_seekbar")
        )
        SeekbarStyle.SEGMENTED_BAR -> ThickRoundedSeekbar(
            progress = progress,
            thicknessDp = thicknessDp,
            cornerRadiusDp = 4f,
            onSeekFraction = { f -> onSeek((f * duration).toLong()) },
            modifier = Modifier.fillMaxWidth().height(34.dp).padding(vertical = 8.dp).testTag("np_seekbar")
        )
    }

    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Surface(
            shape = RoundedCornerShape(8.dp),
            color = if (showBadgePill) pillColor else Color.Transparent
        ) {
            Text(
                formatDuration(displayPos.toLong()),
                style = MaterialTheme.typography.labelMedium,
                color = timeColor,
                modifier = if (showBadgePill) Modifier.padding(horizontal = 6.dp, vertical = 2.dp) else Modifier
            )
        }
        Surface(
            shape = RoundedCornerShape(8.dp),
            color = if (showBadgePill) pillColor else Color.Transparent
        ) {
            Text(
                formatDuration(durationMs),
                style = MaterialTheme.typography.labelMedium,
                color = timeColor,
                modifier = if (showBadgePill) Modifier.padding(horizontal = 6.dp, vertical = 2.dp) else Modifier
            )
        }
    }
}

@Composable
private fun ThickRoundedSeekbar(
    progress: Float,
    thicknessDp: Float,
    cornerRadiusDp: Float,
    onSeekFraction: (Float) -> Unit,
    modifier: Modifier = Modifier
) {
    val active = MaterialTheme.colorScheme.primary
    val inactive = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.18f)
    Canvas(
        modifier = modifier
            .pointerInput(Unit) {
                detectTapGestures { offset -> onSeekFraction((offset.x / size.width).coerceIn(0f, 1f)) }
            }
            .pointerInput(Unit) {
                detectHorizontalDragGestures { change, _ ->
                    change.consume()
                    onSeekFraction((change.position.x / size.width).coerceIn(0f, 1f))
                }
            }
    ) {
        val barH = thicknessDp.dp.toPx().coerceIn(4.dp.toPx(), size.height)
        val topY = (size.height - barH) / 2f
        val r = cornerRadiusDp.dp.toPx().coerceIn(0f, barH / 2f)
        drawRoundRect(inactive, Offset(0f, topY), Size(size.width, barH), CornerRadius(r, r))
        drawRoundRect(active, Offset(0f, topY), Size(size.width * progress.coerceIn(0f, 1f), barH), CornerRadius(r, r))
    }
}

@Composable
private fun WaveformSeekbar(
    peaks: FloatArray,
    progress: Float,
    onSeekFraction: (Float) -> Unit,
    modifier: Modifier = Modifier
) {
    val active = MaterialTheme.colorScheme.primary
    val inactive = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.22f)
    Canvas(
        modifier = modifier
            .pointerInput(Unit) {
                detectTapGestures { offset -> onSeekFraction((offset.x / size.width).coerceIn(0f, 1f)) }
            }
            .pointerInput(Unit) {
                detectHorizontalDragGestures { change, _ ->
                    change.consume()
                    onSeekFraction((change.position.x / size.width).coerceIn(0f, 1f))
                }
            }
    ) {
        if (peaks.isEmpty()) {
            // While decoding real audio peaks, render clean thin line placeholder
            val y = size.height / 2f
            drawRoundRect(inactive, Offset(0f, y - 2.dp.toPx()), Size(size.width, 4.dp.toPx()), CornerRadius(4f, 4f))
            drawRoundRect(active, Offset(0f, y - 2.dp.toPx()), Size(size.width * progress, 4.dp.toPx()), CornerRadius(4f, 4f))
            return@Canvas
        }
        val count = peaks.size
        val gap = 2.5.dp.toPx()
        val barW = ((size.width - gap * (count - 1)) / count).coerceAtLeast(2f)
        val centerY = size.height / 2f
        for (i in 0 until count) {
            val frac = i.toFloat() / count.coerceAtLeast(1)
            val h = (peaks[i].coerceIn(0.08f, 1f) * size.height * 0.92f).coerceAtLeast(4.dp.toPx())
            drawRoundRect(
                color = if (frac <= progress) active else inactive,
                topLeft = Offset(i * (barW + gap), centerY - h / 2f),
                size = Size(barW, h),
                cornerRadius = CornerRadius(barW / 2f, barW / 2f)
            )
        }
    }
}

@Composable
private fun SyncedLyricsPanel(
    lyrics: List<LyricLine>,
    isLoading: Boolean,
    positionMsFlow: StateFlow<Long>,
    fontSizeSp: Float,
    alignment: LyricsAlignment,
    offsetMs: Int,
    onAdjustOffset: (Int) -> Unit,
    onSeekToLine: (Long) -> Unit,
    onDismiss: () -> Unit
) {
    val positionMs by positionMsFlow.collectAsStateWithLifecycle()
    val adjustedPositionMs = positionMs + offsetMs
    val listState = rememberLazyListState()
    val isSynced = remember(lyrics) { lyrics.any { it.timeMs >= 0L } }
    val activeIdx = remember(lyrics, adjustedPositionMs, isSynced) {
        if (!isSynced) -1 else lyrics.indexOfLast { it.timeMs <= adjustedPositionMs }
    }
    val textAlign = when (alignment) {
        LyricsAlignment.LEFT -> TextAlign.Start
        LyricsAlignment.CENTER -> TextAlign.Center
        LyricsAlignment.RIGHT -> TextAlign.End
    }

    LaunchedEffect(activeIdx) {
        if (activeIdx >= 0) listState.animateScrollToItem((activeIdx - 2).coerceAtLeast(0))
    }

    val activeLyricColor = LocalReadableAccent.current
    val inactiveLyricAlpha = if (com.example.ui.theme.LocalSkinConfig.current.highContrastTextBoost) 0.88f else 0.74f

    Surface(
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surface.copy(
            alpha = if (com.example.ui.theme.LocalSkinConfig.current.highContrastTextBoost) 0.90f else 0.82f
        ),
        modifier = Modifier.fillMaxSize().clickable(onClick = onDismiss)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            if (isSynced) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        "Offset ${if (offsetMs >= 0) "+" else ""}${offsetMs}ms",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clickable { onAdjustOffset(-250) }
                    ) {
                        Text(
                            "-250",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(4.dp))
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clickable { onAdjustOffset(250) }
                    ) {
                        Text(
                            "+250",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }
            }

            when {
                isLoading -> Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text("Loading lyrics…", color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                lyrics.isEmpty() -> Box(modifier = Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            Icons.Rounded.Lyrics,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(40.dp)
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Text("No Lyrics Found", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
                        Text(
                            "Add a matching .lrc file beside the audio track or embed lyrics tags.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                    }
                }
                else -> LazyColumn(
                    state = listState,
                    modifier = Modifier.fillMaxSize().padding(horizontal = 20.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    itemsIndexed(
                        items = lyrics,
                        key = { idx, line -> "${idx}_${line.timeMs}" },
                        contentType = { _, _ -> "lyric_line" }
                    ) { idx, line ->
                        val isActive = idx == activeIdx
                        Text(
                            text = line.text,
                            style = MaterialTheme.typography.titleLarge.copy(
                                fontSize = (if (isActive) fontSizeSp + 2f else fontSizeSp).sp,
                                fontWeight = if (isActive) FontWeight.Bold else FontWeight.Normal
                            ),
                            color = if (isActive) activeLyricColor
                            else MaterialTheme.colorScheme.onSurface.copy(alpha = if (isSynced) inactiveLyricAlpha else 0.96f),
                            textAlign = textAlign,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { if (isSynced && line.timeMs >= 0L) onSeekToLine(line.timeMs) else onDismiss() }
                                .padding(vertical = 4.dp, horizontal = 6.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PhysicalDeckArtworkLive(
    positionMsFlow: StateFlow<Long>,
    durationMs: Long,
    skin: PhysicalDeckSkin,
    artUri: android.net.Uri?,
    title: String,
    artist: String,
    modifier: Modifier = Modifier
) {
    val positionMs by positionMsFlow.collectAsStateWithLifecycle()
    val frac = if (durationMs > 0L) (positionMs.toFloat() / durationMs).coerceIn(0f, 1f) else 0f
    PhysicalDeckArtwork(
        skin = skin,
        artUri = artUri,
        title = title,
        artist = artist,
        progressFraction = frac,
        modifier = modifier
    )
}

@Composable
private fun ExpressiveLyricsListLive(
    positionMsFlow: StateFlow<Long>,
    lyrics: List<LyricLine>,
    skin: com.example.domain.model.SkinConfig,
    studio: com.example.domain.model.StudioConfig,
    primaryText: Color,
    secondaryText: Color,
    accentColor: Color,
    onSeek: (Long) -> Unit,
    onShareQuote: (LyricLine) -> Unit,
    modifier: Modifier = Modifier
) {
    val positionMs by positionMsFlow.collectAsStateWithLifecycle()
    ExpressiveLyricsList(
        lyrics = lyrics,
        positionMs = positionMs,
        skin = skin,
        studio = studio,
        primaryText = primaryText,
        secondaryText = secondaryText,
        accentColor = accentColor,
        onSeek = onSeek,
        onShareQuote = onShareQuote,
        modifier = modifier
    )
}
