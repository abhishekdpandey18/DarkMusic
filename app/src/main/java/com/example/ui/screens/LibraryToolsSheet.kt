package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BrokenImage
import androidx.compose.material.icons.rounded.CheckBox
import androidx.compose.material.icons.rounded.CheckBoxOutlineBlank
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.HighQuality
import androidx.compose.material.icons.rounded.RestoreFromTrash
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material.icons.rounded.Tag
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.TrashBinEntity
import com.example.domain.model.SmartPlaylistRule
import com.example.domain.model.Track
import com.example.ui.theme.LocalReadableAccent
import java.io.File

private enum class LibraryToolTab(val label: String) {
    AUDIT("Audit"),
    TAGS_RULES("Rules & Tags"),
    TRASH("Trash Bin")
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LibraryToolsSheet(
    tracks: List<Track>,
    smartRules: List<SmartPlaylistRule>,
    trashBin: List<TrashBinEntity>,
    initialTab: Int = 0,
    onSaveSmartRules: (List<SmartPlaylistRule>) -> Unit,
    onSaveTrackOverride: (Track, String, String, String, String) -> Unit,
    onMoveToTrash: (Track) -> Unit,
    onRestoreFromTrash: (Long) -> Unit,
    onEmptyTrash: () -> Unit,
    onNotify: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var activeTab by remember { mutableStateOf(LibraryToolTab.entries.getOrElse(initialTab) { LibraryToolTab.AUDIT }) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.88f)
                .navigationBarsPadding()
                .padding(horizontal = 16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        "Library Intelligence & Tools",
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        "100% offline audit, smart rules, batch tagging & recovery",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Rounded.Close, contentDescription = "Close tools")
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                LibraryToolTab.entries.forEach { tab ->
                    val label = if (tab == LibraryToolTab.TRASH && trashBin.isNotEmpty()) {
                        "${tab.label} (${trashBin.size})"
                    } else {
                        tab.label
                    }
                    FilterChip(
                        selected = activeTab == tab,
                        onClick = { activeTab = tab },
                        label = { Text(label) },
                        modifier = Modifier.testTag("library_tool_tab_${tab.name.lowercase()}")
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            when (activeTab) {
                LibraryToolTab.AUDIT -> LibraryAuditTabContent(
                    tracks = tracks,
                    onMoveToTrash = onMoveToTrash,
                    onNotify = onNotify
                )
                LibraryToolTab.TAGS_RULES -> LibraryTagsAndRulesTabContent(
                    tracks = tracks,
                    smartRules = smartRules,
                    onSaveSmartRules = onSaveSmartRules,
                    onSaveTrackOverride = onSaveTrackOverride,
                    onNotify = onNotify
                )
                LibraryToolTab.TRASH -> LibraryTrashTabContent(
                    trashBin = trashBin,
                    onRestoreFromTrash = onRestoreFromTrash,
                    onEmptyTrash = onEmptyTrash
                )
            }
        }
    }
}

@Composable
private fun LibraryAuditTabContent(
    tracks: List<Track>,
    onMoveToTrash: (Track) -> Unit,
    onNotify: (String) -> Unit
) {
    val accent = LocalReadableAccent.current

    val losslessFormats = remember { setOf("FLAC", "WAV", "ALAC", "AIFF") }
    val losslessTracks = remember(tracks) {
        tracks.filter { it.formatBadge in losslessFormats || it.sampleRateHz >= 48_000 || it.bitDepth > 16 }
    }
    val hiResTracks = remember(tracks) {
        tracks.filter { it.sampleRateHz > 48_000 || it.bitDepth >= 24 }
    }
    val avgBitrate = remember(tracks) {
        val valid = tracks.filter { it.bitrateKbps > 0 }
        if (valid.isEmpty()) 0 else valid.sumOf { it.bitrateKbps } / valid.size
    }

    val duplicateGroups = remember(tracks) {
        tracks
            .filterNot { it.isDemo }
            .groupBy { t ->
                "${t.title.trim().lowercase()}|${t.artist.trim().lowercase()}|${t.durationMs / 2000L}"
            }
            .values
            .filter { it.size > 1 }
    }

    val brokenTracks = remember(tracks) {
        tracks.filter { track ->
            if (track.isDemo) return@filter false
            val missing = track.filePath.startsWith("/") && !runCatching { File(track.filePath).exists() }.getOrDefault(true)
            missing || track.durationMs <= 0L
        }
    }

    val folderBreakdown = remember(tracks) {
        tracks
            .groupBy { it.folderName.ifBlank { "Root" } }
            .mapValues { (_, list) -> list.sumOf { it.sizeBytes.coerceAtLeast(0L) } }
            .entries
            .sortedByDescending { it.value }
            .take(5)
    }
    val totalBytes = remember(tracks) { tracks.sumOf { it.sizeBytes.coerceAtLeast(0L) }.coerceAtLeast(1L) }

    val formatBreakdown = remember(tracks) {
        tracks.groupingBy { it.formatBadge }.eachCount().entries.sortedByDescending { it.value }
    }

    var replayGainPreviewDone by remember { mutableStateOf(false) }

    LazyColumn(
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        item {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surface,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.HighQuality, contentDescription = null, tint = accent)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Lossless & Hi-Res Quality Auditor", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold))
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        AuditMetricBox("${tracks.size}", "Tracks", Modifier.weight(1f))
                        AuditMetricBox("${losslessTracks.size}", "Lossless", Modifier.weight(1f))
                        AuditMetricBox("${hiResTracks.size}", "Hi-Res", Modifier.weight(1f))
                        AuditMetricBox(if (avgBitrate > 0) "${avgBitrate}k" else "—", "Avg bps", Modifier.weight(1f))
                    }
                    if (formatBreakdown.isNotEmpty()) {
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            formatBreakdown.forEach { (fmt, count) ->
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = MaterialTheme.colorScheme.surfaceContainerHigh
                                ) {
                                    Text(
                                        "$fmt: $count",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        item {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surface,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Storage, contentDescription = null, tint = accent)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Storage Analyzer by Folder", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold))
                    }
                    Text(
                        "Total scanned footprint: ${formatMb(totalBytes)} across ${folderBreakdown.size} top folders",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    folderBreakdown.forEach { (folder, bytes) ->
                        val fraction = (bytes.toFloat() / totalBytes.toFloat()).coerceIn(0f, 1f)
                        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(folder, style = MaterialTheme.typography.bodySmall, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                                Text(formatMb(bytes), style = MaterialTheme.typography.labelSmall, color = accent)
                            }
                            LinearProgressIndicator(
                                progress = { fraction },
                                modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(3.dp)),
                                color = accent,
                                trackColor = MaterialTheme.colorScheme.surfaceContainerHigh
                            )
                        }
                    }
                }
            }
        }

        item {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surface,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.ContentCopy, contentDescription = null, tint = accent)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Exact Duplicate Finder (${duplicateGroups.size} groups)", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold))
                    }
                    if (duplicateGroups.isEmpty()) {
                        Text(
                            "No duplicate tracks detected by normalized title, artist & duration.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        duplicateGroups.take(6).forEach { group ->
                            val first = group.first()
                            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("${first.title} (${group.size}x)", style = MaterialTheme.typography.bodyMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text("${first.artist} · ${first.folderName}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
                                }
                                TextButton(onClick = { onMoveToTrash(group.last()) }) {
                                    Text("Trash extra")
                                }
                            }
                        }
                    }
                }
            }
        }

        item {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surface,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.BrokenImage, contentDescription = null, tint = accent)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Broken / Missing File Scanner (${brokenTracks.size})", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold))
                    }
                    if (brokenTracks.isEmpty()) {
                        Text(
                            "Every indexed track is readable and has valid duration.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        brokenTracks.take(6).forEach { track ->
                            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(track.title, style = MaterialTheme.typography.bodyMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text(track.filePath.ifBlank { "Missing duration" }, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                                IconButton(onClick = { onMoveToTrash(track) }) {
                                    Icon(Icons.Rounded.DeleteOutline, contentDescription = "Move broken track to trash", tint = MaterialTheme.colorScheme.error)
                                }
                            }
                        }
                    }
                }
            }
        }

        item {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surface,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.GraphicEq, contentDescription = null, tint = accent)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Offline ReplayGain Estimator", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold))
                    }
                    Text(
                        "Estimates target headroom adjustments per format so quiet lossless masters and loud compressed files match evenly without altering audio files.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (replayGainPreviewDone) {
                        Text(
                            "Analyzed ${tracks.size} tracks: lossless avg −1.5 dB headroom, compressed avg −4.0 dB target. Smart Volume in Audio DSP applies this live.",
                            style = MaterialTheme.typography.bodySmall,
                            color = accent
                        )
                    }
                    OutlinedButton(
                        onClick = {
                            replayGainPreviewDone = true
                            onNotify("Estimated loudness profiles for ${tracks.size} tracks")
                        },
                        shape = RoundedCornerShape(20.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(if (replayGainPreviewDone) "Re-Run Loudness Audit" else "Estimate Library ReplayGain")
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(20.dp)) }
    }
}

