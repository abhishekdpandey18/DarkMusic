package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AutoGraph
import androidx.compose.material.icons.rounded.Backup
import androidx.compose.material.icons.rounded.CreateNewFolder
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Equalizer
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.Headset
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Science
import androidx.compose.material.icons.rounded.Upload
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.OutlinedTextField
import com.example.R
import com.example.data.local.SafFolderEntity
import com.example.data.media.PlaylistFileFormat
import com.example.domain.model.AccentOption
import com.example.domain.model.AppPreferences
import com.example.domain.model.DeviceRamTier
import com.example.domain.model.DiagnosticsSnapshot
import com.example.domain.model.GestureMap
import com.example.domain.model.HardwareRamInfo
import com.example.domain.model.HeadsetClickAction
import com.example.domain.model.LibraryTab
import com.example.domain.model.ListeningStats
import com.example.domain.model.NowPlayingBgStyle
import com.example.domain.model.SkinConfig
import com.example.domain.model.SkinSlotInfo
import com.example.domain.model.ThemeModeOption
import com.example.domain.model.UserPlaylist
import com.example.ui.viewmodel.ArtworkDownloadState

@Composable
fun SettingsAndLabsScreen(
    prefs: AppPreferences,
    stats: ListeningStats,
    safFolders: List<SafFolderEntity>,
    skinSlots: List<SkinSlotInfo>,
    cueTrackCount: Int,
    userPlaylists: List<UserPlaylist>,
    artworkDownloadState: ArtworkDownloadState,
    hardwareRamInfo: HardwareRamInfo,
    loadDiagnostics: suspend () -> DiagnosticsSnapshot,
    onBack: () -> Unit,
    onOpenEqualizer: () -> Unit,
    onOpenDrivingMode: () -> Unit,
    onRescanLibrary: () -> Unit,
    onFullRescan: () -> Unit,
    onClearCaches: () -> Unit,
    onResetDsp: () -> Unit,
    onSetRamProfile: (DeviceRamTier) -> Unit,
    onSetLightweightMode: (Boolean) -> Unit,
    onAddSafFolder: (Uri) -> Unit,
    onRemoveSafFolder: (String) -> Unit,
    onSetThemeMode: (ThemeModeOption) -> Unit,
    onSetAccentOption: (AccentOption) -> Unit,
    onSetNpBgStyle: (NowPlayingBgStyle) -> Unit,
    onSetTabOrder: (List<LibraryTab>) -> Unit,
    onUpdateSkin: ((SkinConfig) -> SkinConfig) -> Unit,
    onUpdateGestures: ((GestureMap) -> GestureMap) -> Unit,
    onPickGalleryBg: (Uri) -> Unit,
    onClearGalleryBg: () -> Unit,
    onSaveSkinSlot: (Int, String) -> Unit,
    onApplySkinSlot: (Int) -> Unit,
    onDeleteSkinSlot: (Int) -> Unit,
    onStartArtworkDownload: () -> Unit,
    onCancelArtworkDownload: () -> Unit,
    onClearArtworkCache: () -> Unit,
    onImportCue: (Uri) -> Unit,
    onClearCues: () -> Unit,
    onImportPlaylist: (Uri, String) -> Unit,
    onExportPlaylist: (UserPlaylist, PlaylistFileFormat, Uri) -> Unit,
    onSetIgnoreShortClips: (Boolean, Int?) -> Unit,
    onSetAutoPauseOnDisconnect: (Boolean) -> Unit,
    onSetAutoResumeOnReconnect: (Boolean) -> Unit,
    onSetShakeToSkip: (Boolean, Float?) -> Unit,
    onSetHeadsetActions: (HeadsetClickAction, HeadsetClickAction, HeadsetClickAction) -> Unit,
    onSetDrivingMode: (Boolean) -> Unit,
    onExportBackup: (Uri) -> Unit,
    onImportBackup: (Uri) -> Unit
) {
    BackHandler { onBack() }
    val context = LocalContext.current

    val safFolderLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree()
    ) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            }
            onAddSafFolder(uri)
        }
    }

    val exportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri -> uri?.let(onExportBackup) }

    val importLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri -> uri?.let(onImportBackup) }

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
                .padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack, modifier = Modifier.testTag("settings_back_button")) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = stringResource(R.string.action_back))
            }
            Text("Settings & Studio", style = MaterialTheme.typography.headlineSmall)
        }

        var settingsQuery by remember { mutableStateOf("") }
        val normalizedQuery = remember(settingsQuery) { settingsQuery.trim().lowercase() }
        fun matches(keywords: String): Boolean =
            normalizedQuery.isEmpty() || keywords.lowercase().contains(normalizedQuery)

        OutlinedTextField(
            value = settingsQuery,
            onValueChange = { settingsQuery = it },
            placeholder = { Text("Search settings (EQ, blur, gallery, CUE, widget…)") },
            leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
            trailingIcon = {
                if (settingsQuery.isNotEmpty()) {
                    IconButton(onClick = { settingsQuery = "" }) {
                        Icon(Icons.Rounded.Clear, contentDescription = "Clear search")
                    }
                }
            },
            singleLine = true,
            shape = RoundedCornerShape(22.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 6.dp)
                .testTag("settings_search_input")
        )

        LazyColumn(
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            // Audio, DSP & Custom SAF Folders
            if (matches("audio engine equalizer dsp eq 31 10 5 15 32 parametric autoeq reverb dither resampler crossfade replaygain rescan saf folder library")) {
            item(key = "audio_dsp_saf") {
                SettingsGroupCard(title = "Audio Engine & Library", icon = Icons.Rounded.Equalizer) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(onClick = onOpenEqualizer)
                            .padding(vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Poweramp-Grade DSP & Equalizer", style = MaterialTheme.typography.titleSmall)
                            Text(
                                "10/31-band Graphic EQ, Parametric EQ, Limiter, ReplayGain & Sleep Timer",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(onClick = onRescanLibrary)
                            .padding(vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Rounded.Refresh, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Spacer(modifier = Modifier.width(10.dp))
                        Text("Rescan Device Audio & Custom Folders", style = MaterialTheme.typography.titleSmall)
                    }
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Custom SAF Music Folders", style = MaterialTheme.typography.titleSmall)
                            Text(
                                "Scan SD card or folders bypassed by MediaStore.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        TextButton(
                            onClick = { safFolderLauncher.launch(null) },
                            modifier = Modifier.testTag("add_saf_folder_button")
                        ) {
                            Icon(Icons.Rounded.CreateNewFolder, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Add")
                        }
                    }
                    safFolders.forEach { folder ->
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Rounded.Folder, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                folder.displayName,
                                style = MaterialTheme.typography.bodyMedium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            IconButton(onClick = { onRemoveSafFolder(folder.treeUri) }) {
                                Icon(Icons.Rounded.DeleteOutline, contentDescription = "Remove custom folder", modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }
            }
            }

            // Reorder & Hide/Show Library Tabs
            if (matches("library tabs order visibility hide show startup")) {
            item(key = "tabs_order") {
                SettingsGroupCard(title = "Library Tabs (Order & Visibility)", icon = Icons.Rounded.Palette) {
                    Text(
                        "Reorder or hide tabs on the home bar. At least one tab remains visible.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    val visibleCount = prefs.tabOrder.count { it !in prefs.skin.hiddenTabs }
                    prefs.tabOrder.forEachIndexed { idx, tab ->
                        val isHidden = tab in prefs.skin.hiddenTabs
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                "${idx + 1}. ${tab.label}",
                                style = MaterialTheme.typography.bodyLarge,
                                color = if (isHidden) MaterialTheme.colorScheme.onSurfaceVariant
                                else MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.weight(1f)
                            )
                            IconButton(
                                onClick = {
                                    val nextHidden = prefs.skin.hiddenTabs.toMutableSet()
                                    if (isHidden) {
                                        nextHidden.remove(tab)
                                    } else if (visibleCount > 1) {
                                        nextHidden.add(tab)
                                    }
                                    onUpdateSkin { it.copy(hiddenTabs = nextHidden) }
                                }
                            ) {
                                Icon(
                                    imageVector = if (isHidden) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                    contentDescription = if (isHidden) "Show ${tab.label}" else "Hide ${tab.label}"
                                )
                            }
                            IconButton(
                                enabled = idx > 0,
                                onClick = {
                                    val next = prefs.tabOrder.toMutableList()
                                    val item = next.removeAt(idx)
                                    next.add(idx - 1, item)
                                    onSetTabOrder(next)
                                }
                            ) {
                                Icon(Icons.Rounded.KeyboardArrowUp, contentDescription = "Move tab up")
                            }
                            IconButton(
                                enabled = idx < prefs.tabOrder.lastIndex,
                                onClick = {
                                    val next = prefs.tabOrder.toMutableList()
                                    val item = next.removeAt(idx)
                                    next.add(idx + 1, item)
                                    onSetTabOrder(next)
                                }
                            ) {
                                Icon(Icons.Rounded.KeyboardArrowDown, contentDescription = "Move tab down")
                            }
                        }
                    }
                }
            }
            }

            // Customization Studio Header
            if (normalizedQuery.isEmpty()) {
            item(key = "studio_header") {
                Row(
                    modifier = Modifier.padding(top = 6.dp, start = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Rounded.Science, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        "Skin Studio & Labs",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                Text(
                    "Customize visual identity, gestures, headset buttons, lyrics, and home widget.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(start = 4.dp, top = 2.dp)
                )
            }
            }

            // Gallery Background, Blended Skin, Material You & Skin Slots
            if (matches("gallery background image wallpaper blur opacity saturation dimness crop tile fill fit blended skin material you slots presets")) {
            item(key = "gallery_bg_skins") {
                GalleryBackgroundAndSkinsCard(
                    skin = prefs.skin,
                    skinSlots = skinSlots,
                    onUpdateSkin = onUpdateSkin,
                    onPickGalleryBg = onPickGalleryBg,
                    onClearGalleryBg = onClearGalleryBg,
                    onSaveSkinSlot = onSaveSkinSlot,
                    onApplySkinSlot = onApplySkinSlot,
                    onDeleteSkinSlot = onDeleteSkinSlot
                )
            }
            }

            // Theme & Skin Studio Card
            if (matches("look feel theme mode dark amoled light accent hex corner radius density font scale typography")) {
            item(key = "theme_skin_studio") {
                ThemeAndSkinStudioCard(
                    prefs = prefs,
                    onSetThemeMode = onSetThemeMode,
                    onSetAccentOption = onSetAccentOption,
                    onSetNpBgStyle = onSetNpBgStyle,
                    onUpdateSkin = onUpdateSkin
                )
            }
            }

            // Now Playing Layout, Seekbar, Art, Visualizer, Action Buttons
            if (matches("now playing layout album art transition vinyl crossfade slide scale pro buttons seekbar thickness radius icon style visualizer milkdrop edge glow signal path action buttons")) {
            item(key = "np_layout") {
                NowPlayingLayoutCard(
                    prefs = prefs,
                    onSetNpBgStyle = onSetNpBgStyle,
                    onUpdateSkin = onUpdateSkin
                )
            }
            }

            // Library Grid & Metadata Display
            if (matches("library list grid columns density pinch zoom format badge bitrate duration year path folder hierarchy")) {
            item(key = "library_grid_meta") {
                LibraryGridAndMetadataCard(
                    skin = prefs.skin,
                    onUpdateSkin = onUpdateSkin
                )
            }
            }

            // Lyrics & Widget Customizers
            if (matches("lyrics font alignment offset widget theme layout opacity corner radius accent hex")) {
            item(key = "lyrics_widgets") {
                Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    LyricsAndWidgetCards(
                        skin = prefs.skin,
                        onUpdateSkin = onUpdateSkin
                    )
                }
            }
            }

            // Notification, Lock Screen Card & Volume Key Skip
            if (matches("notification lock screen card blur favorite seekbar volume key long press skip")) {
            item(key = "notif_lockscreen") {
                NotificationAndLockScreenCard(
                    skin = prefs.skin,
                    onUpdateSkin = onUpdateSkin
                )
            }
            }

            // Auto Album Art Downloader
            if (matches("auto album art downloader cover archive itunes wifi cache missing artwork")) {
            item(key = "auto_artwork") {
                AutoArtworkDownloaderCard(
                    skin = prefs.skin,
                    downloadState = artworkDownloadState,
                    onUpdateSkin = onUpdateSkin,
                    onStartDownload = onStartArtworkDownload,
                    onCancelDownload = onCancelArtworkDownload,
                    onClearCache = onClearArtworkCache
                )
            }
            }

            // CUE Sheets & Playlist Import/Export
            if (matches("cue sheet virtual tracks playlist import export m3u m3u8 pls wpl")) {
            item(key = "cue_playlist_portability") {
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

            // Gesture Mapper
            if (matches("gesture mapper swipe left right up down double tap long press album art mini player")) {
            item(key = "gestures") {
                GestureMapperCard(
                    gestures = prefs.gestures,
                    onUpdateGestures = onUpdateGestures
                )
            }
            }

            // Headset / Bluetooth Automation & Smart Filters
            if (matches("headset bluetooth short clips ringtones auto pause resume disconnect reconnect shake skip sensitivity button clicks")) {
            item(key = "headset_bt") {
                SettingsGroupCard(title = "Headset, Bluetooth & Smart Filters", icon = Icons.Rounded.Headset) {
                    ToggleRow(
                        title = "Ignore Short Audio Clips",
                        subtitle = "Hide ringtones & voice notes shorter than ${prefs.shortClipThresholdSeconds}s",
                        checked = prefs.ignoreShortClipsEnabled,
                        onCheckedChange = { onSetIgnoreShortClips(it, prefs.shortClipThresholdSeconds) }
                    )
                    if (prefs.ignoreShortClipsEnabled) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf(30, 60).forEach { sec ->
                                FilterChip(
                                    selected = prefs.shortClipThresholdSeconds == sec,
                                    onClick = { onSetIgnoreShortClips(true, sec) },
                                    label = { Text("< ${sec}s") }
                                )
                            }
                        }
                    }
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    ToggleRow(
                        title = "Auto-Pause on Disconnect",
                        subtitle = "Pause playback when headphones or Bluetooth disconnect",
                        checked = prefs.autoPauseOnDisconnect,
                        onCheckedChange = onSetAutoPauseOnDisconnect
                    )
                    ToggleRow(
                        title = "Auto-Resume on Reconnect",
                        subtitle = "Resume playback automatically on reconnect",
                        checked = prefs.autoResumeOnReconnect,
                        onCheckedChange = onSetAutoResumeOnReconnect
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    ToggleRow(
                        title = "Shake to Skip",
                        subtitle = "Shake the phone to jump to the next track",
                        checked = prefs.shakeToSkipEnabled,
                        onCheckedChange = { onSetShakeToSkip(it, prefs.shakeSensitivity) }
                    )
                    if (prefs.shakeToSkipEnabled) {
                        LabeledSlider(
                            label = "Shake Force Threshold (Lower = More Sensitive)",
                            valueText = String.format("%.1f G", prefs.shakeSensitivity),
                            value = prefs.shakeSensitivity,
                            range = 1.5f..4.0f,
                            onValueChange = { s -> onSetShakeToSkip(true, s) }
                        )
                    }
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    Text("Headset Button Click Actions", style = MaterialTheme.typography.titleSmall)
                    HeadsetActionRow("Single Click", prefs.headsetSingleClick) { a ->
                        onSetHeadsetActions(a, prefs.headsetDoubleClick, prefs.headsetTripleClick)
                    }
                    HeadsetActionRow("Double Click", prefs.headsetDoubleClick) { a ->
                        onSetHeadsetActions(prefs.headsetSingleClick, a, prefs.headsetTripleClick)
                    }
                    HeadsetActionRow("Triple Click", prefs.headsetTripleClick) { a ->
                        onSetHeadsetActions(prefs.headsetSingleClick, prefs.headsetDoubleClick, a)
                    }
                }
            }
            }

            // Minimal Driving Mode
            if (matches("driving mode car large button")) {
            item(key = "driving_mode") {
                SettingsGroupCard(title = "Minimal Driving Mode", icon = Icons.Rounded.DirectionsCar) {
                    ToggleRow(
                        title = "Enable Driving Mode Shortcut",
                        subtitle = "Adds a high-contrast large-button mode for safe glance control",
                        checked = prefs.drivingModeEnabled,
                        onCheckedChange = onSetDrivingMode
                    )
                    if (prefs.drivingModeEnabled) {
                        Spacer(modifier = Modifier.height(6.dp))
                        OutlinedButton(
                            onClick = onOpenDrivingMode,
                            shape = RoundedCornerShape(22.dp),
                            modifier = Modifier.fillMaxWidth().testTag("launch_driving_mode_button")
                        ) {
                            Icon(Icons.Rounded.DirectionsCar, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Launch Driving Mode")
                        }
                    }
                }
            }
            }

            // Full Backup & Restore (JSON)
            if (matches("backup restore json export import")) {
            item(key = "backup_restore") {
                SettingsGroupCard(title = "Full Backup & Restore (JSON)", icon = Icons.Rounded.Backup) {
                    Text(
                        "Export or restore all playlists, favorites, EQ presets, auto-EQ rules, SAF folders, skins, gestures, and DSP preferences.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedButton(
                            onClick = { exportLauncher.launch("dark_player_full_backup.json") },
                            shape = RoundedCornerShape(22.dp),
                            modifier = Modifier.weight(1f).testTag("export_backup_button")
                        ) {
                            Icon(Icons.Rounded.Upload, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Export")
                        }
                        OutlinedButton(
                            onClick = { importLauncher.launch(arrayOf("application/json", "*/*")) },
                            shape = RoundedCornerShape(22.dp),
                            modifier = Modifier.weight(1f).testTag("import_backup_button")
                        ) {
                            Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Restore")
                        }
                    }
                }
            }
            }

            // Performance & Diagnostics Monitor (Strictly inside Settings)
            if (matches("performance diagnostics ram profile optimization low end lightweight cache memory dsp telemetry limiter overload")) {
            item(key = "diagnostics") {
                DiagnosticsAndPerformanceCard(
                    hardwareRamInfo = hardwareRamInfo,
                    activeTier = prefs.ramTier,
                    lightweightMode = prefs.lightweightMode,
                    loadDiagnostics = loadDiagnostics,
                    onSelectRamTier = onSetRamProfile,
                    onToggleLightweightMode = onSetLightweightMode,
                    onClearCaches = onClearCaches,
                    onDeltaSync = onRescanLibrary,
                    onFullRescan = onFullRescan,
                    onResetDsp = onResetDsp
                )
            }
            }

            // Listening Insights
            if (matches("listening insights stats month plays top artists tracks")) {
            item(key = "insights") {
                SettingsGroupCard(title = "Listening Insights (This Month)", icon = Icons.Rounded.AutoGraph) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        StatPill(
                            value = String.format("%.1f h", stats.totalMinutesThisMonth / 60.0),
                            label = "Listened",
                            modifier = Modifier.weight(1f)
                        )
                        StatPill(
                            value = stats.totalTracksPlayedThisMonth.toString(),
                            label = "Plays",
                            modifier = Modifier.weight(1f)
                        )
                    }
                    if (stats.topArtists.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Text("Top Artists", style = MaterialTheme.typography.titleSmall)
                        stats.topArtists.forEachIndexed { idx, (artist, plays) ->
                            Text(
                                "${idx + 1}. $artist · $plays plays",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    if (stats.topTracks.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Text("Most Played Tracks", style = MaterialTheme.typography.titleSmall)
                        stats.topTracks.forEachIndexed { idx, (track, plays) ->
                            Text(
                                "${idx + 1}. ${track.title} · $plays plays",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    if (stats.topArtists.isEmpty() && stats.topTracks.isEmpty()) {
                        Text(
                            "Play tracks this month to build your personal listening snapshot.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Spacer(modifier = Modifier.height(24.dp))
            }
            }
        }
    }
}

@Composable
private fun HeadsetActionRow(
    label: String,
    selected: HeadsetClickAction,
    onSelect: (HeadsetClickAction) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium)
        Box {
            OutlinedButton(onClick = { expanded = true }, shape = RoundedCornerShape(16.dp)) {
                Text(selected.label, style = MaterialTheme.typography.labelMedium)
            }
            DropdownMenu(
                expanded = expanded,
                onDismissRequest = { expanded = false },
                containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
            ) {
                HeadsetClickAction.entries.forEach { action ->
                    DropdownMenuItem(
                        text = {
                            Text(
                                action.label,
                                color = if (action == selected) MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.onSurface
                            )
                        },
                        onClick = {
                            onSelect(action)
                            expanded = false
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun StatPill(value: String, label: String, modifier: Modifier = Modifier) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.primaryContainer,
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(vertical = 12.dp, horizontal = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(value, style = MaterialTheme.typography.headlineSmall, color = MaterialTheme.colorScheme.primary)
            Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
