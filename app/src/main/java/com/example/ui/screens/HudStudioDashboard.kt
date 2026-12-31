package com.example.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.displayCutoutPadding
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.Lyrics
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.OpenInFull
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.domain.model.AppPreferences
import com.example.domain.model.CoverDoubleTapAction
import com.example.domain.model.LandscapePreviewDensity
import com.example.domain.model.LandscapeTabBarStyle
import com.example.domain.model.LibraryTab
import com.example.domain.model.RepeatModeOption
import com.example.domain.model.StudioConfig
import com.example.domain.model.Track
import com.example.ui.components.AlbumArtImage
import com.example.ui.components.CoverArtGestureOverlay
import com.example.ui.components.HudWaveformVisualizer
import com.example.ui.components.OneUiIcons
import com.example.ui.components.oneUiPressScale
import com.example.ui.theme.HeartRed
import com.example.ui.theme.LocalReadableAccent
import com.example.ui.util.formatDuration
import com.example.ui.viewmodel.PlaybackUiState
import kotlinx.coroutines.flow.StateFlow
import kotlin.math.abs

/**
 * Unified Samsung One UI horizontal/landscape split layout following the whole app's theme:
 * - Music selection pane (default 60%): Native One UI music header, configurable tabs, and scrollable vertical list.
 * - Player Preview pane (default 40%): Clean One UI Player Preview card. Tapping it expands into the full
 *   horizontal Now Playing screen with the user's chosen animation.
 * All proportions, swaps, densities, toggles, and chrome live-update from Settings -> Horizontal Library & Preview.
 */
