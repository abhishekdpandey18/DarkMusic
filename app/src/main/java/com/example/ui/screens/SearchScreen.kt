package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.PlaylistPlay
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.InputChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import kotlinx.coroutines.delay
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.domain.model.AlbumGroup
import com.example.domain.model.ArtistGroup
import com.example.domain.model.Track
import com.example.domain.model.UserPlaylist
import com.example.ui.components.TrackRowItem

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SearchScreen(
    tracks: List<Track>,
    albums: List<AlbumGroup>,
    artists: List<ArtistGroup>,
    playlists: List<UserPlaylist>,
    searchHistory: List<String>,
    currentTrackId: Long?,
    isPlaying: Boolean,
    onBack: () -> Unit,
    onSaveQuery: (String) -> Unit,
    onDeleteQuery: (String) -> Unit,
    onClearHistory: () -> Unit,
    onPlayTracks: (List<Track>, Int) -> Unit,
    onTrackMore: (Track) -> Unit,
    onOpenAlbum: (AlbumGroup) -> Unit,
    onOpenArtist: (ArtistGroup) -> Unit,
    onOpenPlaylist: (UserPlaylist) -> Unit
) {
    BackHandler { onBack() }
    var query by remember { mutableStateOf("") }
    var debouncedQuery by remember { mutableStateOf("") }
    LaunchedEffect(query) {
        if (query.isBlank()) {
            debouncedQuery = ""
        } else {
            delay(250L)
            debouncedQuery = query
        }
    }
    val trimmed = debouncedQuery.trim().lowercase()

    val matchedTracks = remember(trimmed, tracks) {
        if (trimmed.isEmpty()) emptyList()
        else tracks.filter {
            it.title.lowercase().contains(trimmed) ||
                it.artist.lowercase().contains(trimmed) ||
                it.album.lowercase().contains(trimmed)
        }
    }
    val matchedAlbums = remember(trimmed, albums) {
        if (trimmed.isEmpty()) emptyList()
        else albums.filter { it.title.lowercase().contains(trimmed) || it.artist.lowercase().contains(trimmed) }
    }
    val matchedArtists = remember(trimmed, artists) {
        if (trimmed.isEmpty()) emptyList()
        else artists.filter { it.name.lowercase().contains(trimmed) }
    }
    val matchedPlaylists = remember(trimmed, playlists) {
        if (trimmed.isEmpty()) emptyList()
        else playlists.filter { it.name.lowercase().contains(trimmed) }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack, modifier = Modifier.testTag("search_back_button")) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = stringResource(R.string.action_back))
            }
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Text("Search tracks, albums, artists, playlists") },
                singleLine = true,
                shape = RoundedCornerShape(24.dp),
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                trailingIcon = {
                    if (query.isNotEmpty()) {
                        IconButton(onClick = { query = "" }) {
                            Icon(Icons.Rounded.Close, contentDescription = "Clear search")
                        }
                    }
                },
                modifier = Modifier
                    .weight(1f)
                    .padding(end = 8.dp)
                    .testTag("search_input")
            )
        }

        if (trimmed.isEmpty()) {
            Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            Icons.Rounded.History,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Recent Searches", style = MaterialTheme.typography.titleSmall)
                    }
                    if (searchHistory.isNotEmpty()) {
                        TextButton(onClick = onClearHistory) { Text("Clear all") }
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
                if (searchHistory.isEmpty()) {
                    Text(
                        "Type to search across your entire local library.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        searchHistory.forEach { item ->
                            InputChip(
                                selected = false,
                                onClick = { query = item },
                                label = { Text(item) },
                                trailingIcon = {
                                    IconButton(
                                        onClick = { onDeleteQuery(item) }
                                    ) {
                                        Icon(Icons.Rounded.Close, contentDescription = "Remove", modifier = Modifier.size(16.dp))
                                    }
                                }
                            )
                        }
                    }
                }
            }
        } else {
            val totalMatches = matchedTracks.size + matchedAlbums.size + matchedArtists.size + matchedPlaylists.size
            if (totalMatches == 0) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(40.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text("No results for \"$query\"", style = MaterialTheme.typography.titleMedium)
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        "Try searching by another title, artist, album, or playlist name.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(bottom = 100.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    if (matchedArtists.isNotEmpty()) {
                        item(contentType = "section_header") { SearchSectionTitle("Artists (${matchedArtists.size})") }
                        itemsIndexed(matchedArtists, key = { _, a -> "ar_${a.name}" }, contentType = { _, _ -> "artist" }) { _, artist ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        onSaveQuery(query)
                                        onOpenArtist(artist)
                                    }
                                    .padding(horizontal = 20.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Rounded.Person, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                Spacer(modifier = Modifier.width(12.dp))
                                Text(artist.name, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                    }
                    if (matchedAlbums.isNotEmpty()) {
                        item(contentType = "section_header") { SearchSectionTitle("Albums (${matchedAlbums.size})") }
                        itemsIndexed(matchedAlbums, key = { _, a -> "al_${a.id}_${a.title}" }, contentType = { _, _ -> "album" }) { _, album ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        onSaveQuery(query)
                                        onOpenAlbum(album)
                                    }
                                    .padding(horizontal = 20.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Rounded.Album, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                Spacer(modifier = Modifier.width(12.dp))
                                Column {
                                    Text(album.title, style = MaterialTheme.typography.titleMedium)
                                    Text(album.artist, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }
                    }
                    if (matchedPlaylists.isNotEmpty()) {
                        item(contentType = "section_header") { SearchSectionTitle("Playlists (${matchedPlaylists.size})") }
                        itemsIndexed(matchedPlaylists, key = { _, p -> "pl_${p.id}" }, contentType = { _, _ -> "playlist" }) { _, pl ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        onSaveQuery(query)
                                        onOpenPlaylist(pl)
                                    }
                                    .padding(horizontal = 20.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.AutoMirrored.Rounded.PlaylistPlay, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                Spacer(modifier = Modifier.width(12.dp))
                                Text(pl.name, style = MaterialTheme.typography.titleMedium)
                            }
                        }
                    }
                    if (matchedTracks.isNotEmpty()) {
                        item(contentType = "section_header") { SearchSectionTitle("Tracks (${matchedTracks.size})") }
                        itemsIndexed(matchedTracks, key = { _, t -> "tr_${t.id}" }, contentType = { _, _ -> "track" }) { idx, track ->
                            TrackRowItem(
                                track = track,
                                isCurrent = track.id == currentTrackId,
                                isPlaying = isPlaying && track.id == currentTrackId,
                                onClick = {
                                    onSaveQuery(query)
                                    onPlayTracks(matchedTracks, idx)
                                },
                                onMoreClick = { onTrackMore(track) }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SearchSectionTitle(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp)
    )
}
