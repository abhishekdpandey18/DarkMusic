package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CreateNewFolder
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.Upload
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Undo
import com.example.data.local.SafFolderEntity
import com.example.domain.model.ActiveProfileMode
import com.example.domain.model.AppPreferences
import com.example.domain.model.DeviceRamTier
import com.example.domain.model.DiagnosticsSnapshot
import com.example.domain.model.HardwareRamInfo
import com.example.domain.model.ListeningStats
import com.example.domain.model.SettingsHistoryEntry
import com.example.domain.model.SkinConfig
import com.example.domain.model.StudioConfig
import com.example.ui.theme.LocalReadableAccent

@Composable
internal fun SettingsMenuPerformanceBackupScreen(
    prefs: AppPreferences,
    stats: ListeningStats,
    safFolders: List<SafFolderEntity>,
    hardwareRamInfo: HardwareRamInfo,
    highlightId: String?,
    listState: LazyListState,
    loadDiagnostics: suspend () -> DiagnosticsSnapshot,
    onBack: () -> Unit,
    onSetRamProfile: (DeviceRamTier) -> Unit,
    onSetLightweightMode: (Boolean) -> Unit,
    onUpdateSkin: ((SkinConfig) -> SkinConfig) -> Unit,
    onClearCaches: () -> Unit,
    onRescanLibrary: () -> Unit,
    onFullRescan: () -> Unit,
    onResetDsp: () -> Unit,
    onAddSafFolder: (Uri) -> Unit,
    onRemoveSafFolder: (String) -> Unit,
    onExportBackup: (Uri, Boolean) -> Unit,
    onShareBackup: (Boolean) -> Unit = {},
    onImportBackup: (Uri) -> Unit,
    onOpenWrapped: () -> Unit,
    onFactoryResetAll: () -> Unit,
    settingsHistory: List<SettingsHistoryEntry> = emptyList(),
    onUpdateStudio: ((StudioConfig) -> StudioConfig) -> Unit = {},
    onUndoLastSettingChange: () -> Unit = {},
    onOpenGuidedTour: () -> Unit = {}
) {
    val context = LocalContext.current
    var showFactoryReset by remember { mutableStateOf(false) }
    var exportSettingsOnly by remember { mutableStateOf(true) }

    val safLauncher = rememberLauncherForActivityResult(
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
    ) { uri -> uri?.let { onExportBackup(it, exportSettingsOnly) } }
    val importLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri -> uri?.let(onImportBackup) }

    val keys = listOf("m8_ram_profile", "m8_profiles_history", "m8_folder_watchdog", "m8_stats_streak", "m8_backup_restore", "m8_guided_tour", "m8_factory_reset")
    LaunchedEffect(highlightId) {
        val mapped = when (highlightId) {
            "m8_cache_cleaner", "m8_diagnostics" -> "m8_ram_profile"
            else -> highlightId
        }
        val idx = keys.indexOf(mapped)
        if (idx >= 0) listState.animateScrollToItem(idx)
    }

    OneUiSubpageScaffold(
        menu = SettingsMenuId.PERF_BACKUP,
        onBack = onBack,
        onResetSection = { onUpdateSkin { it.copy(folderWatchdogEnabled = true) } },
        listState = listState
    ) {
        item(key = "m8_ram_profile") {
            OneUiHighlightCard(highlighted = highlightId in listOf("m8_ram_profile", "m8_cache_cleaner", "m8_diagnostics")) {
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

        item(key = "m8_profiles_history") {
            OneUiSectionHeader("Profiles, Power & Undo History")
            Spacer(modifier = Modifier.height(4.dp))
            OneUiHighlightCard(highlighted = highlightId == "m8_profiles_history") {
                OneUiChipSelectorRow(
                    label = "Active Profile / Guest Mode",
                    options = ActiveProfileMode.entries.map { it.label },
                    selectedIndex = ActiveProfileMode.entries.indexOf(prefs.studio.activeProfile),
                    onSelect = { i -> onUpdateStudio { it.copy(activeProfile = ActiveProfileMode.entries[i]) } }
                )
                OneUiToggleRow("Night Profile After 11 PM", "Soften contrast and tone gently late at night", prefs.studio.nightProfileAfter11PmEnabled) { v -> onUpdateStudio { it.copy(nightProfileAfter11PmEnabled = v) } }
                OneUiToggleRow("Battery-Saver Adaptation", "Throttle visualizer and heavy effects on low battery", prefs.studio.batterySaverAdaptEnabled) { v -> onUpdateStudio { it.copy(batterySaverAdaptEnabled = v) } }
                OneUiToggleRow("Theme UI Click Sounds", "Subtle tactile tick when toggling controls", prefs.studio.themeUiClickSoundsEnabled) { v -> onUpdateStudio { it.copy(themeUiClickSoundsEnabled = v) } }
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Settings Undo Stack", style = MaterialTheme.typography.titleSmall)
                        Text(
                            if (settingsHistory.isEmpty()) "No recent snapshots yet"
                            else "Latest: ${settingsHistory.first().summary} (${settingsHistory.size} saved)",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    OutlinedButton(
                        enabled = settingsHistory.isNotEmpty(),
                        onClick = onUndoLastSettingChange,
                        shape = RoundedCornerShape(18.dp)
                    ) {
                        Icon(Icons.Rounded.Undo, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Undo")
                    }
                }
            }
        }

        item(key = "m8_folder_watchdog") {
            OneUiSectionHeader("Library Scan & SAF Folders")
            Spacer(modifier = Modifier.height(4.dp))
            OneUiHighlightCard(highlighted = highlightId == "m8_folder_watchdog") {
                OneUiToggleRow(
                    title = "Folder Watchdog Auto-Scan",
                    subtitle = "Automatically detect newly added audio files on launch/resume",
                    checked = prefs.skin.folderWatchdogEnabled,
                    onCheckedChange = { enabled -> onUpdateSkin { it.copy(folderWatchdogEnabled = enabled) } }
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(onClick = onRescanLibrary)
                        .padding(vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Rounded.Refresh, contentDescription = null, tint = LocalReadableAccent.current)
                    Spacer(modifier = Modifier.width(10.dp))
                    Text("Rescan Device Audio & Custom Folders", style = MaterialTheme.typography.titleSmall)
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Custom SAF Music Folders", style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                    TextButton(
                        onClick = { safLauncher.launch(null) },
                        modifier = Modifier.testTag("add_saf_folder_button")
                    ) {
                        Icon(Icons.Rounded.CreateNewFolder, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Add")
                    }
                }
                safFolders.forEach { folder ->
                    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Folder, contentDescription = null, tint = LocalReadableAccent.current, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(folder.displayName, style = MaterialTheme.typography.bodyMedium, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                        IconButton(onClick = { onRemoveSafFolder(folder.treeUri) }) {
                            Icon(Icons.Rounded.DeleteOutline, contentDescription = "Remove custom folder", modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }
        }

        item(key = "m8_stats_streak") {
            OneUiSectionHeader("Listening Insights")
            Spacer(modifier = Modifier.height(4.dp))
            OneUiHighlightCard(highlighted = highlightId == "m8_stats_streak") {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    PerfStatPill(String.format("%.1f h", stats.totalMinutesThisMonth / 60.0), "Listened", Modifier.weight(1f))
                    PerfStatPill(stats.totalTracksPlayedThisMonth.toString(), "Plays", Modifier.weight(1f))
                    PerfStatPill("${stats.streakDays}d", "Streak", Modifier.weight(1f))
                }
                if (stats.topArtists.isNotEmpty()) {
                    Text("Top Artists", style = MaterialTheme.typography.titleSmall)
                    stats.topArtists.forEachIndexed { idx, (artist, plays) ->
                        Text("${idx + 1}. $artist · $plays plays", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                if (stats.topTracks.isNotEmpty()) {
                    Text("Most Played Tracks", style = MaterialTheme.typography.titleSmall)
                    stats.topTracks.forEachIndexed { idx, (track, plays) ->
                        Text("${idx + 1}. ${track.title} · $plays plays", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                Button(
                    onClick = onOpenWrapped,
                    shape = RoundedCornerShape(22.dp),
                    modifier = Modifier.fillMaxWidth().testTag("open_wrapped_from_menu8_button")
                ) {
                    Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Open Music Wrapped & Insights")
                }
            }
        }

        item(key = "m8_backup_restore") {
            OneUiSectionHeader("Export, Share & Restore")
            Spacer(modifier = Modifier.height(4.dp))
            OneUiHighlightCard(highlighted = highlightId == "m8_backup_restore") {
                OneUiChipSelectorRow(
                    label = "Backup Scope",
                    options = listOf("Settings Only", "Everything"),
                    selectedIndex = if (exportSettingsOnly) 0 else 1,
                    onSelect = { idx -> exportSettingsOnly = (idx == 0) }
                )
                Text(
                    if (exportSettingsOnly) {
                        "Theme, icons, layout, landscape, audio/EQ, gestures, smart rules & all 100 custom options."
                    } else {
                        "All settings plus playlists, favorites, history, ratings, bookmarks, tags, alarms & folders."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Button(
                    onClick = { onShareBackup(exportSettingsOnly) },
                    shape = RoundedCornerShape(22.dp),
                    modifier = Modifier.fillMaxWidth().testTag("share_backup_button")
                ) {
                    Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(if (exportSettingsOnly) "Share Settings (.json)" else "Share Full Backup (.json)")
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(
                        onClick = {
                            val defaultName = if (exportSettingsOnly) "dark_player_settings.json" else "dark_player_full_backup.json"
                            exportLauncher.launch(defaultName)
                        },
                        shape = RoundedCornerShape(22.dp),
                        modifier = Modifier.weight(1f).testTag("export_backup_button")
                    ) {
                        Icon(Icons.Rounded.Upload, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Save File")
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

        item(key = "m8_guided_tour") {
            OneUiHighlightCard(highlighted = highlightId == "m8_guided_tour") {
                Text("Guided Tour & Audiophile Sandbox", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
                Text(
                    "Walk through the 4 built-in demo tracks, analog DSP warmth, retro deck skins, and karaoke lyrics.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Button(
                    onClick = onOpenGuidedTour,
                    shape = RoundedCornerShape(22.dp),
                    modifier = Modifier.fillMaxWidth().testTag("open_guided_tour_button")
                ) {
                    Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Launch Sandbox Tour")
                }
            }
        }

        item(key = "m8_factory_reset") {
            OneUiHighlightCard(highlighted = highlightId == "m8_factory_reset") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { showFactoryReset = true }
                        .padding(vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Rounded.Restore, contentDescription = null, tint = MaterialTheme.colorScheme.error)
                    Spacer(modifier = Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Restore All Settings to Defaults", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold), color = MaterialTheme.colorScheme.error)
                        Text("Resets themes, layout, gestures & DSP back to clean Samsung One UI", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
    }

    if (showFactoryReset) {
        AlertDialog(
            onDismissRequest = { showFactoryReset = false },
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            title = { Text("Restore All Defaults?") },
            text = { Text("This resets appearance, layout, gestures, and DSP preferences. Your music files, playlists, and favorites remain safe.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        showFactoryReset = false
                        onFactoryResetAll()
                    }
                ) { Text("Restore All", color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = {
                TextButton(onClick = { showFactoryReset = false }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun PerfStatPill(value: String, label: String, modifier: Modifier = Modifier) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.primaryContainer,
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(vertical = 12.dp, horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(value, style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.onPrimaryContainer)
            Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
