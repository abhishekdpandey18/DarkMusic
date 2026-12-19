package com.example.ui.screens

import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.QueueMusic
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Upload
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.media.PlaylistFileFormat
import com.example.domain.model.BgCropMode
import com.example.domain.model.BgImageScope
import com.example.domain.model.MaterialYouSource
import com.example.domain.model.NotificationStyleOption
import com.example.domain.model.SkinConfig
import com.example.domain.model.SkinSlotInfo
import com.example.domain.model.UserPlaylist
import com.example.ui.viewmodel.ArtworkDownloadState
import kotlin.math.roundToInt

@Composable
internal fun GalleryBackgroundAndSkinsCard(
    skin: SkinConfig,
    skinSlots: List<SkinSlotInfo>,
    onUpdateSkin: ((SkinConfig) -> SkinConfig) -> Unit,
    onPickGalleryBg: (Uri) -> Unit,
    onClearGalleryBg: () -> Unit,
    onSaveSkinSlot: (Int, String) -> Unit,
    onApplySkinSlot: (Int) -> Unit,
    onDeleteSkinSlot: (Int) -> Unit
) {
    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri -> uri?.let(onPickGalleryBg) }

    val slotMap = remember(skinSlots) { skinSlots.associateBy { it.slot } }
    var slotNameDraft by remember { mutableStateOf("") }

    SettingsGroupCard(title = "Gallery Background & Skin Slots", icon = Icons.Rounded.Image) {
        Text(
            "Choose any photo via Android Photo Picker (zero storage permission needed). Persists across reboots.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Button(
                onClick = {
                    photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                },
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier.weight(1f).testTag("pick_gallery_bg_button")
            ) {
                Icon(Icons.Rounded.Image, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(if (skin.customBgUri.isBlank()) "Pick Image" else "Change Image")
            }
            if (skin.customBgUri.isNotBlank()) {
                OutlinedButton(
                    onClick = onClearGalleryBg,
                    shape = RoundedCornerShape(20.dp),
                    modifier = Modifier.testTag("clear_gallery_bg_button")
                ) {
                    Icon(Icons.Rounded.Clear, contentDescription = "Clear background", modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Clear")
                }
            }
        }

        if (skin.customBgUri.isNotBlank()) {
            Text("Background Scope", style = MaterialTheme.typography.titleSmall)
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                BgImageScope.entries.forEach { scope ->
                    FilterChip(
                        selected = skin.customBgScope == scope,
                        onClick = { onUpdateSkin { it.copy(customBgScope = scope) } },
                        label = { Text(scope.label) }
                    )
                }
            }

            Text("Crop Mode", style = MaterialTheme.typography.titleSmall)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                BgCropMode.entries.forEach { mode ->
                    FilterChip(
                        selected = skin.bgCropMode == mode,
                        onClick = { onUpdateSkin { it.copy(bgCropMode = mode) } },
                        label = { Text(mode.label) }
                    )
                }
            }

            LabeledSlider(
                label = "Background Blur",
                valueText = "${skin.bgBlurDp.roundToInt()} dp",
                value = skin.bgBlurDp,
                range = 0f..40f,
                onValueChange = { v -> onUpdateSkin { it.copy(bgBlurDp = v) } }
            )
            LabeledSlider(
                label = "Image Opacity",
                valueText = "${(skin.bgOpacity * 100).roundToInt()}%",
                value = skin.bgOpacity,
                range = 0.1f..1.0f,
                onValueChange = { v -> onUpdateSkin { it.copy(bgOpacity = v) } }
            )
            LabeledSlider(
                label = "Saturation",
                valueText = String.format("%.2fx", skin.bgSaturation),
                value = skin.bgSaturation,
                range = 0f..2.0f,
                onValueChange = { v -> onUpdateSkin { it.copy(bgSaturation = v) } }
            )
            LabeledSlider(
                label = "Dark/Light Dimness Overlay",
                valueText = "${(skin.bgDimness * 100).roundToInt()}%",
                value = skin.bgDimness,
                range = 0f..0.85f,
                onValueChange = { v -> onUpdateSkin { it.copy(bgDimness = v) } }
            )
        }

        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        ToggleRow(
            title = "Blended Skin Mode",
            subtitle = "Tint surfaces subtly with active accent hue",
            checked = skin.blendedSkinMode,
            onCheckedChange = { v -> onUpdateSkin { it.copy(blendedSkinMode = v) } }
        )
        Text("Material You Dynamic Source", style = MaterialTheme.typography.titleSmall)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            MaterialYouSource.entries.forEach { src ->
                FilterChip(
                    selected = skin.materialYouSource == src,
                    onClick = { onUpdateSkin { it.copy(materialYouSource = src) } },
                    label = { Text(src.label) }
                )
            }
        }

        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        Text("Saved Skin Slots (3 Custom Presets)", style = MaterialTheme.typography.titleSmall)
        OutlinedTextField(
            value = slotNameDraft,
            onValueChange = { slotNameDraft = it.take(24) },
            label = { Text("Optional slot name before saving") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        (1..3).forEach { slot ->
            val info = slotMap[slot]
            Row(
                modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Slot $slot: ${info?.name ?: "Empty"}",
                        style = MaterialTheme.typography.bodyMedium.copy(
                            fontWeight = if (skin.activeSkinSlot == slot) FontWeight.Bold else FontWeight.Normal
                        ),
                        color = if (skin.activeSkinSlot == slot) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                TextButton(
                    onClick = {
                        onSaveSkinSlot(slot, slotNameDraft.ifBlank { info?.name ?: "Skin $slot" })
                        slotNameDraft = ""
                    }
                ) {
                    Icon(Icons.Rounded.Save, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Save")
                }
                if (info != null) {
                    TextButton(onClick = { onApplySkinSlot(slot) }) { Text("Apply") }
                    IconButton(onClick = { onDeleteSkinSlot(slot) }) {
                        Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete slot $slot", modifier = Modifier.size(18.dp))
                    }
                }
            }
        }
    }
}

@Composable
internal fun NotificationAndLockScreenCard(
    skin: SkinConfig,
    onUpdateSkin: ((SkinConfig) -> SkinConfig) -> Unit
) {
    SettingsGroupCard(title = "Notification, Lock Screen & Volume Keys", icon = Icons.Rounded.Lock) {
        Text("Media Notification Layout", style = MaterialTheme.typography.titleSmall)
        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            NotificationStyleOption.entries.forEach { style ->
                FilterChip(
                    selected = skin.notificationStyle == style,
                    onClick = { onUpdateSkin { it.copy(notificationStyle = style) } },
                    label = { Text(style.label) }
                )
            }
        }
        ToggleRow(
            title = "Show Favorite Button in Notification",
            subtitle = "Toggle heart action in lock-screen & shade media controls",
            checked = skin.notifShowFavorite,
            onCheckedChange = { v -> onUpdateSkin { it.copy(notifShowFavorite = v) } }
        )
        ToggleRow(
            title = "Show Progress / Seekbar Hint",
            subtitle = "Rich Media3 notification style with progress scrubbing",
            checked = skin.notifShowSeekbar,
            onCheckedChange = { v -> onUpdateSkin { it.copy(notifShowSeekbar = v) } }
        )
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        ToggleRow(
            title = "Custom Lock Screen Player Card",
            subtitle = "Optional full-screen player Activity over keyguard when music plays (no overlay permission)",
            checked = skin.lockScreenCardEnabled,
            onCheckedChange = { v -> onUpdateSkin { it.copy(lockScreenCardEnabled = v) } }
        )
        if (skin.lockScreenCardEnabled) {
            ToggleRow(
                title = "Blur Lock Screen Album Art",
                subtitle = "Soft ambient blur behind the lock-screen card",
                checked = skin.lockScreenBlur,
                onCheckedChange = { v -> onUpdateSkin { it.copy(lockScreenBlur = v) } }
            )
        }
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        ToggleRow(
            title = "Volume Key Long-Press Skip",
            subtitle = "While player is open, hold Vol+ for Next and Vol− for Previous (Play-policy safe)",
            checked = skin.volumeKeyLongPressSkip,
            onCheckedChange = { v -> onUpdateSkin { it.copy(volumeKeyLongPressSkip = v) } }
        )
    }
}

