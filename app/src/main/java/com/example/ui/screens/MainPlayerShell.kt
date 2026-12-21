package com.example.ui.screens

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.media.AudioManager
import android.net.Uri
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LargeTopAppBar
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.domain.model.BgImageScope
import com.example.domain.model.GestureAction
import com.example.domain.model.LibraryTab
import com.example.domain.model.Track
import com.example.ui.components.AddToPlaylistSheet
import com.example.ui.components.CustomGalleryBackdropLayer
import com.example.ui.components.MiniPlayerBar
import com.example.ui.components.NowPlayingScreen
import com.example.ui.components.PermissionGateView
import com.example.ui.components.TrackActionsSheet
import com.example.ui.components.TrackInfoAndTagDialog
import com.example.ui.theme.rememberSunsetShiftAlpha
import com.example.ui.viewmodel.MusicViewModel
import androidx.compose.ui.graphics.Color
import kotlinx.coroutines.launch
import kotlin.math.sqrt

private data class CollectionOverlay(
    val title: String,
    val subtitle: String,
    val artworkUri: Uri?,
    val tracks: List<Track>
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainPlayerShell(
    viewModel: MusicViewModel,
    hasAudioPermission: Boolean,
    initialLaunchTarget: String? = null,
    onRequestPermission: () -> Unit,
    onOpenSystemSettings: () -> Unit
) {
    val prefs by viewModel.preferences.collectAsStateWithLifecycle()
    val playback by viewModel.playbackState.collectAsStateWithLifecycle()
    val visibleTracks by viewModel.visibleTracks.collectAsStateWithLifecycle()
    val favoriteTracks by viewModel.favoriteTracks.collectAsStateWithLifecycle()
    val albums by viewModel.albums.collectAsStateWithLifecycle()
    val artists by viewModel.artists.collectAsStateWithLifecycle()
    val genres by viewModel.genres.collectAsStateWithLifecycle()
    val folders by viewModel.folders.collectAsStateWithLifecycle()
    val userPlaylists by viewModel.userPlaylists.collectAsStateWithLifecycle()
    val smartPlaylists by viewModel.smartPlaylists.collectAsStateWithLifecycle()
    val searchHistory by viewModel.searchHistory.collectAsStateWithLifecycle()
    val monthlyStats by viewModel.monthlyStats.collectAsStateWithLifecycle()
    val isScanning by viewModel.isScanning.collectAsStateWithLifecycle()
    val allEqPresets by viewModel.allEqPresets.collectAsStateWithLifecycle()
    val eqAutoRules by viewModel.eqAutoRules.collectAsStateWithLifecycle()
    val safFolders by viewModel.safFolders.collectAsStateWithLifecycle()
    val skinSlots by viewModel.skinSlots.collectAsStateWithLifecycle()
    val cueTracks by viewModel.cueTracks.collectAsStateWithLifecycle()
    val artworkDownloadState by viewModel.artworkDownloadState.collectAsStateWithLifecycle()
    val wrappedPeriod by viewModel.wrappedPeriod.collectAsStateWithLifecycle()
    val wrappedSummary by viewModel.wrappedSummary.collectAsStateWithLifecycle()
    val wrappedLoading by viewModel.wrappedLoading.collectAsStateWithLifecycle()
    val availableWrappedYears by viewModel.availableWrappedYears.collectAsStateWithLifecycle()
    val hiddenFolderPaths by viewModel.hiddenFolderPaths.collectAsStateWithLifecycle()
    val usbDacStatus by viewModel.usbDacStatus.collectAsStateWithLifecycle()
    val loopStartMs by viewModel.loopStartMs.collectAsStateWithLifecycle()
    val loopEndMs by viewModel.loopEndMs.collectAsStateWithLifecycle()
    val activeBookmarks by viewModel.activeBookmarks.collectAsStateWithLifecycle()
    val allRatings by viewModel.allRatings.collectAsStateWithLifecycle()
    val smartRules by viewModel.smartRules.collectAsStateWithLifecycle()
    val trashBin by viewModel.trashBin.collectAsStateWithLifecycle()
    val settingsHistory by viewModel.settingsHistory.collectAsStateWithLifecycle()
    val pomodoroActive by viewModel.pomodoroActive.collectAsStateWithLifecycle()

    LifecycleEventEffect(Lifecycle.Event.ON_START) {
        viewModel.setUiActive(true)
    }
    LifecycleEventEffect(Lifecycle.Event.ON_STOP) {
        viewModel.setUiActive(false)
    }

    val visibleTabs = remember(prefs.tabOrder, prefs.skin.hiddenTabs) {
        prefs.tabOrder.filterNot { it in prefs.skin.hiddenTabs }.ifEmpty { listOf(LibraryTab.TRACKS) }
    }

    // Confirmed default startup tab: Tracks
    var selectedTab by remember { mutableStateOf(LibraryTab.TRACKS) }
    LaunchedEffect(visibleTabs) {
        if (selectedTab !in visibleTabs) selectedTab = visibleTabs.first()
    }

    var showNowPlaying by remember { mutableStateOf(false) }
    var showSearch by remember { mutableStateOf(false) }
    var showSettings by remember { mutableStateOf(false) }
    var showWrapped by remember { mutableStateOf(false) }
    var showDrivingMode by remember { mutableStateOf(false) }
    var showStandMode by remember { mutableStateOf(false) }
    var showRitualsSheet by remember { mutableStateOf(false) }
    var showLibraryTools by remember { mutableStateOf(false) }
    var libraryToolsInitialTab by remember { mutableStateOf(0) }
    var showQueueSheet by remember { mutableStateOf(false) }
    var showEqualizerSheet by remember { mutableStateOf(false) }
    var activeCollection by remember { mutableStateOf<CollectionOverlay?>(null) }
    var trackForActions by remember { mutableStateOf<Track?>(null) }
    var trackForPlaylist by remember { mutableStateOf<Track?>(null) }
    var trackForDetails by remember { mutableStateOf<Track?>(null) }

    val snackbarHostState = remember { SnackbarHostState() }
    val uiScope = rememberCoroutineScope()
    val context = LocalContext.current
    val audioManager = remember { context.getSystemService(Context.AUDIO_SERVICE) as AudioManager }

    LaunchedEffect(Unit) {
        viewModel.toastMessage.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    LaunchedEffect(initialLaunchTarget, visibleTracks.size) {
        when (initialLaunchTarget) {
            "search" -> showSearch = true
            "wrapped" -> showWrapped = true
            "play" -> if (visibleTracks.isNotEmpty() && !playback.isPlaying) {
                viewModel.playTracks(visibleTracks, 0, false)
            }
        }
    }

    fun executeGestureAction(action: GestureAction) {
        when (action) {
            GestureAction.NONE, GestureAction.TOGGLE_LYRICS -> Unit
            GestureAction.NEXT_TRACK -> viewModel.skipNext()
            GestureAction.PREV_TRACK -> viewModel.skipPrevious()
            GestureAction.PLAY_PAUSE -> viewModel.togglePlayPause()
            GestureAction.SEEK_FORWARD_10 -> viewModel.seekBy(10_000L)
            GestureAction.SEEK_BACK_10 -> viewModel.seekBy(-10_000L)
            GestureAction.SKIP_ALBUM -> viewModel.skipNextAlbum()
            GestureAction.OPEN_QUEUE -> if (playback.queue.isNotEmpty()) showQueueSheet = true
            GestureAction.EXPAND_PLAYER -> if (playback.currentTrack != null) showNowPlaying = true
            GestureAction.COLLAPSE_PLAYER -> showNowPlaying = false
            GestureAction.TOGGLE_FAVORITE -> playback.currentTrack?.let(viewModel::toggleFavorite)
            GestureAction.VOLUME_UP -> audioManager.adjustStreamVolume(AudioManager.STREAM_MUSIC, AudioManager.ADJUST_RAISE, AudioManager.FLAG_SHOW_UI)
            GestureAction.VOLUME_DOWN -> audioManager.adjustStreamVolume(AudioManager.STREAM_MUSIC, AudioManager.ADJUST_LOWER, AudioManager.FLAG_SHOW_UI)
        }
    }

    // Optional Shake-to-Skip accelerometer listener (configurable sensitivity)
    var lastShakeMs by remember { mutableLongStateOf(0L) }
    DisposableEffect(prefs.shakeToSkipEnabled, prefs.shakeSensitivity) {
        if (!prefs.shakeToSkipEnabled) return@DisposableEffect onDispose {}
        val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as SensorManager
        val accel = sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
        val listener = object : SensorEventListener {
            override fun onSensorChanged(event: SensorEvent) {
                val x = event.values[0]
                val y = event.values[1]
                val z = event.values[2]
                val gForce = sqrt((x * x + y * y + z * z).toDouble()) / SensorManager.GRAVITY_EARTH
                val now = System.currentTimeMillis()
                if (gForce > prefs.shakeSensitivity.toDouble() && now - lastShakeMs > 1200L) {
                    lastShakeMs = now
                    viewModel.skipNext()
                }
            }
            override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
        }
        accel?.let { sensorManager.registerListener(listener, it, SensorManager.SENSOR_DELAY_UI) }
        onDispose { sensorManager.unregisterListener(listener) }
    }

    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()
    val listBottomPadding = PaddingValues(bottom = if (playback.currentTrack != null) 112.dp else 32.dp)

    val hasWholeAppBg = prefs.skin.customBgUri.isNotBlank() && prefs.skin.customBgScope == BgImageScope.WHOLE_APP
    val allowRealTimeBlur = !prefs.lightweightMode && prefs.ramTier.allowRealTimeBlur

    Box(modifier = Modifier.fillMaxSize()) {
        if (hasWholeAppBg) {
            CustomGalleryBackdropLayer(
                skin = prefs.skin,
                allowRealTimeBlur = allowRealTimeBlur,
                dimBaseColor = MaterialTheme.colorScheme.background
            )
        }
        Scaffold(
            modifier = Modifier
                .fillMaxSize()
                .nestedScroll(scrollBehavior.nestedScrollConnection),
            containerColor = if (hasWholeAppBg) Color.Transparent else MaterialTheme.colorScheme.background,
            snackbarHost = {
                SnackbarHost(
                    hostState = snackbarHostState,
                    modifier = Modifier.padding(bottom = if (playback.currentTrack != null) 88.dp else 16.dp)
                )
            },
            topBar = {
                LargeTopAppBar(
                    title = {
                        Text(
                            text = stringResource(R.string.header_music),
                            style = MaterialTheme.typography.headlineLarge.copy(fontWeight = FontWeight.Bold)
                        )
                    },
                    actions = {
                        IconButton(
                            onClick = { showSearch = true },
                            modifier = Modifier.testTag("header_search_button")
                        ) {
                            Icon(Icons.Rounded.Search, contentDescription = stringResource(R.string.action_search))
                        }
                        IconButton(
                            onClick = { showSettings = true },
                            modifier = Modifier.testTag("header_settings_button")
                        ) {
                            Icon(Icons.Rounded.Settings, contentDescription = stringResource(R.string.action_settings))
                        }
                        var moreExpanded by remember { mutableStateOf(false) }
                        Box {
                            IconButton(
                                onClick = { moreExpanded = true },
                                modifier = Modifier.testTag("header_more_button")
                            ) {
                                Icon(Icons.Rounded.MoreVert, contentDescription = stringResource(R.string.action_more))
                            }
                            DropdownMenu(
                                expanded = moreExpanded,
                                onDismissRequest = { moreExpanded = false },
                                containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
                            ) {
                                DropdownMenuItem(
                                    text = { Text("Rescan Library") },
                                    leadingIcon = { Icon(Icons.Rounded.Refresh, contentDescription = null) },
                                    onClick = { moreExpanded = false; viewModel.scanLibrary() }
                                )
                                DropdownMenuItem(
                                    text = { Text("DSP Equalizer & Sleep Timer") },
                                    onClick = { moreExpanded = false; showEqualizerSheet = true }
                                )
                                DropdownMenuItem(
                                    text = { Text("A-B Loop, Radio & Focus Timer") },
                                    onClick = { moreExpanded = false; showRitualsSheet = true }
                                )
                                if (playback.queue.isNotEmpty()) {
                                    DropdownMenuItem(
                                        text = { Text("Up Next Queue") },
                                        onClick = { moreExpanded = false; showQueueSheet = true }
                                    )
                                }
                                DropdownMenuItem(
                                    text = { Text("Settings & Studio") },
                                    onClick = { moreExpanded = false; showSettings = true }
                                )
                            }
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = if (hasWholeAppBg) Color.Transparent else MaterialTheme.colorScheme.background,
                        scrolledContainerColor = if (hasWholeAppBg) MaterialTheme.colorScheme.background.copy(alpha = 0.72f) else MaterialTheme.colorScheme.background
                    ),
                    scrollBehavior = scrollBehavior
                )
            }
        ) { innerPadding ->
            if (!hasAudioPermission && visibleTracks.isEmpty()) {
                PermissionGateView(
                    onRequestPermission = onRequestPermission,
                    onOpenSettings = onOpenSystemSettings,
                    modifier = Modifier.padding(innerPadding)
                )
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(top = innerPadding.calculateTopPadding())
                ) {
                    if (!hasAudioPermission) {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.secondaryContainer,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 6.dp)
                                .clickable { onRequestPermission() }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "Playing built-in demo tracks · Tap to add local music",
                                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                                    modifier = Modifier.weight(1f)
                                )
                                Text(
                                    text = "Allow",
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                    // Horizontal Scrollable Customizable One UI Tab Strip synced with HorizontalPager
                    val initialTabIdx = remember(visibleTabs) {
                        visibleTabs.indexOf(selectedTab).coerceAtLeast(0)
                    }
                    val pagerState = rememberPagerState(
                        initialPage = initialTabIdx,
                        pageCount = { visibleTabs.size }
                    )
                    LaunchedEffect(pagerState.currentPage, visibleTabs) {
                        visibleTabs.getOrNull(pagerState.currentPage)?.let { tab ->
                            if (selectedTab != tab) selectedTab = tab
                        }
                    }
                    val tabScrollState = rememberScrollState()
                    val tabAccent = MaterialTheme.colorScheme.primary
                    val tabOnAccent = MaterialTheme.colorScheme.onPrimary
                    val tabIdleBg = MaterialTheme.colorScheme.surfaceVariant
                    val tabIdleFg = MaterialTheme.colorScheme.onSurfaceVariant
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(tabScrollState)
                            .padding(horizontal = 16.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        visibleTabs.forEachIndexed { tabIdx, tab ->
                            val isSelected = pagerState.currentPage == tabIdx
                            val pageOffset = ((pagerState.currentPage - tabIdx) + pagerState.currentPageOffsetFraction)
                                .let { kotlin.math.abs(it).coerceIn(0f, 1f) }
                            val activeFraction = 1f - pageOffset
                            val pillCorner = (prefs.skin.cornerRadiusDp * 0.85f).coerceIn(6f, 22f).dp
                            val bg by animateColorAsState(
                                targetValue = androidx.compose.ui.graphics.lerp(tabIdleBg, tabAccent, activeFraction),
                                animationSpec = spring(
                                    dampingRatio = Spring.DampingRatioNoBouncy,
                                    stiffness = Spring.StiffnessMedium
                                ),
                                label = "tabPillBg"
                            )
                            val fg by animateColorAsState(
                                targetValue = androidx.compose.ui.graphics.lerp(tabIdleFg, tabOnAccent, activeFraction),
                                animationSpec = spring(
                                    dampingRatio = Spring.DampingRatioNoBouncy,
                                    stiffness = Spring.StiffnessMedium
                                ),
                                label = "tabPillFg"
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
                                        onClick = {
                                            selectedTab = tab
                                            uiScope.launch {
                                                pagerState.animateScrollToPage(
                                                    page = tabIdx,
                                                    animationSpec = com.example.ui.components.OneUiSprings.Sheet
                                                )
                                            }
                                        }
                                    )
                                    .testTag("tab_${tab.name.lowercase()}")
                            ) {
                                Text(
                                    text = tab.label,
                                    style = MaterialTheme.typography.labelLarge.copy(
                                        fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium
                                    ),
                                    color = fg,
                                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)
                                )
                            }
                        }
                    }

                    if (isScanning && visibleTracks.isEmpty()) {
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                                Spacer(modifier = Modifier.height(12.dp))
                                Text("Scanning device audio…", color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    } else {
                        HorizontalPager(
                            state = pagerState,
                            beyondViewportPageCount = 1,
                            key = { idx -> visibleTabs.getOrNull(idx)?.name ?: idx.toString() },
                            modifier = Modifier.weight(1f).fillMaxWidth()
                        ) { pageIdx ->
                            when (visibleTabs.getOrNull(pageIdx) ?: LibraryTab.TRACKS) {
                                LibraryTab.FAVORITES -> FavoritesTabContent(
                                    tracks = favoriteTracks,
                                    currentTrackId = playback.currentTrack?.id,
                                    isPlaying = playback.isPlaying,
                                    bottomPadding = listBottomPadding,
                                    onPlayTracks = { list, idx, shuffle -> viewModel.playTracks(list, idx, shuffle) },
                                    onTrackMore = { trackForActions = it }
                                )
                                LibraryTab.PLAYLISTS -> PlaylistsTabContent(
                                    smartPlaylists = smartPlaylists,
                                    userPlaylists = userPlaylists,
                                    allTracksCount = { pl -> viewModel.resolveTracks(pl.trackIds).size },
                                    bottomPadding = listBottomPadding,
                                    onOpenPlaylist = { pl ->
                                        val plTracks = viewModel.resolveTracks(pl.trackIds)
                                        activeCollection = CollectionOverlay(
                                            title = pl.name,
                                            subtitle = "${plTracks.size} tracks",
                                            artworkUri = plTracks.firstNotNullOfOrNull { it.albumArtUri },
                                            tracks = plTracks
                                        )
                                    },
                                    onCreatePlaylist = { viewModel.createPlaylist(it) },
                                    onDeletePlaylist = { viewModel.deletePlaylist(it) }
                                )
                                LibraryTab.TRACKS -> TracksTabContent(
                                    tracks = visibleTracks,
                                    currentTrackId = playback.currentTrack?.id,
                                    isPlaying = playback.isPlaying,
                                    sortOption = prefs.trackSortOption,
                                    sortAscending = prefs.trackSortAscending,
                                    bottomPadding = listBottomPadding,
                                    onChangeSort = { opt, asc -> viewModel.setTrackSort(opt, asc) },
                                    onPlayTracks = { list, idx, shuffle -> viewModel.playTracks(list, idx, shuffle) },
                                    onTrackMore = { trackForActions = it },
                                    onRescan = { viewModel.scanLibrary() }
                                )
                                LibraryTab.ALBUMS -> AlbumsTabContent(
                                    albums = albums,
                                    bottomPadding = listBottomPadding,
                                    onSetGridColumns = { cols -> viewModel.updateSkin { it.copy(gridColumns = cols) } },
                                    onOpenAlbum = { album ->
                                        activeCollection = CollectionOverlay(
                                            title = album.title,
                                            subtitle = "${album.artist} · ${album.tracks.size} tracks",
                                            artworkUri = album.albumArtUri,
                                            tracks = album.tracks
                                        )
                                    }
                                )
                                LibraryTab.ARTISTS -> ArtistsTabContent(
                                    artists = artists,
                                    bottomPadding = listBottomPadding,
                                    onOpenArtist = { artist ->
                                        activeCollection = CollectionOverlay(
                                            title = artist.name,
                                            subtitle = "${artist.albumCount} albums · ${artist.trackCount} tracks",
                                            artworkUri = artist.albumArtUri,
                                            tracks = artist.tracks
                                        )
                                    }
                                )
                                LibraryTab.GENRES -> GenresTabContent(
                                    genres = genres,
                                    bottomPadding = listBottomPadding,
                                    onOpenGenre = { genre ->
                                        activeCollection = CollectionOverlay(
                                            title = genre.name,
                                            subtitle = "${genre.tracks.size} tracks",
                                            artworkUri = genre.tracks.firstNotNullOfOrNull { it.albumArtUri },
                                            tracks = genre.tracks
                                        )
                                    }
                                )
                                LibraryTab.FOLDERS -> FoldersTabContent(
                                    folders = folders,
                                    bottomPadding = listBottomPadding,
                                    onOpenFolder = { folder ->
                                        activeCollection = CollectionOverlay(
                                            title = folder.name,
                                            subtitle = folder.path,
                                            artworkUri = folder.tracks.firstNotNullOfOrNull { it.albumArtUri },
                                            tracks = folder.tracks
                                        )
                                    },
                                    onToggleHideFolder = { viewModel.toggleFolderHidden(it) }
                                )
                                LibraryTab.COMPOSERS -> ArtistsTabContent(
                                    artists = artists,
                                    bottomPadding = listBottomPadding,
                                    onOpenArtist = { artist ->
                                        activeCollection = CollectionOverlay(
                                            title = artist.name,
                                            subtitle = "${artist.albumCount} albums · ${artist.trackCount} tracks",
                                            artworkUri = artist.albumArtUri,
                                            tracks = artist.tracks
                                        )
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }

        // Sub-Screen Overlays
        AnimatedVisibility(
            visible = activeCollection != null,
            enter = fadeIn(com.example.ui.components.OneUiSprings.Sheet),
            exit = fadeOut(com.example.ui.components.OneUiSprings.Sheet)
        ) {
            activeCollection?.let { col ->
                CollectionDetailScreen(
                    title = col.title,
                    subtitle = col.subtitle,
                    artworkUri = col.artworkUri,
                    tracks = col.tracks,
                    currentTrackId = playback.currentTrack?.id,
                    isPlaying = playback.isPlaying,
                    onBack = { activeCollection = null },
                    onPlayTracks = { list, idx, shuffle -> viewModel.playTracks(list, idx, shuffle) },
                    onTrackMore = { trackForActions = it }
                )
            }
        }

        AnimatedVisibility(
            visible = showSearch,
            enter = fadeIn(com.example.ui.components.OneUiSprings.Sheet),
            exit = fadeOut(com.example.ui.components.OneUiSprings.Sheet)
        ) {
            SearchScreen(
                tracks = visibleTracks,
                albums = albums,
                artists = artists,
                playlists = smartPlaylists + userPlaylists,
                searchHistory = searchHistory,
                currentTrackId = playback.currentTrack?.id,
                isPlaying = playback.isPlaying,
                onBack = { showSearch = false },
                onSaveQuery = { viewModel.saveSearchQuery(it) },
                onDeleteQuery = { viewModel.deleteSearchQuery(it) },
                onClearHistory = { viewModel.clearSearchHistory() },
                onPlayTracks = { list, idx -> viewModel.playTracks(list, idx, false) },
                onTrackMore = { trackForActions = it },
                onOpenAlbum = { album ->
                    showSearch = false
                    activeCollection = CollectionOverlay(album.title, album.artist, album.albumArtUri, album.tracks)
                },
                onOpenArtist = { artist ->
                    showSearch = false
                    activeCollection = CollectionOverlay(artist.name, "${artist.trackCount} tracks", artist.albumArtUri, artist.tracks)
                },
                onOpenPlaylist = { pl ->
                    showSearch = false
                    val plTracks = viewModel.resolveTracks(pl.trackIds)
                    activeCollection = CollectionOverlay(pl.name, "${plTracks.size} tracks", plTracks.firstNotNullOfOrNull { it.albumArtUri }, plTracks)
                }
            )
        }

        AnimatedVisibility(
            visible = showSettings,
            enter = fadeIn(com.example.ui.components.OneUiSprings.Sheet),
            exit = fadeOut(com.example.ui.components.OneUiSprings.Sheet)
        ) {
            SettingsAndLabsScreen(
                prefs = prefs,
                stats = monthlyStats,
                safFolders = safFolders,
                skinSlots = skinSlots,
                cueTrackCount = cueTracks.size,
                userPlaylists = userPlaylists,
                artworkDownloadState = artworkDownloadState,
                hardwareRamInfo = viewModel.hardwareRamInfo,
                loadDiagnostics = viewModel::captureDiagnosticsSnapshot,
                onBack = { showSettings = false },
                onOpenEqualizer = { showEqualizerSheet = true },
                onOpenDrivingMode = { showDrivingMode = true },
                onRescanLibrary = { viewModel.scanLibrary(forceFullRescan = false) },
                onFullRescan = { viewModel.scanLibrary(forceFullRescan = true) },
                onClearCaches = viewModel::clearAppCaches,
                onResetDsp = viewModel::resetDspDefaults,
                onSetRamProfile = { tier -> viewModel.setRamProfile(tier, markSetupComplete = true) },
                onSetLightweightMode = viewModel::setLightweightMode,
                onAddSafFolder = viewModel::addSafFolder,
                onRemoveSafFolder = viewModel::removeSafFolder,
                onSetThemeMode = viewModel::setThemeMode,
                onSetAccentOption = viewModel::setAccentOption,
                onSetNpBgStyle = viewModel::setNowPlayingBgStyle,
                onSetTabOrder = viewModel::setTabOrder,
                onUpdateSkin = viewModel::updateSkin,
                onUpdateGestures = viewModel::updateGestures,
                onPickGalleryBg = viewModel::setCustomGalleryBackground,
                onClearGalleryBg = viewModel::clearCustomGalleryBg,
                onSaveSkinSlot = viewModel::saveSkinSlot,
                onApplySkinSlot = viewModel::applySkinSlot,
                onDeleteSkinSlot = viewModel::deleteSkinSlot,
                onStartArtworkDownload = viewModel::runAutoArtworkDownload,
                onCancelArtworkDownload = viewModel::cancelAutoArtworkDownload,
                onClearArtworkCache = viewModel::clearFetchedArtworkCache,
                onImportCue = viewModel::importCueFile,
                onClearCues = viewModel::clearCueSheets,
                onImportPlaylist = viewModel::importPlaylistFile,
                onExportPlaylist = viewModel::exportPlaylistFile,
                onSetIgnoreShortClips = viewModel::setIgnoreShortClips,
                onSetAutoPauseOnDisconnect = viewModel::setAutoPauseOnDisconnect,
                onSetAutoResumeOnReconnect = viewModel::setAutoResumeOnReconnect,
                onSetShakeToSkip = viewModel::setShakeToSkip,
                onSetHeadsetActions = viewModel::setHeadsetActions,
                onSetDrivingMode = viewModel::setDrivingMode,
                onUpdateDsp = viewModel::updateDsp,
                onSetSkipSilence = viewModel::setSkipSilence,
                onSetSmartVolume = viewModel::setSmartVolume,
                onExportBackup = viewModel::exportBackup,
                onImportBackup = viewModel::importBackup,
                onOpenWrapped = { showWrapped = true },
                usbDacStatus = usbDacStatus,
                onUpdateStudio = viewModel::updateStudio,
                onOpenStandMode = { showStandMode = true },
                onOpenLibraryTools = { tabIdx ->
                    libraryToolsInitialTab = tabIdx
                    showLibraryTools = true
                },
                onOpenRituals = { showRitualsSheet = true },
                settingsHistory = settingsHistory,
                onUndoLastSettingChange = viewModel::undoLastSettingChange
            )
        }

        // Offline Music Wrapped & Listening Insights Overlay (launched from Settings)
        AnimatedVisibility(
            visible = showWrapped,
            enter = fadeIn(com.example.ui.components.OneUiSprings.Sheet),
            exit = fadeOut(com.example.ui.components.OneUiSprings.Sheet)
        ) {
            MusicWrappedScreen(
                prefs = prefs,
                period = wrappedPeriod,
                summary = wrappedSummary,
                isLoading = wrappedLoading,
                availableYears = availableWrappedYears,
                hiddenFolders = hiddenFolderPaths,
                albumAccent = playback.paletteColors?.vibrant,
                onBack = { showWrapped = false },
                onSelectPeriod = viewModel::setWrappedPeriod,
                onUpdateWrapped = viewModel::updateWrapped,
                onResetPeriod = viewModel::resetWrappedPeriod,
                onRefresh = { viewModel.refreshWrappedSummary() },
                onNotify = viewModel::emitToast
            )
        }

        // Persistent Mini Player docked above system navigation bar
        val miniVisible = playback.currentTrack != null && !showNowPlaying && !showSettings && !showWrapped && !showDrivingMode
        AnimatedVisibility(
            visible = miniVisible,
            enter = slideInVertically(spring(stiffness = Spring.StiffnessMediumLow, dampingRatio = Spring.DampingRatioNoBouncy)) { it } + fadeIn(),
            exit = slideOutVertically(spring(stiffness = Spring.StiffnessMediumLow, dampingRatio = Spring.DampingRatioNoBouncy)) { it } + fadeOut(),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .windowInsetsPadding(WindowInsets.navigationBars)
        ) {
            playback.currentTrack?.let { track ->
                MiniPlayerBar(
                    track = track,
                    isPlaying = playback.isPlaying,
                    positionMsFlow = viewModel.playbackPositionMs,
                    durationMs = playback.durationMs,
                    gestures = prefs.gestures,
                    onTap = { showNowPlaying = true },
                    onPlayPause = { viewModel.togglePlayPause() },
                    onNext = { viewModel.skipNext() },
                    onPrevious = { viewModel.skipPrevious() },
                    onToggleFavorite = { viewModel.toggleFavorite(track) },
                    onExecuteGesture = ::executeGestureAction
                )
            }
        }

        // Dimmed scrim behind Now Playing sheet transition (GPU alpha only)
        AnimatedVisibility(
            visible = showNowPlaying && playback.currentTrack != null,
            enter = fadeIn(com.example.ui.components.OneUiSprings.Sheet),
            exit = fadeOut(com.example.ui.components.OneUiSprings.Sheet)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.42f))
            )
        }

        // Full Now Playing Overlay (isolated visualizerLevels collection prevents library recompositions)
        AnimatedVisibility(
            visible = showNowPlaying && playback.currentTrack != null,
            enter = slideInVertically(com.example.ui.components.OneUiSprings.SheetOffset) { it / 2 } + fadeIn(com.example.ui.components.OneUiSprings.Sheet),
            exit = slideOutVertically(com.example.ui.components.OneUiSprings.SheetOffset) { it / 2 } + fadeOut(com.example.ui.components.OneUiSprings.Sheet)
        ) {
            val visualizerLevels by viewModel.visualizerLevels.collectAsStateWithLifecycle()
            NowPlayingScreen(
                playback = playback,
                positionMsFlow = viewModel.playbackPositionMs,
                prefs = prefs,
                visualizerLevels = visualizerLevels,
                onBack = { showNowPlaying = false },
                onPlayPause = viewModel::togglePlayPause,
                onNext = viewModel::skipNext,
                onPrevious = viewModel::skipPrevious,
                onSeek = viewModel::seekTo,
                onToggleShuffle = viewModel::toggleShuffle,
                onCycleRepeat = viewModel::cycleRepeatMode,
                onToggleFavorite = { playback.currentTrack?.let(viewModel::toggleFavorite) },
                onAddToPlaylist = { trackForPlaylist = playback.currentTrack },
                onOpenQueue = { showQueueSheet = true },
                onOpenEqualizer = { showEqualizerSheet = true },
                onOpenDetails = { trackForDetails = playback.currentTrack },
                onOpenDrivingMode = { showDrivingMode = true },
                onChangeArtStyle = { style -> viewModel.updateSkin { it.copy(albumArtStyle = style) } },
                onChangeLyricsOffset = { offset -> viewModel.updateSkin { it.copy(lyricsOffsetMs = offset) } },
                onExecuteGesture = ::executeGestureAction,
                beatPulseSeq = viewModel.beatPulseSeq
            )
        }

        // Ambient Desk Clock Stand Mode Overlay
        AnimatedVisibility(
            visible = showStandMode,
            enter = fadeIn(),
            exit = fadeOut()
        ) {
            DeskClockStandScreen(
                playback = playback,
                pixelShiftEnabled = prefs.studio.oledPixelShiftGuardEnabled,
                onPlayPause = viewModel::togglePlayPause,
                onPrevious = viewModel::skipPrevious,
                onNext = viewModel::skipNext,
                onClose = { showStandMode = false }
            )
        }

        // Driving Mode Overlay
        AnimatedVisibility(
            visible = showDrivingMode,
            enter = fadeIn(),
            exit = fadeOut()
        ) {
            DrivingModeScreen(
                playback = playback,
                onClose = { showDrivingMode = false },
                onPlayPause = viewModel::togglePlayPause,
                onPrevious = viewModel::skipPrevious,
                onNext = viewModel::skipNext,
                onToggleFavorite = { playback.currentTrack?.let(viewModel::toggleFavorite) }
            )
        }

        // Modal Sheets
        if (showQueueSheet) {
            QueueBottomSheet(
                queue = playback.queue,
                currentIndex = playback.currentIndex,
                onDismiss = { showQueueSheet = false },
                onSelectIndex = viewModel::skipToQueueIndex,
                onMoveItem = viewModel::moveQueueItem,
                onRemoveItem = viewModel::removeQueueItem
            )
        }

        if (showRitualsSheet) {
            val currentPosLive by viewModel.playbackPositionMs.collectAsStateWithLifecycle()
            val pomodoroRemainingSec by viewModel.pomodoroRemainingSec.collectAsStateWithLifecycle()
            val mins = pomodoroRemainingSec / 60
            val secs = pomodoroRemainingSec % 60
            RitualsAndLoopSheet(
                currentTrack = playback.currentTrack,
                currentPositionMs = currentPosLive,
                loopStartMs = loopStartMs,
                loopEndMs = loopEndMs,
                bookmarks = activeBookmarks,
                currentHalfStars = playback.currentTrack?.let { allRatings[it.id] } ?: 0,
                pomodoroActive = pomodoroActive,
                pomodoroRemainingLabel = String.format("%02d:%02d", mins, secs),
                alarmEnabled = prefs.studio.alarmEnabled,
                alarmHour = prefs.studio.alarmHour,
                alarmMinute = prefs.studio.alarmMinute,
                onSetLoopA = viewModel::setLoopA,
                onSetLoopB = viewModel::setLoopB,
                onClearLoop = viewModel::clearLoop,
                onAddBookmark = viewModel::addBookmark,
                onDeleteBookmark = viewModel::deleteBookmark,
                onSeek = viewModel::seekTo,
                onSetRating = { stars -> playback.currentTrack?.let { viewModel.setTrackRating(it.id, stars) } },
                onStartMoodRadio = { mood -> viewModel.startMoodRadio(mood); showRitualsSheet = false },
                onTogglePomodoro = viewModel::togglePomodoroTimer,
                onSetAlarm = viewModel::setMusicAlarm,
                onUndoQueue = viewModel::undoLastQueueChange,
                onDismiss = { showRitualsSheet = false }
            )
        }

        if (showLibraryTools) {
            LibraryToolsSheet(
                tracks = visibleTracks,
                smartRules = smartRules,
                trashBin = trashBin,
                initialTab = libraryToolsInitialTab,
                onSaveSmartRules = viewModel::saveSmartRules,
                onSaveTrackOverride = viewModel::saveTrackOverride,
                onMoveToTrash = viewModel::moveTrackToTrash,
                onRestoreFromTrash = viewModel::restoreTrackFromTrash,
                onEmptyTrash = viewModel::emptyTrashBin,
                onNotify = viewModel::emitToast,
                onDismiss = { showLibraryTools = false }
            )
        }

        if (showEqualizerSheet) {
            EqualizerAndAudioSheet(
                dsp = prefs.dsp,
                skipSilence = prefs.skipSilence,
                smartVolume = prefs.smartVolume,
                signalPath = playback.signalPath,
                currentTrack = playback.currentTrack,
                allPresets = allEqPresets,
                autoRules = eqAutoRules,
                sleepTimerActive = playback.sleepTimerActive,
                sleepTimerLabel = playback.sleepTimerLabel,
                onUpdateDsp = viewModel::updateDsp,
                onApplyPreset = viewModel::applyPreset,
                onSavePreset = viewModel::saveCustomEqPreset,
                onAssignAutoRule = viewModel::assignAutoEqRule,
                onDeleteAutoRule = viewModel::deleteAutoEqRule,
                onSetSkipSilence = viewModel::setSkipSilence,
                onSetSmartVolume = viewModel::setSmartVolume,
                onSetSleepTimer = viewModel::setSleepTimer,
                onCancelSleepTimer = viewModel::cancelSleepTimer,
                onImportAutoEq = viewModel::importAutoEqFile,
                onDismiss = { showEqualizerSheet = false },
                loadDspTelemetry = viewModel::getDspTelemetry
            )
        }

        trackForActions?.let { track ->
            TrackActionsSheet(
                track = track,
                onDismiss = { trackForActions = null },
                onToggleFavorite = { viewModel.toggleFavorite(track) },
                onAddToPlaylist = { trackForPlaylist = track },
                onOpenDetails = { trackForDetails = track },
                onNotify = { msg ->
                    uiScope.launch { snackbarHostState.showSnackbar(msg) }
                }
            )
        }

        trackForPlaylist?.let { track ->
            AddToPlaylistSheet(
                track = track,
                playlists = userPlaylists,
                onDismiss = { trackForPlaylist = null },
                onSelectPlaylist = { plId -> viewModel.addTrackToPlaylist(plId, track.id) },
                onCreateNew = { name -> viewModel.createPlaylist(name, listOf(track.id)) }
            )
        }

        trackForDetails?.let { track ->
            TrackInfoAndTagDialog(
                track = track,
                loadDetails = viewModel::loadTrackTechnicalInfo,
                onSaveTags = { title, artist, album, genre ->
                    viewModel.saveTrackOverride(track, title, artist, album, genre)
                },
                onDismiss = { trackForDetails = null }
            )
        }

        // Subtle warm sunset color-temperature overlay (non-blocking, off by default)
        val sunsetAlpha = rememberSunsetShiftAlpha(prefs.studio.sunsetColorTempShiftEnabled)
        if (sunsetAlpha > 0f) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color(0xFFFF9800).copy(alpha = sunsetAlpha))
            )
        }
    }
}
