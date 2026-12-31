package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.PlaylistPlay
import androidx.compose.material.icons.automirrored.rounded.Sort
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.FolderOff
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.model.AlbumGroup
import com.example.domain.model.ArtistGroup
import com.example.domain.model.FolderGroup
import com.example.domain.model.GenreGroup
import com.example.domain.model.Track
import com.example.domain.model.TrackSortOption
import com.example.domain.model.UserPlaylist
import com.example.ui.components.AlbumArtImage
import com.example.ui.components.CreatePlaylistDialog
import com.example.ui.components.EmptyLibraryState
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.SmallFloatingActionButton
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import com.example.ui.components.TrackRowItem
import com.example.ui.components.oneUiPressScale
import kotlinx.coroutines.launch

@Composable
fun TracksTabContent(
    tracks: List<Track>,
    currentTrackId: Long?,
    isPlaying: Boolean,
    sortOption: TrackSortOption,
    sortAscending: Boolean,
    bottomPadding: PaddingValues,
    onChangeSort: (TrackSortOption, Boolean) -> Unit,
    onPlayTracks: (List<Track>, Int, Boolean) -> Unit,
    onTrackMore: (Track) -> Unit,
    onRescan: () -> Unit
) {
    if (tracks.isEmpty()) {
        EmptyLibraryState(
            title = "No Music Found",
            subtitle = "Add MP3, FLAC, WAV, AAC, M4A, or OGG files to your device, or check Hidden Folders.",
            onRescan = onRescan
        )
        return
    }

    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()
    var sortMenuExpanded by remember { mutableStateOf(false) }
    var activeLetter by remember { mutableStateOf<String?>(null) }

    val alphabet = remember { ('A'..'Z').map { it.toString() } + "#" }
    val letterIndexMap = remember(tracks) {
        buildMap<String, Int> {
            tracks.forEachIndexed { idx, track ->
                val l = track.sortLetter
                if (!containsKey(l)) put(l, idx + 1) // +1 for action header row
            }
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            state = listState,
            contentPadding = bottomPadding,
            modifier = Modifier
                .fillMaxSize()
                .padding(end = if (tracks.size >= 15) 18.dp else 0.dp)
        ) {
            item(key = "tracks_header", contentType = "tracks_header") {
                val shuffleInteraction = remember { MutableInteractionSource() }
                val playAllInteraction = remember { MutableInteractionSource() }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    FilledTonalButton(
                        onClick = { onPlayTracks(tracks, 0, true) },
                        shape = RoundedCornerShape(24.dp),
                        interactionSource = shuffleInteraction,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .oneUiPressScale(shuffleInteraction, 0.97f)
                            .testTag("tracks_shuffle_play_button")
                    ) {
                        Icon(Icons.Rounded.Shuffle, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Shuffle Play", maxLines = 1)
                    }
                    FilledTonalButton(
                        onClick = { onPlayTracks(tracks, 0, false) },
                        shape = RoundedCornerShape(24.dp),
                        interactionSource = playAllInteraction,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .oneUiPressScale(playAllInteraction, 0.97f)
                            .testTag("tracks_play_all_button")
                    ) {
                        Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(20.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Play All", maxLines = 1)
                    }
                    Box {
                        IconButton(
                            onClick = { sortMenuExpanded = true },
                            modifier = Modifier.testTag("tracks_sort_button")
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.Sort, contentDescription = "Sort tracks")
                        }
                        DropdownMenu(
                            expanded = sortMenuExpanded,
                            onDismissRequest = { sortMenuExpanded = false },
                            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
                        ) {
                            TrackSortOption.entries.forEach { option ->
                                val selected = option == sortOption
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            text = option.label + if (selected) {
                                                if (sortAscending) " ↑" else " ↓"
                                            } else "",
                                            color = if (selected) MaterialTheme.colorScheme.primary
                                            else MaterialTheme.colorScheme.onSurface
                                        )
                                    },
                                    onClick = {
                                        val nextAsc = if (selected) !sortAscending else (option == TrackSortOption.NAME || option == TrackSortOption.ARTIST)
                                        onChangeSort(option, nextAsc)
                                        sortMenuExpanded = false
                                    }
                                )
                            }
                        }
                    }
                }
            }

            itemsIndexed(tracks, key = { _, t -> t.id }, contentType = { _, _ -> "track" }) { idx, track ->
                TrackRowItem(
                    track = track,
                    isCurrent = track.id == currentTrackId,
                    isPlaying = isPlaying && track.id == currentTrackId,
                    onClick = { onPlayTracks(tracks, idx, false) },
                    onMoreClick = { onTrackMore(track) }
                )
            }
        }

        // Right-edge Fast-Scroll Alphabet Rail (One UI signature, throttled per letter change)
        val haptics = LocalHapticFeedback.current
        if (tracks.size >= 15) {
            AlphabetFastScroller(
                alphabet = alphabet,
                onLetterSelected = { letter ->
                    if (activeLetter != letter) {
                        activeLetter = letter
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        val target = letterIndexMap[letter]
                        if (target != null) {
                            scope.launch { listState.scrollToItem(target) }
                        }
                    }
                },
                onDragEnd = { activeLetter = null },
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .padding(top = 56.dp, bottom = 104.dp, end = 2.dp)
            )
        }

        // Floating letter indicator while scrubbing
        activeLetter?.let { letter ->
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier
                    .align(Alignment.Center)
                    .size(64.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        text = letter,
                        style = MaterialTheme.typography.headlineLarge,
                        color = MaterialTheme.colorScheme.onPrimary
                    )
                }
            }
        }

        // Fast-Return pill when scrolled down deep
        val showJumpTop by remember { derivedStateOf { listState.firstVisibleItemIndex > 8 } }
        AnimatedVisibility(
            visible = showJumpTop,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 26.dp, bottom = bottomPadding.calculateBottomPadding() + 12.dp)
        ) {
            SmallFloatingActionButton(
                onClick = { scope.launch { listState.animateScrollToItem(0) } },
                containerColor = MaterialTheme.colorScheme.primaryContainer,
                contentColor = MaterialTheme.colorScheme.primary,
                shape = CircleShape
            ) {
                Icon(Icons.Rounded.ArrowUpward, contentDescription = "Back to top")
            }
        }
    }
}