@Composable
internal fun AutoArtworkDownloaderCard(
    skin: SkinConfig,
    downloadState: ArtworkDownloadState,
    onUpdateSkin: ((SkinConfig) -> SkinConfig) -> Unit,
    onStartDownload: () -> Unit,
    onCancelDownload: () -> Unit,
    onClearCache: () -> Unit
) {
    SettingsGroupCard(title = "Auto Album Art Downloader", icon = Icons.Rounded.CloudDownload) {
        Text(
            "Opt-in fetcher for albums missing local artwork via iTunes Search & Cover Art Archive (no API key needed).",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        ToggleRow(
            title = "Enable Auto Artwork Downloader",
            subtitle = "Allow fetching missing covers into local app cache",
            checked = skin.autoDownloadArtwork,
            onCheckedChange = { v -> onUpdateSkin { it.copy(autoDownloadArtwork = v) } }
        )
        ToggleRow(
            title = "Wi-Fi Only (Recommended)",
            subtitle = "Prevent cellular data usage when downloading covers",
            checked = skin.artworkWifiOnly,
            onCheckedChange = { v -> onUpdateSkin { it.copy(artworkWifiOnly = v) } }
        )
        if (downloadState.isRunning) {
            LinearProgressIndicator(
                progress = {
                    if (downloadState.totalCount > 0) downloadState.doneCount.toFloat() / downloadState.totalCount
                    else 0f
                },
                modifier = Modifier.fillMaxWidth()
            )
        }
        if (downloadState.statusMessage.isNotBlank()) {
            Text(
                downloadState.statusMessage,
                style = MaterialTheme.typography.bodySmall,
                color = com.example.ui.theme.LocalReadableAccent.current
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (downloadState.isRunning) {
                OutlinedButton(
                    onClick = onCancelDownload,
                    shape = RoundedCornerShape(20.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Cancel")
                }
            } else {
                Button(
                    onClick = onStartDownload,
                    enabled = skin.autoDownloadArtwork,
                    shape = RoundedCornerShape(20.dp),
                    modifier = Modifier.weight(1f).testTag("download_artwork_button")
                ) {
                    Icon(Icons.Rounded.CloudDownload, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Fetch Missing")
                }
            }
            OutlinedButton(
                onClick = onClearCache,
                shape = RoundedCornerShape(20.dp)
            ) {
                Text("Clear Cache")
            }
        }
    }
}

@Composable
internal fun CueAndPlaylistPortabilityCard(
    cueTrackCount: Int,
    userPlaylists: List<UserPlaylist>,
    onImportCue: (Uri) -> Unit,
    onClearCues: () -> Unit,
    onImportPlaylist: (Uri, String) -> Unit,
    onExportPlaylist: (UserPlaylist, PlaylistFileFormat, Uri) -> Unit
) {
    val context = LocalContext.current
    var selectedPlaylist by remember(userPlaylists) { mutableStateOf(userPlaylists.firstOrNull()) }
    var selectedFormat by remember { mutableStateOf(PlaylistFileFormat.M3U8) }
    var plMenuExpanded by remember { mutableStateOf(false) }

    val cueLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri -> uri?.let(onImportCue) }

    val importPlLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            val name = queryDisplayName(context, uri) ?: "Imported Playlist"
            onImportPlaylist(uri, name)
        }
    }

    val exportPlLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument(selectedFormat.mimeType)
    ) { uri ->
        val pl = selectedPlaylist
        if (uri != null && pl != null) {
            onExportPlaylist(pl, selectedFormat, uri)
        }
    }

    SettingsGroupCard(title = "CUE Sheets & Playlist Import / Export", icon = Icons.Rounded.QueueMusic) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text("CUE Sheet Support", style = MaterialTheme.typography.titleSmall)
                Text(
                    if (cueTrackCount > 0) "$cueTrackCount virtual tracks imported"
                    else "Split single FLAC/WAV/APE album files into track chapters",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (cueTrackCount > 0) {
                TextButton(onClick = onClearCues) { Text("Clear") }
            }
        }
        OutlinedButton(
            onClick = { cueLauncher.launch(arrayOf("*/*")) },
            shape = RoundedCornerShape(20.dp),
            modifier = Modifier.fillMaxWidth().testTag("import_cue_button")
        ) {
            Icon(Icons.Rounded.Album, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text("Import .cue Sheet")
        }

        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        Text("Playlist Portability (M3U / M3U8 / PLS / WPL)", style = MaterialTheme.typography.titleSmall)
        OutlinedButton(
            onClick = { importPlLauncher.launch(arrayOf("*/*")) },
            shape = RoundedCornerShape(20.dp),
            modifier = Modifier.fillMaxWidth().testTag("import_playlist_file_button")
        ) {
            Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text("Import Playlist File")
        }

        if (userPlaylists.isNotEmpty()) {
            Spacer(modifier = Modifier.height(4.dp))
            Text("Export Playlist Format", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                PlaylistFileFormat.entries.forEach { fmt ->
                    FilterChip(
                        selected = selectedFormat == fmt,
                        onClick = { selectedFormat = fmt },
                        label = { Text(fmt.label) }
                    )
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(modifier = Modifier.weight(1f)) {
                    OutlinedButton(
                        onClick = { plMenuExpanded = true },
                        shape = RoundedCornerShape(18.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            selectedPlaylist?.name ?: "Select Playlist",
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    DropdownMenu(
                        expanded = plMenuExpanded,
                        onDismissRequest = { plMenuExpanded = false }
                    ) {
                        userPlaylists.forEach { pl ->
                            DropdownMenuItem(
                                text = { Text("${pl.name} (${pl.trackIds.size})") },
                                onClick = {
                                    selectedPlaylist = pl
                                    plMenuExpanded = false
                                }
                            )
                        }
                    }
                }
                Button(
                    onClick = {
                        val base = (selectedPlaylist?.name ?: "playlist").replace(Regex("[^a-zA-Z0-9_-]"), "_")
                        exportPlLauncher.launch("$base.${selectedFormat.extension}")
                    },
                    enabled = selectedPlaylist != null,
                    shape = RoundedCornerShape(18.dp)
                ) {
                    Icon(Icons.Rounded.Upload, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Export")
                }
            }
        }
    }
}

private fun queryDisplayName(context: android.content.Context, uri: Uri): String? = runCatching {
    context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
        if (c.moveToFirst()) c.getString(0) else null
    }
}.getOrNull()
