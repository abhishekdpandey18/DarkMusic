package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.IosShare
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.domain.model.AppPreferences
import com.example.domain.model.DeviceRamTier
import com.example.domain.model.WrappedBackdropSource
import com.example.domain.model.WrappedSlideType
import com.example.domain.model.WrappedSummary
import com.example.domain.model.formatDurationHms
import com.example.domain.model.formatShortHour
import com.example.domain.model.maskIfInitials
import com.example.ui.components.AlbumArtImage
import com.example.ui.components.CustomGalleryBackdropLayer
import com.example.ui.theme.ensureReadableOn

@Composable
internal fun WrappedStoryScreen(
    prefs: AppPreferences,
    summary: WrappedSummary,
    palette: WrappedPaletteUi,
    onClose: () -> Unit,
    onShareSlide: (WrappedSlideType) -> Unit
) {
    BackHandler { onClose() }
    val cfg = prefs.wrapped
    val slides = remember(cfg.slideOrder, cfg.hiddenSlides) {
        cfg.slideOrder.filterNot { it in cfg.hiddenSlides }.ifEmpty { listOf(WrappedSlideType.HERO_TIME) }
    }
    var currentIndex by remember { mutableIntStateOf(0) }
    var isPaused by remember { mutableStateOf(false) }
    val progress = remember { Animatable(0f) }

    val activeSlide = slides[currentIndex.coerceIn(0, slides.lastIndex)]
    val autoAdvanceMs = cfg.autoAdvanceSec.coerceAtLeast(0) * 1000
    val allowParticles = cfg.enableParticles && !prefs.lightweightMode && prefs.ramTier != DeviceRamTier.LOW_2_3_GB
    val maskNum: (String) -> String = { if (cfg.privacyBlurCounts) "•••" else it }

    LaunchedEffect(currentIndex, isPaused, autoAdvanceMs) {
        if (autoAdvanceMs <= 0) {
            progress.snapTo(1f)
            return@LaunchedEffect
        }
        if (isPaused) {
            progress.stop()
            return@LaunchedEffect
        }
        progress.snapTo(0f)
        progress.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = autoAdvanceMs, easing = LinearEasing)
        )
        if (currentIndex < slides.lastIndex) currentIndex++ else onClose()
    }

    val pulseTransition = rememberInfiniteTransition(label = "story_particles")
    val drift by pulseTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(6500, easing = LinearEasing), RepeatMode.Reverse),
        label = "drift"
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(palette.bgTop, palette.bgBottom)))
            .pointerInput(slides.size) {
                detectTapGestures(
                    onPress = {
                        isPaused = true
                        tryAwaitRelease()
                        isPaused = false
                    },
                    onTap = { offset ->
                        if (offset.x < size.width * 0.35f) {
                            if (currentIndex > 0) currentIndex--
                        } else {
                            if (currentIndex < slides.lastIndex) currentIndex++ else onClose()
                        }
                    }
                )
            }
    ) {
        if (cfg.backdropSource == WrappedBackdropSource.GALLERY_BG && prefs.skin.customBgUri.isNotBlank()) {
            CustomGalleryBackdropLayer(
                skin = prefs.skin,
                allowRealTimeBlur = !prefs.lightweightMode && prefs.ramTier.allowRealTimeBlur,
                dimBaseColor = palette.bgTop
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(palette.bgTop.copy(alpha = if (palette.isLightBg) 0.72f else 0.74f))
            )
        }

        if (allowParticles) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val rBase = size.minDimension * 0.22f
                drawCircle(
                    color = palette.accent.copy(alpha = 0.14f),
                    radius = rBase * (0.9f + drift * 0.25f),
                    center = Offset(size.width * (0.18f + drift * 0.15f), size.height * 0.22f)
                )
                drawCircle(
                    color = palette.accent.copy(alpha = 0.10f),
                    radius = rBase * (1.25f - drift * 0.20f),
                    center = Offset(size.width * 0.85f, size.height * (0.78f - drift * 0.12f))
                )
            }
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 18.dp, vertical = 12.dp)
        ) {
            // Segmented progress bars
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                slides.forEachIndexed { idx, _ ->
                    val fill = when {
                        idx < currentIndex -> 1f
                        idx == currentIndex -> progress.value
                        else -> 0f
                    }
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(4.dp)
                            .clip(RoundedCornerShape(2.dp))
                            .background(palette.primaryText.copy(alpha = 0.22f))
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(fill)
                                .height(4.dp)
                                .background(palette.accent)
                        )
                    }
                }
            }

            // Header row
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    "WRAPPED • ${summary.periodLabel.uppercase()}",
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                    color = palette.accent,
                    modifier = Modifier.weight(1f)
                )
                IconButton(onClick = onClose, modifier = Modifier.testTag("wrapped_story_close")) {
                    Icon(Icons.Rounded.Close, contentDescription = "Close Story", tint = palette.primaryText)
                }
            }

            // Slide Content
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                AnimatedContent(
                    targetState = activeSlide,
                    transitionSpec = { fadeIn(tween(220)) togetherWith fadeOut(tween(180)) },
                    label = "wrapped_story_slide"
                ) { slide ->
                    Surface(
                        shape = RoundedCornerShape(26.dp),
                        color = palette.cardBg.copy(alpha = 0.94f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(24.dp),
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            Text(
                                slide.label.uppercase(),
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = palette.accent
                            )
                            when (slide) {
                                WrappedSlideType.HERO_TIME -> {
                                    summary.topArtUri?.let { art ->
                                        AlbumArtImage(
                                            artUri = Uri.parse(art),
                                            contentDescription = "Top album art",
                                            cornerRadius = 18.dp,
                                            targetSizePx = 320,
                                            modifier = Modifier.size(136.dp)
                                        )
                                    }
                                    Text(
                                        maskNum(formatDurationHms(summary.totalMs)),
                                        style = MaterialTheme.typography.displaySmall.copy(
                                            fontWeight = FontWeight.Bold,
                                            fontFamily = palette.fontFamily
                                        ),
                                        color = palette.primaryText
                                    )
                                    Text(
                                        "${maskNum("${summary.totalPlays} plays")} across ${maskNum("${summary.uniqueTracks} unique tracks")} • ${summary.activeDays} active days",
                                        style = MaterialTheme.typography.bodyLarge,
                                        color = palette.secondaryText
                                    )
                                    summary.deltaPercent?.let { d ->
                                        val sign = if (d >= 0) "+" else ""
                                        Text(
                                            "$sign$d% compared to previous period",
                                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                            color = palette.accent
                                        )
                                    }
                                }

                                WrappedSlideType.TOP_TRACKS -> {
                                    summary.topTracks.take(5).forEachIndexed { idx, item ->
                                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                                            Text("${idx + 1}", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = palette.accent, modifier = Modifier.width(24.dp))
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(maskIfInitials(item.title, cfg.privacyInitialsOnly), style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold), color = palette.primaryText, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                                Text(maskIfInitials(item.subtitle, cfg.privacyInitialsOnly), style = MaterialTheme.typography.bodySmall, color = palette.secondaryText, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                            }
                                            Text(maskNum("${item.playCount}x"), style = MaterialTheme.typography.labelMedium, color = palette.accent)
                                        }
                                    }
                                }

                                WrappedSlideType.TOP_ARTISTS -> {
                                    summary.topArtists.take(5).forEachIndexed { idx, item ->
                                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                                            Text("#${idx + 1}", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = palette.accent, modifier = Modifier.width(34.dp))
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(maskIfInitials(item.title, cfg.privacyInitialsOnly), style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold), color = palette.primaryText, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                                Text(maskNum(formatDurationHms(item.totalMs)), style = MaterialTheme.typography.bodySmall, color = palette.secondaryText)
                                            }
                                            Text(maskNum("${item.playCount}"), style = MaterialTheme.typography.labelMedium, color = palette.accent)
                                        }
                                    }
                                }

                                WrappedSlideType.TOP_ALBUMS_GENRES -> {
                                    summary.topAlbums.take(3).forEachIndexed { idx, item ->
                                        Text("${idx + 1}. ${maskIfInitials(item.title, cfg.privacyInitialsOnly)} — ${maskIfInitials(item.subtitle, cfg.privacyInitialsOnly)}", style = MaterialTheme.typography.titleSmall, color = palette.primaryText, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    }
                                    if (summary.topGenres.isNotEmpty()) {
                                        Spacer(modifier = Modifier.height(6.dp))
                                        Text(
                                            "Top Genres: " + summary.topGenres.take(4).joinToString(" • ") { it.title },
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = palette.accent
                                        )
                                    }
                                }

                                WrappedSlideType.AUDIOPHILE_FORMAT -> {
                                    Text(
                                        String.format("%.0f%% Lossless", summary.losslessSharePct),
                                        style = MaterialTheme.typography.displaySmall.copy(fontWeight = FontWeight.Bold, fontFamily = palette.fontFamily),
                                        color = palette.primaryText
                                    )
                                    Text(
                                        "Average bitrate: ${if (summary.avgBitrateKbps > 0) "${summary.avgBitrateKbps} kbps" else "—"}",
                                        style = MaterialTheme.typography.bodyLarge,
                                        color = palette.secondaryText
                                    )
                                    Text(
                                        "Most used output: ${summary.topOutputRoute}",
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                                        color = palette.accent
                                    )
                                }

                                WrappedSlideType.TIME_STREAKS -> {
                                    Text(
                                        formatShortHour(summary.peakHour),
                                        style = MaterialTheme.typography.displaySmall.copy(fontWeight = FontWeight.Bold, fontFamily = palette.fontFamily),
                                        color = palette.primaryText
                                    )
                                    Text(
                                        "${summary.longestStreakDays} day streak • ${summary.activeDays} active days",
                                        style = MaterialTheme.typography.bodyLarge,
                                        color = palette.secondaryText
                                    )
                                    HourlyListeningHistogram(
                                        hourlyMs = summary.hourlyMs,
                                        accent = palette.accent,
                                        trackColor = palette.bgBottom.copy(alpha = 0.55f),
                                        labelColor = palette.secondaryText
                                    )
                                }

                                WrappedSlideType.LOYALTY_DISCOVERY -> {
                                    Text(
                                        String.format("%.0f%% Discovery", summary.discoveryRatePct),
                                        style = MaterialTheme.typography.displaySmall.copy(fontWeight = FontWeight.Bold, fontFamily = palette.fontFamily),
                                        color = palette.primaryText
                                    )
                                    Text(
                                        "${maskNum("${summary.newTracksCount} new")} vs ${maskNum("${summary.repeatTracksCount} repeats")}",
                                        style = MaterialTheme.typography.bodyLarge,
                                        color = palette.secondaryText
                                    )
                                    if (summary.mostReplayedSingleDayCount > 0) {
                                        Text(
                                            "Most replayed in a day: ${maskIfInitials(summary.mostReplayedSingleDayTitle, cfg.privacyInitialsOnly)} (${maskNum("${summary.mostReplayedSingleDayCount}x")})",
                                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                            color = palette.accent
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Bottom Share Action
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    if (autoAdvanceMs > 0) "Tap left/right • Hold to pause" else "Tap left/right • Manual",
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.secondaryText
                )
                Button(
                    onClick = { onShareSlide(activeSlide) },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = palette.accent,
                        contentColor = ensureReadableOn(palette.accent)
                    ),
                    shape = RoundedCornerShape(20.dp),
                    modifier = Modifier.testTag("wrapped_story_share_button")
                ) {
                    Icon(Icons.Rounded.IosShare, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Share Slide")
                }
            }
        }
    }
}