@Composable
private fun AlphabetFastScroller(
    alphabet: List<String>,
    onLetterSelected: (String) -> Unit,
    onDragEnd: () -> Unit,
    modifier: Modifier = Modifier
) {
    var totalHeight by remember { mutableStateOf(1) }
    Column(
        modifier = modifier
            .width(22.dp)
            .fillMaxHeight()
            .onSizeChanged { totalHeight = it.height.coerceAtLeast(1) }
            .pointerInput(alphabet) {
                detectVerticalDragGestures(
                    onDragStart = { offset ->
                        val idx = ((offset.y / totalHeight) * alphabet.size).toInt()
                            .coerceIn(0, alphabet.lastIndex)
                        onLetterSelected(alphabet[idx])
                    },
                    onVerticalDrag = { change, _ ->
                        change.consume()
                        val idx = ((change.position.y / totalHeight) * alphabet.size).toInt()
                            .coerceIn(0, alphabet.lastIndex)
                        onLetterSelected(alphabet[idx])
                    },
                    onDragEnd = onDragEnd,
                    onDragCancel = onDragEnd
                )
            },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceEvenly
    ) {
        alphabet.forEach { ch ->
            Text(
                text = ch,
                fontSize = 9.sp,
                lineHeight = 10.sp,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
fun FavoritesTabContent(
    tracks: List<Track>,
    currentTrackId: Long?,
    isPlaying: Boolean,
    bottomPadding: PaddingValues,
    onPlayTracks: (List<Track>, Int, Boolean) -> Unit,
    onTrackMore: (Track) -> Unit
) {
    if (tracks.isEmpty()) {
        EmptyLibraryState(
            title = "No Favorites Yet",
            subtitle = "Tap the heart icon on any track to keep your favorites right here."
        )
        return
    }
    LazyColumn(contentPadding = bottomPadding, modifier = Modifier.fillMaxSize()) {
        item(key = "favorites_header", contentType = "favorites_header") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                FilledTonalButton(
                    onClick = { onPlayTracks(tracks, 0, true) },
                    shape = RoundedCornerShape(24.dp),
                    modifier = Modifier.weight(1f).height(48.dp)
                ) {
                    Icon(Icons.Rounded.Shuffle, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Shuffle Favorites")
                }
            }
        }
        itemsIndexed(tracks, key = { _, t -> t.id }, contentType = { _, _ -> "track" }) { idx, track ->
            TrackRowItem(
                track = track,
                isCurrent = track.id == currentTrackId,
                isPlaying = isPlaying && track.id == currentTrackId,
                onClick = { onPlayTracks(tracks, idx, false) },
                onMoreClick = { onTrackMore(track) }
            )
        }
    }
}

@Composable
fun PlaylistsTabContent(
    smartPlaylists: List<UserPlaylist>,
    userPlaylists: List<UserPlaylist>,
    allTracksCount: (UserPlaylist) -> Int,
    bottomPadding: PaddingValues,
    onOpenPlaylist: (UserPlaylist) -> Unit,
    onCreatePlaylist: (String) -> Unit,
    onDeletePlaylist: (Long) -> Unit
) {
    var showCreate by remember { mutableStateOf(false) }

    LazyColumn(
        contentPadding = bottomPadding,
        modifier = Modifier.fillMaxSize()
    ) {
        item(key = "smart_playlists_header", contentType = "section_header") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    "Smart Playlists",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                TextButton(
                    onClick = { showCreate = true },
                    modifier = Modifier.testTag("new_playlist_button")
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("New Playlist")
                }
            }
        }

        itemsIndexed(smartPlaylists, key = { _, p -> p.id }, contentType = { _, _ -> "playlist" }) { _, pl ->
            PlaylistCardRow(
                playlist = pl,
                trackCount = allTracksCount(pl),
                onClick = { onOpenPlaylist(pl) },
                onDelete = null
            )
        }

        item(key = "my_playlists_header", contentType = "section_header") {
            Text(
                "My Playlists",
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)
            )
        }

        if (userPlaylists.isEmpty()) {
            item(key = "empty_playlist_card", contentType = "empty_card") {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    shape = RoundedCornerShape(22.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                        .clickable { showCreate = true }
                ) {
                    Row(
                        modifier = Modifier.padding(20.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            Icons.Rounded.Add,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text("Create your first playlist", style = MaterialTheme.typography.titleMedium)
                            Text(
                                "Group your favorite local tracks into custom queues.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        } else {
            itemsIndexed(userPlaylists, key = { _, p -> p.id }, contentType = { _, _ -> "playlist" }) { _, pl ->
                PlaylistCardRow(
                    playlist = pl,
                    trackCount = allTracksCount(pl),
                    onClick = { onOpenPlaylist(pl) },
                    onDelete = { onDeletePlaylist(pl.id) }
                )
            }
        }
    }

    if (showCreate) {
        CreatePlaylistDialog(
            onDismiss = { showCreate = false },
            onCreate = { name ->
                onCreatePlaylist(name)
                showCreate = false
            }
        )
    }
}

@Composable
private fun PlaylistCardRow(
    playlist: UserPlaylist,
    trackCount: Int,
    onClick: () -> Unit,
    onDelete: (() -> Unit)?
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Surface(
            color = if (playlist.isSmart) MaterialTheme.colorScheme.primaryContainer
            else MaterialTheme.colorScheme.surfaceVariant,
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.size(54.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = if (playlist.isSmart) Icons.Rounded.AutoAwesome
                    else Icons.AutoMirrored.Rounded.PlaylistPlay,
                    contentDescription = null,
                    tint = if (playlist.isSmart) MaterialTheme.colorScheme.primary
                    else MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.size(26.dp)
                )
            }
        }
        Spacer(modifier = Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(playlist.name, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(
                "$trackCount tracks",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        if (onDelete != null) {
            IconButton(onClick = onDelete) {
                Icon(
                    Icons.Rounded.DeleteOutline,
                    contentDescription = "Delete playlist",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

@Composable
fun AlbumsTabContent(
    albums: List<AlbumGroup>,
    bottomPadding: PaddingValues,
    onSetGridColumns: (Int) -> Unit = {},
    onOpenAlbum: (AlbumGroup) -> Unit
) {
    val skin = com.example.ui.theme.LocalSkinConfig.current
    val adaptive = com.example.ui.components.LocalAdaptiveLayoutInfo.current
    val columns = maxOf(skin.gridColumns, adaptive.recommendedGridColumns).coerceIn(2, 5)
    val artCorner = (skin.cornerRadiusDp * 0.8f).coerceIn(6f, 24f).dp
    val gridState = rememberLazyGridState()
    val scope = rememberCoroutineScope()
    var pinchAccum by remember { mutableFloatStateOf(1f) }

    if (albums.isEmpty()) {
        EmptyLibraryState(
            title = "No Albums Found",
            subtitle = "Scanned albums will appear here in your library grid."
        )
        return
    }
    Box(
        modifier = Modifier
            .fillMaxSize()
            .pointerInput(columns) {
                detectTransformGestures { _, _, zoom, _ ->
                    if (kotlin.math.abs(zoom - 1f) > 0.04f) {
                        pinchAccum *= zoom
                        if (pinchAccum > 1.28f && columns > 2) {
                            onSetGridColumns(columns - 1)
                            pinchAccum = 1f
                        } else if (pinchAccum < 0.78f && columns < 4) {
                            onSetGridColumns(columns + 1)
                            pinchAccum = 1f
                        }
                    }
                }
            }
    ) {
        LazyVerticalGrid(
            state = gridState,
            columns = GridCells.Fixed(columns),
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = 8.dp,
                bottom = bottomPadding.calculateBottomPadding()
            ),
            horizontalArrangement = Arrangement.spacedBy(if (columns >= 3) 10.dp else 12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            items(albums, key = { "${it.id}_${it.title}" }, contentType = { "album" }) { album ->
                val meta = if (skin.showYearInList) album.compactMeta else album.simpleMeta
                val albumInteraction = remember { MutableInteractionSource() }

                Column(
                    modifier = Modifier
                        .oneUiPressScale(albumInteraction, 0.97f)
                        .clip(RoundedCornerShape(artCorner))
                        .clickable(
                            interactionSource = albumInteraction,
                            indication = androidx.compose.material3.ripple(),
                            onClick = { onOpenAlbum(album) }
                        )
                ) {
                    AlbumArtImage(
                        artUri = album.albumArtUri,
                        contentDescription = album.title,
                        cornerRadius = artCorner,
                        targetSizePx = 360,
                        preferRgb565 = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(1f)
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = album.title,
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(horizontal = 2.dp)
                    )
                    Text(
                        text = meta,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(horizontal = 2.dp)
                    )
                }
            }
        }
        val showJumpTop by remember { derivedStateOf { gridState.firstVisibleItemIndex > 6 } }
        AnimatedVisibility(
            visible = showJumpTop,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 18.dp, bottom = bottomPadding.calculateBottomPadding() + 12.dp)
        ) {
            SmallFloatingActionButton(
                onClick = { scope.launch { gridState.animateScrollToItem(0) } },
                containerColor = MaterialTheme.colorScheme.primaryContainer,
                contentColor = MaterialTheme.colorScheme.primary,
                shape = CircleShape
            ) {
                Icon(Icons.Rounded.ArrowUpward, contentDescription = "Back to top")
            }
        }
    }
}

@Composable
fun ArtistsTabContent(
    artists: List<ArtistGroup>,
    bottomPadding: PaddingValues,
    onOpenArtist: (ArtistGroup) -> Unit
) {
    if (artists.isEmpty()) {
        EmptyLibraryState(
            title = "No Artists Found",
            subtitle = "Your artists will appear here once audio files are scanned."
        )
        return
    }
    LazyColumn(contentPadding = bottomPadding, modifier = Modifier.fillMaxSize()) {
        itemsIndexed(artists, key = { _, a -> a.name }, contentType = { _, _ -> "artist" }) { _, artist ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onOpenArtist(artist) }
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (artist.albumArtUri != null) {
                    AlbumArtImage(
                        artUri = artist.albumArtUri,
                        contentDescription = artist.name,
                        cornerRadius = 28.dp,
                        targetSizePx = 144,
                        preferRgb565 = true,
                        modifier = Modifier.size(54.dp)
                    )
                } else {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier.size(54.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(Icons.Rounded.Person, contentDescription = null)
                        }
                    }
                }
                Spacer(modifier = Modifier.width(14.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(artist.name, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(
                        artist.subtitleLabel,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
fun GenresTabContent(
    genres: List<GenreGroup>,
    bottomPadding: PaddingValues,
    onOpenGenre: (GenreGroup) -> Unit
) {
    if (genres.isEmpty()) {
        EmptyLibraryState(
            title = "No Genres Found",
            subtitle = "Audio files grouped by genre tag will appear here."
        )
        return
    }
    LazyColumn(contentPadding = bottomPadding, modifier = Modifier.fillMaxSize()) {
        itemsIndexed(genres, key = { _, g -> g.name }, contentType = { _, _ -> "genre" }) { _, genre ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onOpenGenre(genre) }
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier.size(52.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            Icons.Rounded.LibraryMusic,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                }
                Spacer(modifier = Modifier.width(14.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(genre.name, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(
                        genre.trackCountLabel,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
fun FoldersTabContent(
    folders: List<FolderGroup>,
    bottomPadding: PaddingValues,
    onOpenFolder: (FolderGroup) -> Unit,
    onToggleHideFolder: (FolderGroup) -> Unit
) {
    val skin = com.example.ui.theme.LocalSkinConfig.current
    if (folders.isEmpty()) {
        EmptyLibraryState(
            title = "No Folders Found",
            subtitle = "Folders containing audio files appear here. Hide WhatsApp or recording folders anytime."
        )
        return
    }

    var currentParent by remember(skin.folderHierarchyMode) { mutableStateOf("") }
    val displayFolders = remember(folders, skin.folderHierarchyMode, currentParent) {
        if (!skin.folderHierarchyMode) {
            folders
        } else {
            val prefix = currentParent.trimEnd('/')
            val children = mutableListOf<FolderGroup>()
            val seenSubdirs = HashSet<String>()
            folders.forEach { f ->
                val norm = f.path.trimEnd('/')
                if (prefix.isEmpty()) {
                    val top = norm.trimStart('/').substringBefore('/').let { if (it.isBlank()) "/" else "/$it" }
                    if (norm.equals(top, ignoreCase = true)) {
                        children.add(f)
                    } else if (seenSubdirs.add(top)) {
                        val subTracks = folders.filter { it.path.startsWith(top) }.flatMap { it.tracks }
                        children.add(FolderGroup(path = top, name = top.substringAfterLast('/'), isHidden = false, tracks = subTracks))
                    }
                } else if (norm.startsWith("$prefix/")) {
                    val rest = norm.removePrefix("$prefix/")
                    val seg = rest.substringBefore('/')
                    val nextPath = "$prefix/$seg"
                    if (!rest.contains('/')) {
                        children.add(f)
                    } else if (seenSubdirs.add(nextPath)) {
                        val subTracks = folders.filter { it.path.startsWith(nextPath) }.flatMap { it.tracks }
                        children.add(FolderGroup(path = nextPath, name = seg, isHidden = false, tracks = subTracks))
                    }
                }
            }
            children.sortedBy { it.name.lowercase() }
        }
    }

    LazyColumn(contentPadding = bottomPadding, modifier = Modifier.fillMaxSize()) {
        if (skin.folderHierarchyMode && currentParent.isNotEmpty()) {
            item(key = "folder_up_nav", contentType = "folder_up_nav") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            currentParent = currentParent.trimEnd('/').substringBeforeLast('/', "")
                        }
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Parent folder", tint = com.example.ui.theme.LocalReadableAccent.current)
                    Spacer(modifier = Modifier.width(12.dp))
                    Text(
                        text = "..  (${currentParent})",
                        style = MaterialTheme.typography.titleSmall,
                        color = com.example.ui.theme.LocalReadableAccent.current,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
        itemsIndexed(displayFolders, key = { _, f -> f.path }, contentType = { _, _ -> "folder" }) { _, folder ->
            val isDirectLeaf = folders.any { it.path == folder.path }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .alpha(if (folder.isHidden) 0.55f else 1f)
                    .clickable {
                        if (skin.folderHierarchyMode && !isDirectLeaf) currentParent = folder.path
                        else onOpenFolder(folder)
                    }
                    .padding(start = 16.dp, end = 4.dp, top = 10.dp, bottom = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier.size(50.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = if (folder.isHidden) Icons.Rounded.FolderOff else Icons.Rounded.Folder,
                            contentDescription = null,
                            tint = if (folder.isHidden) MaterialTheme.colorScheme.onSurfaceVariant
                            else MaterialTheme.colorScheme.primary
                        )
                    }
                }
                Spacer(modifier = Modifier.width(14.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = folder.name + if (folder.isHidden) " (Hidden)" else "",
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = folder.subtitleLabel,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (isDirectLeaf) {
                    IconButton(
                        onClick = { onToggleHideFolder(folder) },
                        modifier = Modifier.testTag("toggle_hide_folder_${folder.name}")
                    ) {
                        Icon(
                            imageVector = if (folder.isHidden) Icons.Rounded.Visibility else Icons.Rounded.VisibilityOff,
                            contentDescription = if (folder.isHidden) "Unhide folder" else "Hide folder",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        }
    }
}