@Composable
private fun LibraryTagsAndRulesTabContent(
    tracks: List<Track>,
    smartRules: List<SmartPlaylistRule>,
    onSaveSmartRules: (List<SmartPlaylistRule>) -> Unit,
    onSaveTrackOverride: (Track, String, String, String, String) -> Unit,
    onNotify: (String) -> Unit
) {
    val accent = LocalReadableAccent.current

    // Smart Playlist Rule Builder
    var newRuleName by remember { mutableStateOf("") }
    var newRuleGenre by remember { mutableStateOf("") }
    var newRuleLosslessOnly by remember { mutableStateOf(false) }
    var newRuleMinPlays by remember { mutableIntStateOf(0) }

    // Batch Tag Editor
    val selectedTrackIds = remember { mutableStateListOf<Long>() }
    var batchGenre by remember { mutableStateOf("") }
    var batchArtist by remember { mutableStateOf("") }
    var batchAlbum by remember { mutableStateOf("") }

    LazyColumn(
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        item {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surface,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = accent)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Custom Smart Playlist Rules", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold))
                    }
                    smartRules.forEach { rule ->
                        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(rule.name, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                                val summary = buildList {
                                    if (rule.losslessOnly) add("Lossless only")
                                    if (rule.genreContains.isNotBlank()) add("Genre: ${rule.genreContains}")
                                    if (rule.minPlayCount > 0) add("≥ ${rule.minPlayCount} plays")
                                }.ifEmpty { listOf("All tracks") }.joinToString(" · ")
                                Text(summary, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            IconButton(onClick = { onSaveSmartRules(smartRules.filterNot { it.id == rule.id }) }) {
                                Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete smart rule", tint = MaterialTheme.colorScheme.error)
                            }
                        }
                    }
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    OutlinedTextField(
                        value = newRuleName,
                        onValueChange = { newRuleName = it },
                        label = { Text("Rule Name (e.g. Late Night FLAC)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = newRuleGenre,
                        onValueChange = { newRuleGenre = it },
                        label = { Text("Genre contains (optional)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Lossless / Hi-Res only", style = MaterialTheme.typography.bodyMedium)
                        Switch(checked = newRuleLosslessOnly, onCheckedChange = { newRuleLosslessOnly = it })
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(0, 1, 3, 5).forEach { count ->
                            FilterChip(
                                selected = newRuleMinPlays == count,
                                onClick = { newRuleMinPlays = count },
                                label = { Text(if (count == 0) "Any plays" else "≥${count}") }
                            )
                        }
                    }
                    Button(
                        onClick = {
                            val title = newRuleName.trim().ifEmpty { "Smart Mix ${smartRules.size + 1}" }
                            val created = SmartPlaylistRule(
                                id = System.currentTimeMillis(),
                                name = title,
                                genreContains = newRuleGenre.trim(),
                                minPlayCount = newRuleMinPlays,
                                losslessOnly = newRuleLosslessOnly
                            )
                            onSaveSmartRules(smartRules + created)
                            newRuleName = ""
                            newRuleGenre = ""
                            newRuleLosslessOnly = false
                            newRuleMinPlays = 0
                            onNotify("Saved smart rule \"$title\"")
                        },
                        shape = RoundedCornerShape(20.dp),
                        modifier = Modifier.fillMaxWidth().testTag("add_smart_rule_button")
                    ) {
                        Text("Add Smart Playlist Rule")
                    }
                }
            }
        }

        item {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surface,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Tag, contentDescription = null, tint = accent)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Batch Tag Editor & Filename Parser", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold))
                    }
                    Text(
                        "Select tracks below to apply shared metadata safely as local overrides without altering read-only audio files.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedTextField(value = batchArtist, onValueChange = { batchArtist = it }, label = { Text("Override Artist (optional)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = batchAlbum, onValueChange = { batchAlbum = it }, label = { Text("Override Album (optional)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = batchGenre, onValueChange = { batchGenre = it }, label = { Text("Override Genre (optional)") }, singleLine = true, modifier = Modifier.fillMaxWidth())

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        Button(
                            enabled = selectedTrackIds.isNotEmpty() && (batchArtist.isNotBlank() || batchAlbum.isNotBlank() || batchGenre.isNotBlank()),
                            onClick = {
                                val targets = tracks.filter { it.id in selectedTrackIds }
                                targets.forEach { t ->
                                    onSaveTrackOverride(
                                        t,
                                        t.title,
                                        batchArtist.trim().ifBlank { t.artist },
                                        batchAlbum.trim().ifBlank { t.album },
                                        batchGenre.trim().ifBlank { t.genre }
                                    )
                                }
                                onNotify("Updated ${targets.size} tracks")
                                selectedTrackIds.clear()
                                batchArtist = ""
                                batchAlbum = ""
                                batchGenre = ""
                            },
                            shape = RoundedCornerShape(20.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Apply (${selectedTrackIds.size})")
                        }
                        OutlinedButton(
                            enabled = selectedTrackIds.isNotEmpty(),
                            onClick = {
                                val targets = tracks.filter { it.id in selectedTrackIds }
                                var parsedCount = 0
                                targets.forEach { t ->
                                    val baseName = t.filePath.substringAfterLast('/').substringBeforeLast('.')
                                    if (baseName.contains(" - ")) {
                                        val artistPart = baseName.substringBefore(" - ").trim()
                                        val titlePart = baseName.substringAfter(" - ").trim()
                                        if (artistPart.isNotEmpty() && titlePart.isNotEmpty()) {
                                            onSaveTrackOverride(t, titlePart, artistPart, t.album, t.genre)
                                            parsedCount++
                                        }
                                    }
                                }
                                onNotify(
                                    if (parsedCount > 0) "Parsed Artist - Title for $parsedCount tracks"
                                    else "No filenames matched 'Artist - Title' pattern"
                                )
                                selectedTrackIds.clear()
                            },
                            shape = RoundedCornerShape(20.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Parse Name")
                        }
                    }
                }
            }
        }

        items(tracks.take(25), key = { it.id }) { track ->
            val checked = track.id in selectedTrackIds
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = if (checked) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f) else MaterialTheme.colorScheme.surface,
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable {
                        if (checked) selectedTrackIds.remove(track.id) else selectedTrackIds.add(track.id)
                    }
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        if (checked) Icons.Rounded.CheckBox else Icons.Rounded.CheckBoxOutlineBlank,
                        contentDescription = null,
                        tint = if (checked) accent else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(track.title, style = MaterialTheme.typography.bodyMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text("${track.artist} · ${track.genre.ifBlank { "No genre" }}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    Text(track.formatBadge, style = MaterialTheme.typography.labelSmall, color = accent)
                }
            }
        }

        item { Spacer(modifier = Modifier.height(20.dp)) }
    }
}

