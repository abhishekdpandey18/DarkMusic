package com.example.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.RepeatOne
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.domain.model.AlbumArtStyle
import com.example.domain.model.AppPreferences
import com.example.domain.model.CoverDoubleTapAction
import com.example.domain.model.RepeatModeOption
import com.example.domain.model.Track
import com.example.ui.theme.HeartRed
import com.example.ui.viewmodel.PlaybackUiState
import kotlinx.coroutines.flow.StateFlow

/**
 * Two-pane Split-Screen Landscape layout for Now Playing:
 * - Artwork pane with ambient glow & customizable double-tap left/right gesture overlay.
 * - Control pane with metadata, seekbar, One UI transport controls, Volume Booster quick toggle,
 *   and embedded Lyrics / Queue tabs.
 */
@Composable
fun NowPlayingLandscapePane(
    track: Track,
    playback: PlaybackUiState,
    positionMsFlow: StateFlow<Long>,
    prefs: AppPreferences,
    animatedVibrant: Color,
    npPrimaryText: Color,
    npSecondaryText: Color,
    npReadableAccent: Color,
    boostPillColor: Color,
    hasRichBackdrop: Boolean,
    textShadow: Shadow?,
    artworkContent: @Composable (Modifier) -> Unit,
    seekbarContent: @Composable () -> Unit,
    lyricsContent: @Composable (onDismiss: () -> Unit) -> Unit,
    onBack: () -> Unit,
    onPlayPause: () -> Unit,
    onNext: () -> Unit,
    onPrevious: () -> Unit,
    onToggleShuffle: () -> Unit,
    onCycleRepeat: () -> Unit,
    onToggleFavorite: () -> Unit,
    onOpenEqualizer: () -> Unit,
    onOpenVolumeBooster: () -> Unit,
    onSelectQueueIndex: (Int) -> Unit,
    onCoverDoubleTapAction: (CoverDoubleTapAction) -> Unit,
    onOpenFullScreenLyrics: () -> Unit = {}
) {
    val studio = prefs.studio
    val skin = prefs.skin
    val ratio = studio.landscapeSplitRatio

    val availableTabs = remember(studio.landscapeShowLyricsTab, studio.landscapeShowQueueTab) {
        buildList {
            add(0 to "Controls")
            if (studio.landscapeShowLyricsTab) add(1 to "Lyrics")
            if (studio.landscapeShowQueueTab) add(2 to "Queue")
        }
    }
    var selectedTab by remember { mutableIntStateOf(0) }
    if (availableTabs.none { it.first == selectedTab }) {
        selectedTab = 0
    }

    val artPane: @Composable (Modifier) -> Unit = { paneModifier ->
        Box(
            modifier = paneModifier
                .fillMaxHeight()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            contentAlignment = Alignment.Center
        ) {
            // Soft ambient glow behind artwork
            Box(
                modifier = Modifier
                    .fillMaxSize(0.86f)
                    .aspectRatio(1f, matchHeightConstraintsFirst = true)
                    .background(
                        Brush.radialGradient(
                            listOf(
                                animatedVibrant.copy(alpha = 0.28f),
                                Color.Transparent
                            )
                        )
                    )
            )
            CoverArtGestureOverlay(
                enabled = studio.doubleTapSeekEnabled,
                seekSeconds = studio.doubleTapSeekSeconds,
                leftAction = studio.doubleTapLeftAction,
                rightAction = studio.doubleTapRightAction,
                onActionTriggered = onCoverDoubleTapAction,
                onSingleTap = {
                    if (studio.landscapeShowLyricsTab) {
                        selectedTab = if (selectedTab == 1) 0 else 1
                    }
                },
                modifier = Modifier
                    .fillMaxHeight(0.92f)
                    .aspectRatio(1f, matchHeightConstraintsFirst = true)
                    .clip(RoundedCornerShape(if (skin.albumArtStyle == AlbumArtStyle.CIRCULAR_VINYL) 999.dp else skin.cornerRadiusDp.dp))
            ) {
                artworkContent(Modifier.fillMaxSize())
            }
        }
    }

    val controlPane: @Composable (Modifier) -> Unit = { paneModifier ->
        Column(
            modifier = paneModifier
                .fillMaxHeight()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Top bar with collapse, pane tab switcher, boost pill & EQ
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                IconButton(onClick = onBack, modifier = Modifier.testTag("np_landscape_collapse_btn")) {
                    Icon(
                        Icons.Rounded.KeyboardArrowDown,
                        contentDescription = "Collapse player",
                        tint = npPrimaryText
                    )
                }

                if (availableTabs.size > 1) {
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(16.dp))
                            .background(Color.Black.copy(alpha = 0.34f))
                            .padding(3.dp),
                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        availableTabs.forEach { (id, label) ->
                            val active = selectedTab == id
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(13.dp))
                                    .background(if (active) npReadableAccent.copy(alpha = 0.28f) else Color.Transparent)
                                    .clickable { selectedTab = id }
                                    .padding(horizontal = 12.dp, vertical = 8.dp)
                                    .testTag("np_landscape_tab_$id"),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                    color = if (active) Color.White else npSecondaryText
                                )
                            }
                        }
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (studio.volumeBoostEnabled) npReadableAccent.copy(alpha = 0.24f) else Color.Black.copy(alpha = 0.28f),
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .clickable(onClick = onOpenVolumeBooster)
                            .testTag("np_landscape_boost_btn")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                Icons.AutoMirrored.Rounded.VolumeUp,
                                contentDescription = "Volume Booster",
                                tint = if (studio.volumeBoostEnabled) npReadableAccent else npPrimaryText,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = if (studio.volumeBoostEnabled) "${studio.volumeBoostPercent}%" else "Boost",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (studio.volumeBoostEnabled) Color.White else npPrimaryText,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                    IconButton(onClick = onOpenEqualizer, modifier = Modifier.testTag("np_landscape_eq_btn")) {
                        Icon(
                            OneUiIcons.equalizer(skin.iconStyle),
                            contentDescription = "Equalizer",
                            tint = if (prefs.dsp.enabled) npReadableAccent else npPrimaryText
                        )
                    }
                }
            }

            AnimatedContent(
                targetState = selectedTab,
                transitionSpec = { fadeIn() togetherWith fadeOut() },
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                label = "landscapePaneContent"
            ) { tab ->
                when (tab) {
                    1 -> Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(vertical = 4.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        if (playback.lyrics.isNotEmpty()) {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = npReadableAccent.copy(alpha = 0.22f),
                                modifier = Modifier
                                    .align(Alignment.End)
                                    .clip(RoundedCornerShape(14.dp))
                                    .clickable(onClick = onOpenFullScreenLyrics)
                                    .testTag("np_landscape_fullscreen_lyrics_btn")
                            ) {
                                Text(
                                    text = "Full-Screen Lyrics",
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    color = npReadableAccent,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                                )
                            }
                        }
                        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                            lyricsContent { selectedTab = 0 }
                        }
                    }
                    2 -> LazyColumn(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(vertical = 4.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        itemsIndexed(
                            items = playback.queue,
                            key = { idx, item -> "${item.id}_$idx" },
                            contentType = { _, _ -> "landscape_queue_row" }
                        ) { idx, qTrack ->
                            val isCurrent = qTrack.id == track.id
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(
                                        if (isCurrent) npReadableAccent.copy(alpha = 0.22f)
                                        else Color.Black.copy(alpha = 0.20f)
                                    )
                                    .border(
                                        width = if (isCurrent) 1.dp else 0.dp,
                                        color = if (isCurrent) npReadableAccent.copy(alpha = 0.6f) else Color.Transparent,
                                        shape = RoundedCornerShape(14.dp)
                                    )
                                    .clickable { onSelectQueueIndex(idx) }
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "${idx + 1}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (isCurrent) npReadableAccent else npSecondaryText,
                                    modifier = Modifier.width(26.dp)
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = qTrack.title,
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Medium,
                                        color = npPrimaryText,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = qTrack.artist,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = npSecondaryText,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                    else -> Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(vertical = 4.dp),
                        verticalArrangement = Arrangement.Center
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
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
                                    text = "${track.artist} • ${track.album}",
                                    style = MaterialTheme.typography.bodyMedium.copy(shadow = textShadow),
                                    color = npSecondaryText,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            IconButton(
                                onClick = onToggleFavorite,
                                modifier = Modifier.testTag("np_landscape_fav_btn")
                            ) {
                                Icon(
                                    OneUiIcons.favorite(skin.iconStyle, track.isFavorite),
                                    contentDescription = "Favorite",
                                    tint = if (track.isFavorite) HeartRed else npPrimaryText
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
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
                            }
                            if (playback.lyrics.isNotEmpty()) {
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = npReadableAccent.copy(alpha = 0.22f),
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(10.dp))
                                        .clickable(onClick = onOpenFullScreenLyrics)
                                        .testTag("np_landscape_controls_fs_lyrics_btn")
                                ) {
                                    Text(
                                        text = "Full-Screen Lyrics",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = npReadableAccent,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))
                        seekbarContent()
                    }
                }
            }

            // Persistent bottom transport controls on the control pane
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 4.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onToggleShuffle, modifier = Modifier.testTag("np_landscape_shuffle_btn")) {
                    Icon(
                        OneUiIcons.shuffle(skin.iconStyle),
                        contentDescription = "Shuffle",
                        tint = if (playback.shuffleEnabled) npReadableAccent else npSecondaryText
                    )
                }
                IconButton(onClick = onPrevious, modifier = Modifier.testTag("np_landscape_prev_btn")) {
                    Icon(
                        OneUiIcons.skipPrev(skin.iconStyle),
                        contentDescription = "Previous",
                        tint = npPrimaryText,
                        modifier = Modifier.size(32.dp)
                    )
                }
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primary,
                    shadowElevation = 6.dp,
                    modifier = Modifier
                        .size(60.dp)
                        .clip(CircleShape)
                        .clickable(onClick = onPlayPause)
                        .testTag("np_landscape_play_pause_btn")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            if (playback.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                            contentDescription = if (playback.isPlaying) "Pause" else "Play",
                            tint = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.size(32.dp)
                        )
                    }
                }
                IconButton(onClick = onNext, modifier = Modifier.testTag("np_landscape_next_btn")) {
                    Icon(
                        OneUiIcons.skipNext(skin.iconStyle),
                        contentDescription = "Next",
                        tint = npPrimaryText,
                        modifier = Modifier.size(32.dp)
                    )
                }
                IconButton(onClick = onCycleRepeat, modifier = Modifier.testTag("np_landscape_repeat_btn")) {
                    Icon(
                        OneUiIcons.repeat(skin.iconStyle, playback.repeatMode == RepeatModeOption.ONE),
                        contentDescription = "Repeat",
                        tint = if (playback.repeatMode != RepeatModeOption.OFF) npReadableAccent else npSecondaryText
                    )
                }
            }
        }
    }

    Row(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (studio.landscapeSwapPanes) {
            controlPane(Modifier.weight(ratio.controlsWeight))
            artPane(Modifier.weight(ratio.artWeight))
        } else {
            artPane(Modifier.weight(ratio.artWeight))
            controlPane(Modifier.weight(ratio.controlsWeight))
        }
    }
}
