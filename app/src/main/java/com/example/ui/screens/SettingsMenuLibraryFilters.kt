package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.domain.model.AppPreferences
import com.example.domain.model.ExtendedSortOption
import com.example.domain.model.SkinConfig
import com.example.domain.model.StudioConfig
import com.example.domain.model.SubtitleFormatOption
import com.example.domain.model.ThumbnailShape
import com.example.domain.model.TrackTapQueueRule

@Composable
internal fun SettingsMenuLibraryFiltersScreen(
    prefs: AppPreferences,
    highlightId: String?,
    listState: LazyListState,
    onBack: () -> Unit,
    onUpdateSkin: ((SkinConfig) -> SkinConfig) -> Unit,
    onUpdateStudio: ((StudioConfig) -> StudioConfig) -> Unit = {},
    onOpenLibraryTools: (Int) -> Unit = {},
    onOpenRituals: () -> Unit = {},
    onSetIgnoreShortClips: (Boolean, Int?) -> Unit,
    onResetSection: () -> Unit
) {
    val skin = prefs.skin
    val studio = prefs.studio
    val keys = listOf("m4_album_cols", "m4_thumb_shape", "m4_row_badges", "m4_min_duration", "m4_article_prefix", "m4_smart_queue", "m4_library_tools")
    LaunchedEffect(highlightId) {
        val mapped = when (highlightId) {
            "m4_artist_cols", "m4_genre_folder_cols" -> "m4_album_cols"
            "m4_list_density", "m4_subtitle_fmt" -> "m4_thumb_shape"
            "m4_min_size", "m4_folder_tree" -> "m4_min_duration"
            "m4_multi_artist" -> "m4_article_prefix"
            "m4_smart_rules", "m4_trash_bin" -> "m4_library_tools"
            else -> highlightId
        }
        val idx = keys.indexOf(mapped)
        if (idx >= 0) listState.animateScrollToItem(idx)
    }

    OneUiSubpageScaffold(
        menu = SettingsMenuId.LIBRARY_GRID,
        onBack = onBack,
        onResetSection = onResetSection,
        listState = listState
    ) {
        item(key = "m4_album_cols") {
            OneUiSectionHeader("Independent Grid Columns")
            Spacer(modifier = Modifier.height(4.dp))
            OneUiHighlightCard(highlighted = highlightId in listOf("m4_album_cols", "m4_artist_cols", "m4_genre_folder_cols")) {
                val opts = listOf(2, 3, 4)
                OneUiChipSelectorRow("Albums Columns", opts.map { "$it cols" }, opts.indexOf(skin.albumGridColumns).coerceAtLeast(0)) { i ->
                    onUpdateSkin { it.copy(albumGridColumns = opts[i], gridColumns = opts[i]) }
                }
                OneUiChipSelectorRow("Artists Columns", opts.map { "$it cols" }, opts.indexOf(skin.artistGridColumns).coerceAtLeast(0)) { i ->
                    onUpdateSkin { it.copy(artistGridColumns = opts[i]) }
                }
                OneUiChipSelectorRow("Genres Columns", opts.map { "$it cols" }, opts.indexOf(skin.genreGridColumns).coerceAtLeast(0)) { i ->
                    onUpdateSkin { it.copy(genreGridColumns = opts[i]) }
                }
                OneUiChipSelectorRow("Folders Columns", opts.map { "$it cols" }, opts.indexOf(skin.folderGridColumns).coerceAtLeast(0)) { i ->
                    onUpdateSkin { it.copy(folderGridColumns = opts[i]) }
                }
            }
        }

        item(key = "m4_thumb_shape") {
            OneUiSectionHeader("Rows & Thumbnails")
            Spacer(modifier = Modifier.height(4.dp))
            OneUiHighlightCard(highlighted = highlightId in listOf("m4_thumb_shape", "m4_list_density", "m4_subtitle_fmt")) {
                OneUiChipSelectorRow(
                    label = "Thumbnail Shape",
                    options = ThumbnailShape.entries.map { it.label },
                    selectedIndex = ThumbnailShape.entries.indexOf(skin.thumbnailShape),
                    onSelect = { i -> onUpdateSkin { it.copy(thumbnailShape = ThumbnailShape.entries[i]) } }
                )
                OneUiChipSelectorRow(
                    label = "Subtitle Format",
                    options = SubtitleFormatOption.entries.map { it.label },
                    selectedIndex = SubtitleFormatOption.entries.indexOf(skin.subtitleFormat),
                    onSelect = { i -> onUpdateSkin { it.copy(subtitleFormat = SubtitleFormatOption.entries[i]) } }
                )
            }
        }

        item(key = "m4_row_badges") {
            LibraryGridAndMetadataCard(skin = skin, onUpdateSkin = onUpdateSkin)
        }

        item(key = "m4_min_duration") {
            OneUiSectionHeader("Smart Filters")
            Spacer(modifier = Modifier.height(4.dp))
            OneUiHighlightCard(highlighted = highlightId in listOf("m4_min_duration", "m4_min_size", "m4_folder_tree")) {
                OneUiToggleRow(
                    title = "Ignore Short Audio Clips",
                    subtitle = "Hide ringtones & voice notes shorter than ${prefs.shortClipThresholdSeconds}s",
                    checked = prefs.ignoreShortClipsEnabled,
                    onCheckedChange = { onSetIgnoreShortClips(it, prefs.shortClipThresholdSeconds) }
                )
                if (prefs.ignoreShortClipsEnabled) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(15, 30, 60, 120).forEach { sec ->
                            FilterChip(
                                selected = prefs.shortClipThresholdSeconds == sec,
                                onClick = { onSetIgnoreShortClips(true, sec) },
                                label = { Text("< ${sec}s") }
                            )
                        }
                    }
                }
                OneUiSliderRow(
                    label = "Minimum File Size Filter",
                    valueText = if (skin.minFileSizeKb == 0) "Off" else "${skin.minFileSizeKb} KB",
                    value = skin.minFileSizeKb.toFloat(),
                    range = 0f..2048f,
                    onValueChange = { v -> onUpdateSkin { it.copy(minFileSizeKb = v.toInt()) } }
                )
                OneUiToggleRow(
                    title = "Hierarchical Folder Tree",
                    subtitle = "Browse nested music folders with parent directory navigation",
                    checked = skin.folderHierarchyMode,
                    onCheckedChange = { v -> onUpdateSkin { it.copy(folderHierarchyMode = v) } }
                )
                OneUiToggleRow(
                    title = "Hi-Res / Lossless Only Mode",
                    subtitle = "Highlight FLAC, WAV, ALAC & 24-bit tracks across the library",
                    checked = studio.hiResOnlyFilter,
                    onCheckedChange = { v -> onUpdateStudio { it.copy(hiResOnlyFilter = v) } }
                )
                OneUiToggleRow(
                    title = "Include Bundled Demo Tracks",
                    subtitle = "Keep 4 offline test tracks with synced karaoke lyrics ready",
                    checked = studio.showDemoTracks,
                    onCheckedChange = { v -> onUpdateStudio { it.copy(showDemoTracks = v) } }
                )
            }
        }

        item(key = "m4_article_prefix") {
            OneUiSectionHeader("Sorting & Parsing")
            Spacer(modifier = Modifier.height(4.dp))
            OneUiHighlightCard(highlighted = highlightId in listOf("m4_article_prefix", "m4_multi_artist")) {
                OneUiToggleRow(
                    title = "Ignore Article Prefixes",
                    subtitle = "Sort 'The', 'A', and 'An' by the main title or artist name",
                    checked = skin.ignoreArticlePrefixes,
                    onCheckedChange = { v -> onUpdateSkin { it.copy(ignoreArticlePrefixes = v) } }
                )
                OneUiToggleRow(
                    title = "Multi-Disc Album Grouping",
                    subtitle = "Group Disc 1 / Disc 2 cleanly inside album views",
                    checked = studio.multiDiscGroupingEnabled,
                    onCheckedChange = { v -> onUpdateStudio { it.copy(multiDiscGroupingEnabled = v) } }
                )
                OneUiChipSelectorRow(
                    label = "Extended Sort Field",
                    options = ExtendedSortOption.entries.map { it.label },
                    selectedIndex = ExtendedSortOption.entries.indexOf(studio.extendedSortOption),
                    onSelect = { i -> onUpdateStudio { it.copy(extendedSortOption = ExtendedSortOption.entries[i]) } }
                )
                OutlinedTextField(
                    value = skin.multiArtistDelimiters,
                    onValueChange = { raw -> onUpdateSkin { it.copy(multiArtistDelimiters = raw.take(10)) } },
                    label = { Text("Multi-Artist Delimiters") },
                    supportingText = { Text("Default: ,;/&  (splits collaborations cleanly)") },
                    singleLine = true
                )
            }
        }

        item(key = "m4_smart_queue") {
            OneUiSectionHeader("Smart Playlists & Queue")
            Spacer(modifier = Modifier.height(4.dp))
            OneUiHighlightCard(highlighted = highlightId == "m4_smart_queue") {
                OneUiSliderRow(
                    label = "Smart Playlist Max Tracks",
                    valueText = "${skin.smartPlaylistLimit}",
                    value = skin.smartPlaylistLimit.toFloat(),
                    range = 10f..200f,
                    onValueChange = { v -> onUpdateSkin { it.copy(smartPlaylistLimit = v.toInt()) } }
                )
                OneUiToggleRow(
                    title = "Include 'Never Played' Smart Playlist",
                    subtitle = "Surface unplayed tracks waiting in your library",
                    checked = skin.smartIncludeNeverPlayed,
                    onCheckedChange = { v -> onUpdateSkin { it.copy(smartIncludeNeverPlayed = v) } }
                )
                OneUiChipSelectorRow(
                    label = "Queue Behavior on Track Tap",
                    options = TrackTapQueueRule.entries.map { it.label },
                    selectedIndex = TrackTapQueueRule.entries.indexOf(skin.trackTapQueueRule),
                    onSelect = { i -> onUpdateSkin { it.copy(trackTapQueueRule = TrackTapQueueRule.entries[i]) } }
                )
                OneUiToggleRow(
                    title = "Auto-Skip Low-Rated Tracks",
                    subtitle = "Skip songs rated 1 star or lower during shuffle",
                    checked = studio.autoSkipLowRatedEnabled,
                    onCheckedChange = { v -> onUpdateStudio { it.copy(autoSkipLowRatedEnabled = v) } }
                )
                OneUiToggleRow(
                    title = "Auto-Backup Playlists (.m3u8 Mirror)",
                    subtitle = "Keep local mirror updated when playlists change",
                    checked = studio.autoBackupPlaylistsEnabled,
                    onCheckedChange = { v -> onUpdateStudio { it.copy(autoBackupPlaylistsEnabled = v) } }
                )
            }
        }

        item(key = "m4_library_tools") {
            OneUiSectionHeader("Library Audit, Rules & Rituals")
            Spacer(modifier = Modifier.height(4.dp))
            OneUiHighlightCard(highlighted = highlightId in listOf("m4_library_tools", "m4_smart_rules", "m4_trash_bin")) {
                Text(
                    "Audit lossless files, find duplicates, scan missing files, analyze folder storage, manage Smart Rules, or recover soft-deleted tracks.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Button(
                    onClick = { onOpenLibraryTools(0) },
                    shape = RoundedCornerShape(22.dp),
                    modifier = Modifier.fillMaxWidth().testTag("open_library_tools_button")
                ) {
                    Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Open Library Audit, Rules & Trash Bin")
                }
                OutlinedButton(
                    onClick = onOpenRituals,
                    shape = RoundedCornerShape(22.dp),
                    modifier = Modifier.fillMaxWidth().testTag("open_rituals_from_menu4_button")
                ) {
                    Icon(Icons.Rounded.Timer, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("A-B Loop, Mood Radio & Focus Timer")
                }
            }
        }
    }
}