@Composable
fun LandscapeOneUiSplitLayout(
    hasWholeAppBg: Boolean,
    visibleTabs: List<LibraryTab>,
    selectedTab: LibraryTab,
    pagerState: PagerState,
    prefs: AppPreferences,
    playback: PlaybackUiState,
    positionMsFlow: StateFlow<Long>,
    visualizerLevels: FloatArray,
    onSelectTab: (Int, LibraryTab) -> Unit,
    onUpdateStudio: ((StudioConfig) -> StudioConfig) -> Unit,
    onOpenSearch: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenTextBanner: () -> Unit,
    onOpenEqualizer: () -> Unit,
    onOpenVolumeBooster: () -> Unit,
    onOpenRituals: () -> Unit,
    onOpenQueue: () -> Unit,
    onRescan: () -> Unit,
    onExpandNowPlaying: () -> Unit,
    onOpenFullScreenLyrics: () -> Unit,
    onPlayPause: () -> Unit,
    onNext: () -> Unit,
    onPrevious: () -> Unit,
    onSeek: (Long) -> Unit,
    onSeekBy: (Long) -> Unit,
    onToggleShuffle: () -> Unit,
    onCycleRepeat: () -> Unit,
    onToggleFavorite: (Track) -> Unit,
    listPageContent: @Composable (pageIdx: Int, bottomPadding: PaddingValues) -> Unit
) {
    val studio = prefs.studio
    val bgColor = if (hasWholeAppBg) Color.Transparent else MaterialTheme.colorScheme.background
    val cardRadius = prefs.skin.cornerRadiusDp.coerceIn(14f, 28f).dp
    val ratio = studio.landscapeLibrarySplitRatio
    val showPreview = studio.landscapeShowPreviewCard
    val compactHdr = studio.landscapeCompactHeader

    val listPane: @Composable (Modifier) -> Unit = { paneMod ->
        Column(
            modifier = paneMod.fillMaxHeight()
        ) {
            // One UI Header (normal or compact)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp, vertical = if (compactHdr) 0.dp else 2.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Music",
                    style = (if (compactHdr) MaterialTheme.typography.titleLarge else MaterialTheme.typography.headlineSmall)
                        .copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onBackground
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (!showPreview && playback.currentTrack != null) {
                        IconButton(
                            onClick = onExpandNowPlaying,
                            modifier = Modifier.testTag("landscape_header_expand_btn")
                        ) {
                            Icon(
                                Icons.Rounded.OpenInFull,
                                contentDescription = "Open Now Playing",
                                tint = LocalReadableAccent.current
                            )
                        }
                    }
                    if (studio.landscapeShowTextBannerShortcut) {
                        IconButton(
                            onClick = onOpenTextBanner,
                            modifier = Modifier.testTag("landscape_text_banner_btn")
                        ) {
                            Icon(
                                Icons.Rounded.Campaign,
                                contentDescription = "Text Banner",
                                tint = MaterialTheme.colorScheme.onBackground
                            )
                        }
                    }
                    IconButton(
                        onClick = onOpenSearch,
                        modifier = Modifier.testTag("landscape_search_btn")
                    ) {
                        Icon(
                            OneUiIcons.search(prefs.skin.iconStyle),
                            contentDescription = "Search",
                            tint = MaterialTheme.colorScheme.onBackground
                        )
                    }
                    IconButton(
                        onClick = onOpenSettings,
                        modifier = Modifier.testTag("landscape_settings_btn")
                    ) {
                        Icon(
                            OneUiIcons.settings(prefs.skin.iconStyle),
                            contentDescription = "Settings",
                            tint = MaterialTheme.colorScheme.onBackground
                        )
                    }
                    var moreExpanded by remember { mutableStateOf(false) }
                    Box {
                        IconButton(
                            onClick = { moreExpanded = true },
                            modifier = Modifier.testTag("landscape_more_btn")
                        ) {
                            Icon(
                                Icons.Rounded.MoreVert,
                                contentDescription = "More options",
                                tint = MaterialTheme.colorScheme.onBackground
                            )
                        }
                        DropdownMenu(
                            expanded = moreExpanded,
                            onDismissRequest = { moreExpanded = false },
                            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
                        ) {
                            DropdownMenuItem(
                                text = { Text(if (showPreview) "Hide Player Preview" else "Show Player Preview") },
                                leadingIcon = {
                                    Icon(
                                        if (showPreview) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                        contentDescription = null
                                    )
                                },
                                onClick = {
                                    moreExpanded = false
                                    onUpdateStudio { it.copy(landscapeShowPreviewCard = !it.landscapeShowPreviewCard) }
                                }
                            )
                            if (showPreview) {
                                DropdownMenuItem(
                                    text = { Text("Swap List & Preview Sides") },
                                    leadingIcon = { Icon(Icons.Rounded.SwapHoriz, contentDescription = null) },
                                    onClick = {
                                        moreExpanded = false
                                        onUpdateStudio { it.copy(landscapeSwapLibraryPreview = !it.landscapeSwapLibraryPreview) }
                                    }
                                )
                            }
                            DropdownMenuItem(
                                text = { Text("Rescan Library") },
                                leadingIcon = { Icon(Icons.Rounded.Refresh, contentDescription = null) },
                                onClick = { moreExpanded = false; onRescan() }
                            )
                            DropdownMenuItem(
                                text = { Text("DSP Equalizer & Sleep Timer") },
                                onClick = { moreExpanded = false; onOpenEqualizer() }
                            )
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        if (studio.volumeBoostEnabled) "Volume Booster (${studio.volumeBoostPercent}%)"
                                        else "Volume Booster (Up to 500%)"
                                    )
                                },
                                onClick = { moreExpanded = false; onOpenVolumeBooster() }
                            )
                            DropdownMenuItem(
                                text = { Text("Text Banner (Say-It-Loud)") },
                                leadingIcon = { Icon(Icons.Rounded.Campaign, contentDescription = null) },
                                onClick = { moreExpanded = false; onOpenTextBanner() }
                            )
                            DropdownMenuItem(
                                text = { Text("A-B Loop, Radio & Focus Timer") },
                                onClick = { moreExpanded = false; onOpenRituals() }
                            )
                            if (playback.queue.isNotEmpty()) {
                                DropdownMenuItem(
                                    text = { Text("Up Next Queue") },
                                    onClick = { moreExpanded = false; onOpenQueue() }
                                )
                            }
                        }
                    }
                }
            }

            // One UI Tab Bar (Pill Tabs / Compact Icons / Hidden)
            if (studio.landscapeTabBarStyle != LandscapeTabBarStyle.HIDDEN) {
                val tabScrollState = rememberScrollState()
                val tabAccent = MaterialTheme.colorScheme.primary
                val tabOnAccent = MaterialTheme.colorScheme.onPrimary
                val tabIdleBg = MaterialTheme.colorScheme.surfaceVariant
                val tabIdleFg = MaterialTheme.colorScheme.onSurfaceVariant
                val iconOnly = studio.landscapeTabBarStyle == LandscapeTabBarStyle.ICON_ONLY
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(tabScrollState)
                        .padding(horizontal = 4.dp, vertical = if (compactHdr) 2.dp else 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    visibleTabs.forEachIndexed { tabIdx, tab ->
                        val isSelected = pagerState.currentPage == tabIdx
                        val pageOffset = ((pagerState.currentPage - tabIdx) + pagerState.currentPageOffsetFraction)
                            .let { abs(it).coerceIn(0f, 1f) }
                        val activeFraction = 1f - pageOffset
                        val pillCorner = (prefs.skin.cornerRadiusDp * 0.85f).coerceIn(6f, 22f).dp
                        val bg by animateColorAsState(
                            targetValue = androidx.compose.ui.graphics.lerp(tabIdleBg, tabAccent, activeFraction),
                            animationSpec = spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMedium),
                            label = "landTabBg"
                        )
                        val fg by animateColorAsState(
                            targetValue = androidx.compose.ui.graphics.lerp(tabIdleFg, tabOnAccent, activeFraction),
                            animationSpec = spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMedium),
                            label = "landTabFg"
                        )
                        val pillInteraction = remember { MutableInteractionSource() }
                        Surface(
                            shape = RoundedCornerShape(pillCorner),
                            color = bg,
                            modifier = Modifier
                                .clip(RoundedCornerShape(pillCorner))
                                .clickable(
                                    interactionSource = pillInteraction,
                                    indication = androidx.compose.material3.ripple(),
                                    onClick = { onSelectTab(tabIdx, tab) }
                                )
                                .testTag("landscape_tab_${tab.name.lowercase()}")
                        ) {
                            if (iconOnly) {
                                Box(
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = OneUiIcons.tabIcon(tab, prefs.skin.iconStyle),
                                        contentDescription = tab.label,
                                        tint = fg,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            } else {
                                Text(
                                    text = tab.label,
                                    style = MaterialTheme.typography.labelLarge.copy(
                                        fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium
                                    ),
                                    color = fg,
                                    modifier = Modifier.padding(
                                        horizontal = if (compactHdr) 12.dp else 14.dp,
                                        vertical = if (compactHdr) 6.dp else 8.dp
                                    )
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(if (compactHdr) 2.dp else 4.dp))

            // Native One UI Vertical List / Pager
            HorizontalPager(
                state = pagerState,
                beyondViewportPageCount = 1,
                key = { idx -> visibleTabs.getOrNull(idx)?.name ?: idx.toString() },
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) { pageIdx ->
                listPageContent(pageIdx, PaddingValues(bottom = 12.dp))
            }
        }
    }

    val previewPane: @Composable (Modifier) -> Unit = { paneMod ->
        LandscapeOneUiPlayerPreview(
            prefs = prefs,
            playback = playback,
            positionMsFlow = positionMsFlow,
            visualizerLevels = visualizerLevels,
            cardRadius = cardRadius,
            onExpandNowPlaying = onExpandNowPlaying,
            onOpenFullScreenLyrics = onOpenFullScreenLyrics,
            onOpenVolumeBooster = onOpenVolumeBooster,
            onPlayPause = onPlayPause,
            onNext = onNext,
            onPrevious = onPrevious,
            onSeek = onSeek,
            onSeekBy = onSeekBy,
            onToggleShuffle = onToggleShuffle,
            onCycleRepeat = onCycleRepeat,
            onToggleFavorite = onToggleFavorite,
            modifier = paneMod.fillMaxHeight()
        )
    }

    Row(
        modifier = Modifier
            .fillMaxSize()
            .background(bgColor)
            .statusBarsPadding()
            .navigationBarsPadding()
            .displayCutoutPadding()
            .padding(horizontal = 12.dp, vertical = if (compactHdr) 4.dp else 8.dp)
            .testTag("landscape_oneui_split_layout"),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (!showPreview) {
            listPane(Modifier.weight(1f))
        } else if (studio.landscapeSwapLibraryPreview) {
            previewPane(Modifier.weight(ratio.previewWeight))
            listPane(Modifier.weight(ratio.listWeight))
        } else {
            listPane(Modifier.weight(ratio.listWeight))
            previewPane(Modifier.weight(ratio.previewWeight))
        }
    }
}

@Composable
private fun LandscapeOneUiPlayerPreview(
    prefs: AppPreferences,
    playback: PlaybackUiState,
    positionMsFlow: StateFlow<Long>,
    visualizerLevels: FloatArray,
    cardRadius: androidx.compose.ui.unit.Dp,
    onExpandNowPlaying: () -> Unit,
    onOpenFullScreenLyrics: () -> Unit,
    onOpenVolumeBooster: () -> Unit,
    onPlayPause: () -> Unit,
    onNext: () -> Unit,
    onPrevious: () -> Unit,
    onSeek: (Long) -> Unit,
    onSeekBy: (Long) -> Unit,
    onToggleShuffle: () -> Unit,
    onCycleRepeat: () -> Unit,
    onToggleFavorite: (Track) -> Unit,
    modifier: Modifier = Modifier
) {
    val studio = prefs.studio
    val density = studio.landscapePreviewDensity
    val track = playback.currentTrack
    val accent = LocalReadableAccent.current
    val primary = MaterialTheme.colorScheme.primary
    val surfaceColor = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.92f)
    val onSurface = MaterialTheme.colorScheme.onSurface
    val onSurfaceVariant = MaterialTheme.colorScheme.onSurfaceVariant
    val previewInteraction = remember { MutableInteractionSource() }

    val rawPosMs by positionMsFlow.collectAsStateWithLifecycle()
    val durationMs = playback.durationMs.coerceAtLeast(1L)
    var dragging by remember { mutableStateOf(false) }
    var dragFraction by remember { mutableFloatStateOf(0f) }
    val progress = if (dragging) dragFraction else (rawPosMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f)

    val baseArtSize = when (density) {
        LandscapePreviewDensity.COMFORTABLE -> 114f
        LandscapePreviewDensity.COMPACT -> 104f
        LandscapePreviewDensity.MINIMAL -> 148f
    }
    val artSizeDp = (baseArtSize * studio.landscapePreviewArtworkScale).coerceIn(76f, 196f).dp
    val pro = studio.proOptions
    val artBorderDp = pro.getFloat("vis_art_border_dp").coerceIn(0f, 4f).dp
    val skipIconSizeDp = pro.getFloat("ctl_skip_icon_size").coerceIn(22f, 38f).dp
    val showVisualizer = studio.landscapePreviewShowVisualizer && density == LandscapePreviewDensity.COMFORTABLE
    val showSeekbar = studio.landscapePreviewShowSeekbar && density != LandscapePreviewDensity.MINIMAL
    val showShuffleRepeat = studio.landscapePreviewShowShuffleRepeat && density != LandscapePreviewDensity.MINIMAL
    val showBoostPill = studio.landscapePreviewShowBoostPill && density == LandscapePreviewDensity.COMFORTABLE

    Surface(
        shape = RoundedCornerShape(cardRadius),
        color = surfaceColor,
        tonalElevation = 2.dp,
        modifier = modifier
            .oneUiPressScale(previewInteraction, 0.985f)
            .clip(RoundedCornerShape(cardRadius))
            .clickable(
                interactionSource = previewInteraction,
                indication = androidx.compose.material3.ripple(),
                enabled = track != null,
                onClick = onExpandNowPlaying
            )
            .testTag("landscape_player_preview_card")
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .then(
                    if (studio.landscapePreviewAmbientTint) {
                        Modifier.background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    primary.copy(alpha = if (track != null) 0.14f else 0.04f),
                                    Color.Transparent,
                                    primary.copy(alpha = 0.06f)
                                )
                            )
                        )
                    } else {
                        Modifier
                    }
                )
        ) {
            if (track == null) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(20.dp),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    AlbumArtImage(
                        artUri = null,
                        contentDescription = "No track playing",
                        cornerRadius = cardRadius,
                        targetSizePx = 256,
                        modifier = Modifier.size(104.dp)
                    )
                    Spacer(modifier = Modifier.height(14.dp))
                    Text(
                        text = "Nothing Playing",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = onSurface
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = if (studio.landscapeSwapLibraryPreview) "Tap any track on the right to start listening"
                        else "Tap any track on the left to start listening",
                        style = MaterialTheme.typography.bodySmall,
                        color = onSurfaceVariant
                    )
                }
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 16.dp, vertical = if (density == LandscapePreviewDensity.COMPACT) 8.dp else 12.dp),
                    verticalArrangement = Arrangement.SpaceBetween,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    // Header row: "Now Playing" + Expand / Full-Screen Lyrics
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Now Playing",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            color = accent
                        )
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            if (playback.lyrics.isNotEmpty()) {
                                IconButton(
                                    onClick = onOpenFullScreenLyrics,
                                    modifier = Modifier.size(48.dp).testTag("landscape_preview_lyrics_btn")
                                ) {
                                    Icon(
                                        Icons.Rounded.Lyrics,
                                        contentDescription = "Full-Screen Lyrics",
                                        tint = accent,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                            IconButton(
                                onClick = onExpandNowPlaying,
                                modifier = Modifier.size(48.dp).testTag("landscape_preview_expand_btn")
                            ) {
                                Icon(
                                    Icons.Rounded.OpenInFull,
                                    contentDescription = "Open full player",
                                    tint = onSurfaceVariant,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }

                    // Cover art with double-tap seek + tap to expand full player
                    CoverArtGestureOverlay(
                        enabled = studio.doubleTapSeekEnabled,
                        seekSeconds = studio.doubleTapSeekSeconds,
                        leftAction = studio.doubleTapLeftAction,
                        rightAction = studio.doubleTapRightAction,
                        onSingleTap = onExpandNowPlaying,
                        onActionTriggered = { action ->
                            when (action) {
                                CoverDoubleTapAction.SEEK_BACKWARD -> onSeekBy(-(studio.doubleTapSeekSeconds * 1000L))
                                CoverDoubleTapAction.SEEK_FORWARD -> onSeekBy(studio.doubleTapSeekSeconds * 1000L)
                                CoverDoubleTapAction.PLAY_PAUSE -> onPlayPause()
                                CoverDoubleTapAction.PREV_TRACK -> onPrevious()
                                CoverDoubleTapAction.NEXT_TRACK -> onNext()
                                CoverDoubleTapAction.TOGGLE_FAVORITE -> onToggleFavorite(track)
                                CoverDoubleTapAction.TOGGLE_LYRICS -> onOpenFullScreenLyrics()
                                CoverDoubleTapAction.NONE -> Unit
                            }
                        },
                        modifier = Modifier
                            .size(artSizeDp)
                            .clip(RoundedCornerShape((prefs.skin.cornerRadiusDp * 0.9f).coerceIn(12f, 24f).dp))
                            .then(
                                if (artBorderDp > 0.dp) {
                                    Modifier.border(
                                        width = artBorderDp,
                                        color = primary.copy(alpha = 0.55f),
                                        shape = RoundedCornerShape((prefs.skin.cornerRadiusDp * 0.9f).coerceIn(12f, 24f).dp)
                                    )
                                } else {
                                    Modifier
                                }
                            )
                    ) {
                        AlbumArtImage(
                            artUri = track.albumArtUri,
                            contentDescription = track.album,
                            cornerRadius = (prefs.skin.cornerRadiusDp * 0.9f).coerceIn(12f, 24f).dp,
                            targetSizePx = 420,
                            preferRgb565 = false,
                            modifier = Modifier.fillMaxSize()
                        )
                    }

                    // Title + Artist + Favorite
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(
                            modifier = Modifier.weight(1f),
                            horizontalAlignment = if (density == LandscapePreviewDensity.MINIMAL) Alignment.CenterHorizontally else Alignment.Start
                        ) {
                            Text(
                                text = track.title,
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = track.artist,
                                style = MaterialTheme.typography.bodySmall,
                                color = onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        if (density != LandscapePreviewDensity.MINIMAL) {
                            IconButton(
                                onClick = { onToggleFavorite(track) },
                                modifier = Modifier.size(48.dp)
                            ) {
                                Icon(
                                    OneUiIcons.favorite(prefs.skin.iconStyle, track.isFavorite),
                                    contentDescription = "Favorite",
                                    tint = if (track.isFavorite) HeartRed else onSurfaceVariant
                                )
                            }
                        }
                    }

                    // Optional theme-matched audio bars
                    if (showVisualizer) {
                        HudWaveformVisualizer(
                            levels = visualizerLevels,
                            isPlaying = playback.isPlaying,
                            barCount = 24,
                            accentColor = primary,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(22.dp)
                        )
                    }

                    // Optional slim progress slider + timestamps
                    if (showSeekbar) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            Slider(
                                value = progress,
                                onValueChange = {
                                    dragging = true
                                    dragFraction = it
                                },
                                onValueChangeFinished = {
                                    dragging = false
                                    onSeek((dragFraction * durationMs).toLong())
                                },
                                colors = SliderDefaults.colors(
                                    thumbColor = primary,
                                    activeTrackColor = primary,
                                    inactiveTrackColor = MaterialTheme.colorScheme.outlineVariant
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(22.dp)
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(horizontal = 2.dp),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = formatDuration((progress * durationMs).toLong()),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = onSurfaceVariant
                                )
                                Text(
                                    text = formatDuration(durationMs),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = onSurfaceVariant
                                )
                            }
                        }
                    }

                    // Native One UI Transport Controls
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (showShuffleRepeat) {
                            IconButton(onClick = onToggleShuffle, modifier = Modifier.size(48.dp)) {
                                Icon(
                                    OneUiIcons.shuffle(prefs.skin.iconStyle),
                                    contentDescription = "Shuffle",
                                    tint = if (playback.shuffleEnabled) accent else onSurfaceVariant,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                        if (density != LandscapePreviewDensity.MINIMAL) {
                            IconButton(onClick = onPrevious, modifier = Modifier.size(48.dp)) {
                                Icon(
                                    OneUiIcons.skipPrev(prefs.skin.iconStyle),
                                    contentDescription = "Previous",
                                    tint = onSurface,
                                    modifier = Modifier.size(skipIconSizeDp)
                                )
                            }
                        }
                        Surface(
                            shape = CircleShape,
                            color = primary,
                            shadowElevation = 4.dp,
                            modifier = Modifier
                                .size(if (density == LandscapePreviewDensity.MINIMAL) 56.dp else 50.dp)
                                .clip(CircleShape)
                                .clickable(onClick = onPlayPause)
                                .testTag("landscape_preview_play_pause_btn")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    if (playback.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                    contentDescription = if (playback.isPlaying) "Pause" else "Play",
                                    tint = MaterialTheme.colorScheme.onPrimary,
                                    modifier = Modifier.size(if (density == LandscapePreviewDensity.MINIMAL) 32.dp else 28.dp)
                                )
                            }
                        }
                        if (density != LandscapePreviewDensity.MINIMAL) {
                            IconButton(onClick = onNext, modifier = Modifier.size(48.dp)) {
                                Icon(
                                    OneUiIcons.skipNext(prefs.skin.iconStyle),
                                    contentDescription = "Next",
                                    tint = onSurface,
                                    modifier = Modifier.size(skipIconSizeDp)
                                )
                            }
                        }
                        if (showShuffleRepeat) {
                            IconButton(onClick = onCycleRepeat, modifier = Modifier.size(48.dp)) {
                                Icon(
                                    OneUiIcons.repeat(prefs.skin.iconStyle, playback.repeatMode == RepeatModeOption.ONE),
                                    contentDescription = "Repeat",
                                    tint = if (playback.repeatMode != RepeatModeOption.OFF) accent else onSurfaceVariant,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }

                    // Optional compact Volume Booster pill matching app theme
                    if (showBoostPill) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (studio.volumeBoostEnabled) primary.copy(alpha = 0.16f)
                            else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                            modifier = Modifier
                                .clip(RoundedCornerShape(12.dp))
                                .clickable(onClick = onOpenVolumeBooster)
                                .testTag("landscape_preview_boost_btn")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    Icons.AutoMirrored.Rounded.VolumeUp,
                                    contentDescription = "Volume Booster",
                                    tint = if (studio.volumeBoostEnabled) accent else onSurfaceVariant,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = if (studio.volumeBoostEnabled) "Boost ${studio.volumeBoostPercent}% · Limiter On"
                                    else "Volume Booster",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = if (studio.volumeBoostEnabled) accent else onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
