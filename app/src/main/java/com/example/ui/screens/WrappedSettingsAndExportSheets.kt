package com.example.ui.screens

import android.graphics.Bitmap
import androidx.compose.foundation.Image
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.IosShare
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.domain.model.PlayCountThreshold
import com.example.domain.model.SpeedTimeMode
import com.example.domain.model.WrappedBackdropSource
import com.example.domain.model.WrappedConfig
import com.example.domain.model.WrappedExportFormat
import com.example.domain.model.WrappedExportRatio
import com.example.domain.model.WrappedFontStyle
import com.example.domain.model.WrappedSlideType
import com.example.domain.model.WrappedSummary
import com.example.domain.model.WrappedThemeOption
import com.example.ui.theme.formatContrastBadge
import com.example.ui.util.WrappedCardExporter
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun WrappedStudioSettingsSheet(
    config: WrappedConfig,
    periodLabel: String,
    hiddenFolders: Set<String>,
    onUpdateWrapped: ((WrappedConfig) -> WrappedConfig) -> Unit,
    onResetPeriod: () -> Unit,
    onDismiss: () -> Unit
) {
    var excludedArtistDraft by remember { mutableStateOf("") }
    var excludedFolderDraft by remember { mutableStateOf("") }
    var showConfirmReset by remember { mutableStateOf(false) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 18.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                "Wrapped Studio & Tracking Rules",
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurface
            )

            // Tracking Controls
            OneUiSectionHeader("Offline Tracking Rules")
            OneUiCard {
                OneUiToggleRow(
                    title = "Enable Playback Tracking",
                    subtitle = "Records listening stats locally in Room (zero cloud)",
                    checked = config.trackingEnabled,
                    onCheckedChange = { onUpdateWrapped { c -> c.copy(trackingEnabled = it) } }
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                OneUiToggleRow(
                    title = "Incognito Session",
                    subtitle = "Temporarily pause recording without deleting history",
                    checked = config.incognitoActive,
                    onCheckedChange = { onUpdateWrapped { c -> c.copy(incognitoActive = it) } }
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Text("Minimum Play Count Threshold", style = MaterialTheme.typography.titleSmall)
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    PlayCountThreshold.entries.forEach { t ->
                        FilterChip(
                            selected = config.playThreshold == t,
                            onClick = { onUpdateWrapped { c -> c.copy(playThreshold = t) } },
                            label = { Text(t.label) }
                        )
                    }
                }
                Text("Playback Speed Time Mode", style = MaterialTheme.typography.titleSmall)
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    SpeedTimeMode.entries.forEach { m ->
                        FilterChip(
                            selected = config.speedTimeMode == m,
                            onClick = { onUpdateWrapped { c -> c.copy(speedTimeMode = m) } },
                            label = { Text(m.label) }
                        )
                    }
                }
                OneUiToggleRow(
                    title = "Include Hidden Folders",
                    subtitle = if (hiddenFolders.isEmpty()) "No hidden folders right now" else "${hiddenFolders.size} hidden folder(s)",
                    checked = config.includeHiddenFolders,
                    onCheckedChange = { onUpdateWrapped { c -> c.copy(includeHiddenFolders = it) } }
                )
                OneUiToggleRow(
                    title = "Include Short Clips",
                    subtitle = "Include audio files shorter than the Library clip threshold",
                    checked = config.includeShortClips,
                    onCheckedChange = { onUpdateWrapped { c -> c.copy(includeShortClips = it) } }
                )
            }

            // Exclusions
            OneUiSectionHeader("Exclude Artists / Folders")
            OneUiCard {
                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(
                        value = excludedArtistDraft,
                        onValueChange = { excludedArtistDraft = it },
                        placeholder = { Text("Artist name to exclude") },
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(
                        onClick = {
                            val name = excludedArtistDraft.trim()
                            if (name.isNotEmpty()) {
                                onUpdateWrapped { c -> c.copy(excludedArtists = c.excludedArtists + name) }
                                excludedArtistDraft = ""
                            }
                        }
                    ) { Icon(Icons.Rounded.Add, contentDescription = "Exclude artist") }
                }
                if (config.excludedArtists.isNotEmpty()) {
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        config.excludedArtists.forEach { artist ->
                            FilterChip(
                                selected = true,
                                onClick = { onUpdateWrapped { c -> c.copy(excludedArtists = c.excludedArtists - artist) } },
                                label = { Text(artist) },
                                trailingIcon = { Icon(Icons.Rounded.Close, contentDescription = null, modifier = Modifier.size(16.dp)) }
                            )
                        }
                    }
                }
                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(
                        value = excludedFolderDraft,
                        onValueChange = { excludedFolderDraft = it },
                        placeholder = { Text("Folder path prefix to exclude") },
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(
                        onClick = {
                            val path = excludedFolderDraft.trim()
                            if (path.isNotEmpty()) {
                                onUpdateWrapped { c -> c.copy(excludedFolders = c.excludedFolders + path) }
                                excludedFolderDraft = ""
                            }
                        }
                    ) { Icon(Icons.Rounded.Add, contentDescription = "Exclude folder") }
                }
                if (config.excludedFolders.isNotEmpty()) {
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        config.excludedFolders.forEach { path ->
                            FilterChip(
                                selected = true,
                                onClick = { onUpdateWrapped { c -> c.copy(excludedFolders = c.excludedFolders - path) } },
                                label = { Text(if (config.privacyMaskPaths) path.substringAfterLast('/').ifBlank { "Folder" } else path) },
                                trailingIcon = { Icon(Icons.Rounded.Close, contentDescription = null, modifier = Modifier.size(16.dp)) }
                            )
                        }
                    }
                }
            }

            // Visual Theme & Backdrop
            OneUiSectionHeader("Visual Theme & Backdrop")
            OneUiCard {
                Text("Wrapped Theme", style = MaterialTheme.typography.titleSmall)
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    WrappedThemeOption.entries.forEach { t ->
                        FilterChip(
                            selected = config.theme == t,
                            onClick = { onUpdateWrapped { c -> c.copy(theme = t) } },
                            label = { Text(t.label) }
                        )
                    }
                }
                Text("Backdrop Source", style = MaterialTheme.typography.titleSmall)
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    WrappedBackdropSource.entries.forEach { b ->
                        FilterChip(
                            selected = config.backdropSource == b,
                            onClick = { onUpdateWrapped { c -> c.copy(backdropSource = b) } },
                            label = { Text(b.label) }
                        )
                    }
                }
                Text("Font Style", style = MaterialTheme.typography.titleSmall)
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    WrappedFontStyle.entries.forEach { f ->
                        FilterChip(
                            selected = config.fontStyle == f,
                            onClick = { onUpdateWrapped { c -> c.copy(fontStyle = f) } },
                            label = { Text(f.label) }
                        )
                    }
                }
                Text("Story Auto-Advance", style = MaterialTheme.typography.titleSmall)
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(0 to "Manual", 4 to "4s", 6 to "6s", 8 to "8s").forEach { (sec, label) ->
                        FilterChip(
                            selected = config.autoAdvanceSec == sec,
                            onClick = { onUpdateWrapped { c -> c.copy(autoAdvanceSec = sec) } },
                            label = { Text(label) }
                        )
                    }
                }
                OneUiToggleRow(
                    title = "Ambient Particles in Story Mode",
                    subtitle = "Automatically disabled in Lightweight or 2–3GB RAM mode",
                    checked = config.enableParticles,
                    onCheckedChange = { onUpdateWrapped { c -> c.copy(enableParticles = it) } }
                )
            }

            // Card Deck Builder
            OneUiSectionHeader("Story Card Deck Builder")
            OneUiCard {
                config.slideOrder.forEachIndexed { idx, slide ->
                    val visible = slide !in config.hiddenSlides
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(
                            onClick = {
                                onUpdateWrapped { c ->
                                    val nextHidden = if (visible) c.hiddenSlides + slide else c.hiddenSlides - slide
                                    c.copy(hiddenSlides = nextHidden)
                                }
                            }
                        ) {
                            Icon(
                                if (visible) Icons.Rounded.Visibility else Icons.Rounded.VisibilityOff,
                                contentDescription = if (visible) "Hide slide" else "Show slide",
                                tint = if (visible) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Text(
                            slide.label,
                            style = MaterialTheme.typography.bodyMedium,
                            color = if (visible) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(
                            enabled = idx > 0,
                            onClick = {
                                onUpdateWrapped { c ->
                                    val mut = c.slideOrder.toMutableList()
                                    val tmp = mut[idx - 1]
                                    mut[idx - 1] = mut[idx]
                                    mut[idx] = tmp
                                    c.copy(slideOrder = mut)
                                }
                            }
                        ) { Icon(Icons.Rounded.ArrowUpward, contentDescription = "Move up", modifier = Modifier.size(18.dp)) }
                        IconButton(
                            enabled = idx < config.slideOrder.lastIndex,
                            onClick = {
                                onUpdateWrapped { c ->
                                    val mut = c.slideOrder.toMutableList()
                                    val tmp = mut[idx + 1]
                                    mut[idx + 1] = mut[idx]
                                    mut[idx] = tmp
                                    c.copy(slideOrder = mut)
                                }
                            }
                        ) { Icon(Icons.Rounded.ArrowDownward, contentDescription = "Move down", modifier = Modifier.size(18.dp)) }
                    }
                }
            }

            // Privacy Masks
            OneUiSectionHeader("Privacy Masks")
            OneUiCard {
                OneUiToggleRow(
                    title = "Blur Play Counts & Minutes",
                    subtitle = "Replaces exact counts with ••• for screenshots",
                    checked = config.privacyBlurCounts,
                    onCheckedChange = { onUpdateWrapped { c -> c.copy(privacyBlurCounts = it) } }
                )
                OneUiToggleRow(
                    title = "Mask Full File Paths",
                    subtitle = "Shows only folder names instead of device paths",
                    checked = config.privacyMaskPaths,
                    onCheckedChange = { onUpdateWrapped { c -> c.copy(privacyMaskPaths = it) } }
                )
                OneUiToggleRow(
                    title = "Show Initials Only",
                    subtitle = "Abbreviates track, album, and artist titles",
                    checked = config.privacyInitialsOnly,
                    onCheckedChange = { onUpdateWrapped { c -> c.copy(privacyInitialsOnly = it) } }
                )
            }

            // Danger zone: Reset selected period
            OutlinedButton(
                onClick = { showConfirmReset = true },
                shape = RoundedCornerShape(22.dp),
                modifier = Modifier.fillMaxWidth().testTag("wrapped_reset_period_button")
            ) {
                Icon(Icons.Rounded.DeleteOutline, contentDescription = null, tint = MaterialTheme.colorScheme.error)
                Spacer(modifier = Modifier.width(6.dp))
                Text("Reset Data for $periodLabel", color = MaterialTheme.colorScheme.error)
            }

            Spacer(modifier = Modifier.height(24.dp))
        }
    }

    if (showConfirmReset) {
        AlertDialog(
            onDismissRequest = { showConfirmReset = false },
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            title = { Text("Reset $periodLabel?") },
            text = { Text("This deletes recorded offline listening sessions in $periodLabel only. Your music files and playlists remain untouched.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        showConfirmReset = false
                        onResetPeriod()
                    }
                ) { Text("Delete Data", color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = {
                TextButton(onClick = { showConfirmReset = false }) { Text("Cancel") }
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun WrappedExportSheet(
    summary: WrappedSummary,
    config: WrappedConfig,
    slide: WrappedSlideType?,
    palette: WrappedPaletteUi,
    customBgUri: String,
    onUpdateWrapped: ((WrappedConfig) -> WrappedConfig) -> Unit,
    onNotify: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var previewBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var isRendering by remember { mutableStateOf(true) }

    val exportPalette = remember(palette) { palette.toExportPalette() }
    val wcagRatio = remember(exportPalette) {
        WrappedCardExporter.contrastRatio(exportPalette.primaryText, exportPalette.cardBg)
    }

    LaunchedEffect(config.exportRatio, config.exportCornerRadiusDp, config.exportWatermark, slide, summary.periodLabel) {
        isRendering = true
        val old = previewBitmap
        val rendered = WrappedCardExporter.renderCardBitmap(
            context = context,
            summary = summary,
            config = config,
            slide = slide,
            palette = exportPalette,
            ratio = config.exportRatio,
            cornerRadiusDp = config.exportCornerRadiusDp,
            includeWatermark = config.exportWatermark,
            customBgUri = customBgUri
        )
        previewBitmap = rendered
        old?.recycle()
        isRendering = false
    }

    DisposableEffect(Unit) {
        onDispose {
            previewBitmap?.recycle()
            previewBitmap = null
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 18.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    "Export Share Card",
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface
                )
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.primaryContainer
                ) {
                    Text(
                        "WCAG ${formatContrastBadge(wcagRatio)}",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }

            // Live Card Preview
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(260.dp),
                contentAlignment = Alignment.Center
            ) {
                val aspect = config.exportRatio.widthPx.toFloat() / config.exportRatio.heightPx.toFloat()
                if (isRendering && previewBitmap == null) {
                    CircularProgressIndicator()
                } else {
                    previewBitmap?.let { bmp ->
                        Image(
                            bitmap = bmp.asImageBitmap(),
                            contentDescription = "Wrapped Share Card Preview",
                            contentScale = ContentScale.Fit,
                            modifier = Modifier
                                .height(250.dp)
                                .aspectRatio(aspect)
                        )
                    }
                }
            }

            Text("Aspect Ratio", style = MaterialTheme.typography.titleSmall)
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                WrappedExportRatio.entries.forEach { r ->
                    FilterChip(
                        selected = config.exportRatio == r,
                        onClick = { onUpdateWrapped { c -> c.copy(exportRatio = r) } },
                        label = { Text(r.label) }
                    )
                }
            }

            Text("File Format", style = MaterialTheme.typography.titleSmall)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                WrappedExportFormat.entries.forEach { f ->
                    FilterChip(
                        selected = config.exportFormat == f,
                        onClick = { onUpdateWrapped { c -> c.copy(exportFormat = f) } },
                        label = { Text(f.label) }
                    )
                }
            }

            OneUiToggleRow(
                title = "Show Subtle Watermark",
                subtitle = "DARK-PLAYER • 100% Offline Listening Insights",
                checked = config.exportWatermark,
                onCheckedChange = { onUpdateWrapped { c -> c.copy(exportWatermark = it) } }
            )

            Text(
                "Corner Radius: ${config.exportCornerRadiusDp.toInt()} dp",
                style = MaterialTheme.typography.titleSmall
            )
            Slider(
                value = config.exportCornerRadiusDp,
                onValueChange = { v -> onUpdateWrapped { c -> c.copy(exportCornerRadiusDp = v) } },
                valueRange = 0f..48f
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    enabled = previewBitmap != null && !isRendering,
                    onClick = {
                        val bmp = previewBitmap ?: return@OutlinedButton
                        scope.launch {
                            val name = "wrapped_${summary.periodLabel}_${System.currentTimeMillis()}"
                            WrappedCardExporter.saveToPictures(context, bmp, config.exportFormat, name)
                                .onSuccess { onNotify("Saved card to Pictures/MusicWrapped") }
                                .onFailure { onNotify("Save failed: ${it.message}") }
                        }
                    },
                    shape = RoundedCornerShape(22.dp),
                    modifier = Modifier.weight(1f).testTag("wrapped_save_card_button")
                ) {
                    Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Save")
                }
                Button(
                    enabled = previewBitmap != null && !isRendering,
                    onClick = {
                        val bmp = previewBitmap ?: return@Button
                        scope.launch {
                            val name = "wrapped_share_${summary.periodLabel}"
                            WrappedCardExporter.writeTempShareUri(context, bmp, config.exportFormat, name)
                                .onSuccess { uri ->
                                    WrappedCardExporter.launchShareSheet(
                                        context,
                                        uri,
                                        config.exportFormat.mimeType,
                                        "Music Wrapped • ${summary.periodLabel}"
                                    )
                                }
                                .onFailure { onNotify("Share failed: ${it.message}") }
                        }
                    },
                    shape = RoundedCornerShape(22.dp),
                    modifier = Modifier.weight(1f).testTag("wrapped_share_card_button")
                ) {
                    Icon(Icons.Rounded.IosShare, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Share")
                }
            }

            Spacer(modifier = Modifier.height(22.dp))
        }
    }
}

@Composable
private fun OneUiCard(content: @Composable () -> Unit) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            content()
        }
    }
}
