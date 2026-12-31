package com.example.ui.screens

import android.net.Uri
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.data.media.PlaylistFileFormat
import com.example.domain.model.ArtistPhotoResolution
import com.example.domain.model.LyricAnimationPreset
import com.example.domain.model.LyricFontWeightOption
import com.example.domain.model.LyricsAlignment
import com.example.domain.model.SkinConfig
import com.example.domain.model.StudioConfig
import com.example.domain.model.UserPlaylist
import com.example.ui.theme.LocalReadableAccent
import com.example.ui.viewmodel.ArtworkDownloadState

@Composable
internal fun SettingsMenuLyricsTagsScreen(
    skin: SkinConfig,
    studio: StudioConfig = StudioConfig(),
    cueTrackCount: Int,
    userPlaylists: List<UserPlaylist>,
    artworkDownloadState: ArtworkDownloadState,
    highlightId: String?,
    listState: LazyListState,
    onBack: () -> Unit,
    onUpdateSkin: ((SkinConfig) -> SkinConfig) -> Unit,
    onUpdateStudio: ((StudioConfig) -> StudioConfig) -> Unit = {},
    onStartArtworkDownload: () -> Unit,
    onCancelArtworkDownload: () -> Unit,
    onClearArtworkCache: () -> Unit,
    onImportCue: (Uri) -> Unit,
    onClearCues: () -> Unit,
    onImportPlaylist: (Uri, String) -> Unit,
    onExportPlaylist: (UserPlaylist, PlaylistFileFormat, Uri) -> Unit,
    onOpenBatchTagEditor: () -> Unit = {},
    onResetSection: () -> Unit
) {
    val keys = listOf("m7_lyrics_style", "m7_lyrics_offset", "m7_tag_editor", "m7_art_fetcher", "m7_artist_photo", "m7_cue_sheets")
    LaunchedEffect(highlightId) {
        val mapped = when (highlightId) {
            "m7_custom_art" -> "m7_tag_editor"
            "m7_playlist_io" -> "m7_cue_sheets"
            "m7_fullscreen_lyrics" -> "m7_lyrics_style"
            else -> highlightId
        }
        val idx = keys.indexOf(mapped)
        if (idx >= 0) listState.animateScrollToItem(idx)
    }

    OneUiSubpageScaffold(
        menu = SettingsMenuId.LYRICS_TAGS,
        onBack = onBack,
        onResetSection = onResetSection,
        listState = listState
    ) {
        item(key = "m7_lyrics_style") {
            OneUiSectionHeader("Lyrics Display & Sync")
            Spacer(modifier = Modifier.height(4.dp))
            OneUiHighlightCard(highlighted = highlightId == "m7_lyrics_style") {
                OneUiSliderRow(
                    label = "Lyrics Line Spacing",
                    valueText = String.format("%.2fx", skin.lyricsLineSpacing),
                    value = skin.lyricsLineSpacing,
                    range = 1.0f..2.2f,
                    onValueChange = { v -> onUpdateSkin { it.copy(lyricsLineSpacing = v) } }
                )
                OneUiSliderRow(
                    label = "Inactive Line Brightness",
                    valueText = "${(skin.lyricsInactiveDimness * 100).toInt()}%",
                    value = skin.lyricsInactiveDimness,
                    range = 0.4f..0.95f,
                    onValueChange = { v -> onUpdateSkin { it.copy(lyricsInactiveDimness = v) } }
                )
                OneUiToggleRow("Enhanced Karaoke Word-Fill", "Highlight each word in sync inside .lrc files", studio.enhancedKaraokeLrcEnabled) { v -> onUpdateStudio { it.copy(enhancedKaraokeLrcEnabled = v) } }
                OneUiToggleRow("Dual-Language Translation", "Show secondary translation line under active lyrics", studio.dualLanguageLyricsEnabled) { v -> onUpdateStudio { it.copy(dualLanguageLyricsEnabled = v) } }
                OneUiToggleRow("Kinetic Typography Mode", "Subtle expressive motion for the active lyric line", studio.kineticTypographyMode) { v -> onUpdateStudio { it.copy(kineticTypographyMode = v) } }
                OneUiToggleRow("Online LRCLIB Lyrics Fallback", "Opt-in Wi-Fi lyrics lookup when no local .lrc exists", studio.onlineLyricsFallbackEnabled) { v -> onUpdateStudio { it.copy(onlineLyricsFallbackEnabled = v) } }
            }
            Spacer(modifier = Modifier.height(10.dp))
            OneUiHighlightCard(highlighted = highlightId == "m7_fullscreen_lyrics") {
                Text(
                    "Full-Screen Animated Lyrics",
                    style = MaterialTheme.typography.titleSmall,
                    color = LocalReadableAccent.current
                )
                OneUiChipSelectorRow(
                    label = "Animation Preset",
                    options = LyricAnimationPreset.entries.map { it.label },
                    selectedIndex = LyricAnimationPreset.entries.indexOf(studio.fullScreenLyricsPreset).coerceAtLeast(0),
                    onSelect = { i -> onUpdateStudio { it.copy(fullScreenLyricsPreset = LyricAnimationPreset.entries[i]) } }
                )
                OneUiChipSelectorRow(
                    label = "Font Weight",
                    options = LyricFontWeightOption.entries.map { it.label },
                    selectedIndex = LyricFontWeightOption.entries.indexOf(studio.fullScreenLyricsWeight).coerceAtLeast(0),
                    onSelect = { i -> onUpdateStudio { it.copy(fullScreenLyricsWeight = LyricFontWeightOption.entries[i]) } }
                )
                OneUiSliderRow(
                    label = "Full-Screen Text Size",
                    valueText = "${studio.fullScreenLyricsSizeSp.toInt()} sp",
                    value = studio.fullScreenLyricsSizeSp,
                    range = 18f..44f,
                    onValueChange = { v -> onUpdateStudio { it.copy(fullScreenLyricsSizeSp = v) } }
                )
                OneUiChipSelectorRow(
                    label = "Text Alignment",
                    options = LyricsAlignment.entries.map { it.label },
                    selectedIndex = LyricsAlignment.entries.indexOf(studio.fullScreenLyricsAlignment).coerceAtLeast(0),
                    onSelect = { i -> onUpdateStudio { it.copy(fullScreenLyricsAlignment = LyricsAlignment.entries[i]) } }
                )
            }
        }

        item(key = "m7_lyrics_offset") {
            OneUiHighlightCard(highlighted = highlightId == "m7_lyrics_offset") {
                Text(
                    "Fine Sync Offset: ${skin.lyricsOffsetMs} ms",
                    style = MaterialTheme.typography.titleSmall,
                    color = LocalReadableAccent.current
                )
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = { onUpdateSkin { it.copy(lyricsOffsetMs = (it.lyricsOffsetMs - 250).coerceIn(-10_000, 10_000)) } }, modifier = Modifier.weight(1f)) { Text("-250") }
                    OutlinedButton(onClick = { onUpdateSkin { it.copy(lyricsOffsetMs = (it.lyricsOffsetMs - 50).coerceIn(-10_000, 10_000)) } }, modifier = Modifier.weight(1f)) { Text("-50") }
                    OutlinedButton(onClick = { onUpdateSkin { it.copy(lyricsOffsetMs = 0) } }, modifier = Modifier.weight(1f)) { Text("0") }
                    OutlinedButton(onClick = { onUpdateSkin { it.copy(lyricsOffsetMs = (it.lyricsOffsetMs + 50).coerceIn(-10_000, 10_000)) } }, modifier = Modifier.weight(1f)) { Text("+50") }
                    OutlinedButton(onClick = { onUpdateSkin { it.copy(lyricsOffsetMs = (it.lyricsOffsetMs + 250).coerceIn(-10_000, 10_000)) } }, modifier = Modifier.weight(1f)) { Text("+250") }
                }
            }
        }

        item(key = "m7_tag_editor") {
            OneUiSectionHeader("Tags & Artwork")
            Spacer(modifier = Modifier.height(4.dp))
            OneUiHighlightCard(highlighted = highlightId in listOf("m7_tag_editor", "m7_custom_art")) {
                Text("Extended ID3 Tag & Custom Art Engine", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
                Text(
                    "Open any track's ⋮ menu in the Library or Now Playing screen to edit Title, Artist, Album, Album Artist, Genre, Year, Track #, or Lyrics and attach custom cover art.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                FallbackBadge("Safe fallback: uses local database override when audio files are read-only")
                OutlinedButton(
                    onClick = onOpenBatchTagEditor,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Open Batch Tag Editor & Filename Parser")
                }
                LyricsAndWidgetCards(skin = skin, onUpdateSkin = onUpdateSkin)
            }
        }

        item(key = "m7_art_fetcher") {
            AutoArtworkDownloaderCard(
                skin = skin,
                downloadState = artworkDownloadState,
                onUpdateSkin = onUpdateSkin,
                onStartDownload = onStartArtworkDownload,
                onCancelDownload = onCancelArtworkDownload,
                onClearCache = onClearArtworkCache
            )
        }

        item(key = "m7_artist_photo") {
            OneUiHighlightCard(highlighted = highlightId == "m7_artist_photo") {
                OneUiToggleRow(
                    title = "Fetch Artist Photos (Opt-In)",
                    subtitle = "Download missing artist portraits with bounded memory cap",
                    checked = skin.artistPhotoFetchEnabled,
                    onCheckedChange = { v -> onUpdateSkin { it.copy(artistPhotoFetchEnabled = v) } }
                )
                if (skin.artistPhotoFetchEnabled) {
                    OneUiChipSelectorRow(
                        label = "Artist Photo Resolution Cap",
                        options = ArtistPhotoResolution.entries.map { it.label },
                        selectedIndex = ArtistPhotoResolution.entries.indexOf(skin.artistPhotoResolution),
                        onSelect = { i -> onUpdateSkin { it.copy(artistPhotoResolution = ArtistPhotoResolution.entries[i]) } }
                    )
                }
            }
        }

        item(key = "m7_cue_sheets") {
            CueAndPlaylistPortabilityCard(
                cueTrackCount = cueTrackCount,
                userPlaylists = userPlaylists,
                onImportCue = onImportCue,
                onClearCues = onClearCues,
                onImportPlaylist = onImportPlaylist,
                onExportPlaylist = onExportPlaylist
            )
        }
    }
}