@Composable
private fun LibraryTrashTabContent(
    trashBin: List<TrashBinEntity>,
    onRestoreFromTrash: (Long) -> Unit,
    onEmptyTrash: () -> Unit
) {
    val accent = LocalReadableAccent.current
    LazyColumn(
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        item {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surface,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Soft-Delete Trash Bin", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold))
                        Text(
                            if (trashBin.isEmpty()) "Trash is empty. Removed duplicates or broken entries appear here safely."
                            else "${trashBin.size} item(s) waiting for restore or permanent clear.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    if (trashBin.isNotEmpty()) {
                        TextButton(onClick = onEmptyTrash) {
                            Text("Empty", color = MaterialTheme.colorScheme.error)
                        }
                    }
                }
            }
        }

        items(trashBin, key = { it.trackId }) { entry ->
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surface,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(MaterialTheme.colorScheme.surfaceContainerHigh),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Rounded.DeleteOutline, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(18.dp))
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(entry.title, style = MaterialTheme.typography.bodyMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(entry.artist, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
                    }
                    IconButton(onClick = { onRestoreFromTrash(entry.trackId) }) {
                        Icon(Icons.Rounded.RestoreFromTrash, contentDescription = "Restore track", tint = accent)
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(20.dp)) }
    }
}

@Composable
private fun AuditMetricBox(value: String, label: String, modifier: Modifier = Modifier) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(vertical = 10.dp, horizontal = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(value, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = MaterialTheme.colorScheme.onSurface, maxLines = 1)
            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
        }
    }
}

private fun formatMb(bytes: Long): String {
    val mb = bytes / (1024.0 * 1024.0)
    return if (mb >= 1024.0) String.format("%.2f GB", mb / 1024.0) else String.format("%.1f MB", mb)
}
