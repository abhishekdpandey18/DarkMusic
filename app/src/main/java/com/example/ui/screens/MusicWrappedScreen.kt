package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.IosShare
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DateRangePicker
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDateRangePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.domain.model.AppPreferences
import com.example.domain.model.RankedWrappedItem
import com.example.domain.model.ShareBreakdownItem
import com.example.domain.model.WrappedBackdropSource
import com.example.domain.model.WrappedConfig
import com.example.domain.model.WrappedPeriod
import com.example.domain.model.WrappedPeriodType
import com.example.domain.model.WrappedSlideType
import com.example.domain.model.WrappedSummary
import com.example.domain.model.formatDurationHms
import com.example.domain.model.formatShortHour
import com.example.domain.model.maskIfInitials
import com.example.ui.components.AlbumArtImage
import com.example.ui.components.CustomGalleryBackdropLayer
import com.example.ui.theme.ensureReadableOn
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MusicWrappedScreen(
    prefs: AppPreferences,
    period: WrappedPeriod,
    summary: WrappedSummary,
    isLoading: Boolean,
    availableYears: List<Int>,
    hiddenFolders: Set<String>,
    albumAccent: Color?,
    onBack: () -> Unit,
    onSelectPeriod: (WrappedPeriod) -> Unit,
    onUpdateWrapped: ((WrappedConfig) -> WrappedConfig) -> Unit,
    onResetPeriod: (WrappedPeriod) -> Unit,
    onRefresh: () -> Unit,
    onNotify: (String) -> Unit
) {
    val cfg = prefs.wrapped
    val palette = rememberWrappedPalette(cfg, albumAccent)
    val allowRealTimeBlur = !prefs.lightweightMode && prefs.ramTier.allowRealTimeBlur

    var showStory by remember { mutableStateOf(false) }
    var showStudioSettings by remember { mutableStateOf(false) }
    var showExportSheet by remember { mutableStateOf(false) }
    var exportSlideTarget by remember { mutableStateOf<WrappedSlideType?>(null) }
    var showCustomRangeDialog by remember { mutableStateOf(false) }
    var showYearPicker by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) { onRefresh() }
    BackHandler(enabled = !showStory && !showStudioSettings && !showExportSheet) { onBack() }

    val maskNum: (String) -> String = { if (cfg.privacyBlurCounts) "•••" else it }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(palette.bgTop, palette.bgBottom)))
    ) {
        if (cfg.backdropSource == WrappedBackdropSource.GALLERY_BG && prefs.skin.customBgUri.isNotBlank()) {
            CustomGalleryBackdropLayer(
                skin = prefs.skin,
                allowRealTimeBlur = allowRealTimeBlur,
                dimBaseColor = palette.bgTop
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(palette.bgTop.copy(alpha = if (palette.isLightBg) 0.72f else 0.70f))
            )
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
        ) {
            // Top bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack, modifier = Modifier.testTag("wrapped_back_button")) {
                    Icon(
                        Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Back",
                        tint = palette.primaryText
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        "Listening Stats & Wrapped",
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontWeight = FontWeight.Bold,
                            fontFamily = palette.fontFamily
                        ),
                        color = palette.primaryText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        if (cfg.incognitoActive) "Incognito active · playback not recorded"
                        else "100% offline • Zero cloud telemetry",
                        style = MaterialTheme.typography.bodySmall,
                        color = if (cfg.incognitoActive) palette.accent else palette.secondaryText
                    )
                }
                IconButton(
                    onClick = { onUpdateWrapped { it.copy(incognitoActive = !it.incognitoActive) } },
                    modifier = Modifier.testTag("wrapped_incognito_toggle")
                ) {
                    Icon(
                        Icons.Rounded.VisibilityOff,
                        contentDescription = if (cfg.incognitoActive) "Disable Incognito" else "Enable Incognito",
                        tint = if (cfg.incognitoActive) palette.accent else palette.secondaryText
                    )
                }
                IconButton(
                    onClick = {
                        exportSlideTarget = null
                        showExportSheet = true
                    },
                    modifier = Modifier.testTag("wrapped_export_button")
                ) {
                    Icon(
                        Icons.Rounded.IosShare,
                        contentDescription = "Export Share Card",
                        tint = palette.primaryText
                    )
                }
                IconButton(
                    onClick = { showStudioSettings = true },
                    modifier = Modifier.testTag("wrapped_settings_button")
                ) {
                    Icon(
                        Icons.Rounded.Tune,
                        contentDescription = "Wrapped Settings",
                        tint = palette.primaryText
                    )
                }
            }

            if (isLoading) {
                LinearProgressIndicator(
                    modifier = Modifier.fillMaxWidth(),
                    color = palette.accent,
                    trackColor = palette.cardBg
                )
            }

            LazyColumn(
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                // Period switcher
                item(key = "period_bar") {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            WrappedPeriodType.entries.forEach { pType ->
                                val selected = period.type == pType
                                FilterChip(
                                    selected = selected,
                                    onClick = {
                                        if (pType == WrappedPeriodType.CUSTOM) {
                                            showCustomRangeDialog = true
                                        } else {
                                            onSelectPeriod(period.copy(type = pType))
                                        }
                                    },
                                    label = { Text(pType.label) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = palette.accent,
                                        selectedLabelColor = ensureReadableOn(palette.accent),
                                        labelColor = palette.primaryText
                                    ),
                                    modifier = Modifier.testTag("wrapped_period_${pType.name.lowercase()}")
                                )
                            }
                        }

                        if (period.type == WrappedPeriodType.MONTHLY || period.type == WrappedPeriodType.YEARLY) {
                            Surface(
                                shape = RoundedCornerShape(18.dp),
                                color = palette.cardBg,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 6.dp, vertical = 2.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    IconButton(
                                        onClick = {
                                            val next = if (period.type == WrappedPeriodType.MONTHLY) {
                                                val cal = Calendar.getInstance().apply {
                                                    set(period.year, period.monthZeroBased, 1)
                                                    add(Calendar.MONTH, -1)
                                                }
                                                period.copy(year = cal.get(Calendar.YEAR), monthZeroBased = cal.get(Calendar.MONTH))
                                            } else {
                                                period.copy(year = period.year - 1)
                                            }
                                            onSelectPeriod(next)
                                        },
                                        modifier = Modifier.testTag("wrapped_prev_period")
                                    ) {
                                        Icon(Icons.Rounded.ChevronLeft, contentDescription = "Previous period", tint = palette.primaryText)
                                    }
                                    Text(
                                        text = summary.periodLabel.ifBlank {
                                            if (period.type == WrappedPeriodType.YEARLY) period.year.toString()
                                            else SimpleDateFormat("MMM yyyy", Locale.getDefault()).format(
                                                Calendar.getInstance().apply { set(period.year, period.monthZeroBased, 1) }.time
                                            )
                                        },
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                                        color = palette.primaryText,
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(12.dp))
                                            .clickable { if (period.type == WrappedPeriodType.YEARLY) showYearPicker = true }
                                            .padding(horizontal = 12.dp, vertical = 8.dp)
                                    )
                                    IconButton(
                                        onClick = {
                                            val next = if (period.type == WrappedPeriodType.MONTHLY) {
                                                val cal = Calendar.getInstance().apply {
                                                    set(period.year, period.monthZeroBased, 1)
                                                    add(Calendar.MONTH, 1)
                                                }
                                                period.copy(year = cal.get(Calendar.YEAR), monthZeroBased = cal.get(Calendar.MONTH))
                                            } else {
                                                period.copy(year = period.year + 1)
                                            }
                                            onSelectPeriod(next)
                                        },
                                        modifier = Modifier.testTag("wrapped_next_period")
                                    ) {
                                        Icon(Icons.Rounded.ChevronRight, contentDescription = "Next period", tint = palette.primaryText)
                                    }
                                }
                            }
                        }
                    }
                }

                // Hero Listening Time + Play Story Mode button
                item(key = "hero_card") {
                    Surface(
                        shape = RoundedCornerShape(24.dp),
                        color = palette.cardBg,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(20.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = palette.accent.copy(alpha = 0.16f)
                                ) {
                                    Text(
                                        text = summary.periodLabel.ifBlank { "Listening Recap" },
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                        color = palette.accent,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                    )
                                }
                                summary.deltaPercent?.let { delta ->
                                    val sign = if (delta >= 0) "+" else ""
                                    Text(
                                        text = "$sign$delta% vs prev",
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                        color = palette.accent
                                    )
                                }
                            }

                            Text(
                                text = maskNum(formatDurationHms(summary.totalMs)),
                                style = MaterialTheme.typography.displaySmall.copy(
                                    fontWeight = FontWeight.Bold,
                                    fontFamily = palette.fontFamily
                                ),
                                color = palette.primaryText
                            )

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                WrappedMiniStat(maskNum(summary.totalPlays.toString()), "Plays", palette, Modifier.weight(1f))
                                WrappedMiniStat(maskNum(summary.uniqueTracks.toString()), "Unique Tracks", palette, Modifier.weight(1f))
                                WrappedMiniStat("${summary.activeDays}d", "Active Days", palette, Modifier.weight(1f))
                            }

                            Button(
                                onClick = { showStory = true },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = palette.accent,
                                    contentColor = ensureReadableOn(palette.accent)
                                ),
                                shape = RoundedCornerShape(22.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(50.dp)
                                    .testTag("wrapped_play_story_button")
                            ) {
                                Icon(Icons.Rounded.PlayArrow, contentDescription = null)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Play Story Mode", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold))
                            }
                        }
                    }
                }

                if (summary.sessionCount == 0 && !isLoading) {
                    item(key = "empty_state") {
                        Surface(
                            shape = RoundedCornerShape(22.dp),
                            color = palette.cardBg,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    Icons.Rounded.AutoAwesome,
                                    contentDescription = null,
                                    tint = palette.accent,
                                    modifier = Modifier.size(36.dp)
                                )
                                Text(
                                    "No sessions recorded yet for ${summary.periodLabel}",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = palette.primaryText
                                )
                                Text(
                                    "Listen to any track in DARK-PLAYER to automatically build your offline stats—or import a JSON backup from Wrapped Settings.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = palette.secondaryText
                                )
                            }
                        }
                    }
                } else {
                    // Top Tracks
                    if (summary.topTracks.isNotEmpty()) {
                        item(key = "top_tracks") {
                            WrappedRankedCard(
                                title = "Top Tracks",
                                items = summary.topTracks.take(5),
                                palette = palette,
                                config = cfg,
                                onShare = {
                                    exportSlideTarget = WrappedSlideType.TOP_TRACKS
                                    showExportSheet = true
                                }
                            )
                        }
                    }

                    // Top Artists w/ mini cover grid
                    if (summary.topArtists.isNotEmpty()) {
                        item(key = "top_artists") {
                            WrappedCoverGridCard(
                                title = "Top Artists",
                                items = summary.topArtists.take(4),
                                palette = palette,
                                config = cfg,
                                onShare = {
                                    exportSlideTarget = WrappedSlideType.TOP_ARTISTS
                                    showExportSheet = true
                                }
                            )
                        }
                    }

                    // Top Albums & Genres
                    if (summary.topAlbums.isNotEmpty() || summary.topGenres.isNotEmpty()) {
                        item(key = "albums_genres") {
                            WrappedAlbumsGenresCard(
                                albums = summary.topAlbums.take(4),
                                genres = summary.topGenres.take(5),
                                palette = palette,
                                config = cfg
                            )
                        }
                    }

                    // Audiophile Format & Output Route
                    item(key = "audiophile_breakdown") {
                        WrappedSectionCard(
                            title = "Format & Output Route",
                            icon = Icons.Rounded.GraphicEq,
                            palette = palette,
                            onShare = {
                                exportSlideTarget = WrappedSlideType.AUDIOPHILE_FORMAT
                                showExportSheet = true
                            }
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                WrappedMiniStat(
                                    String.format("%.0f%%", summary.losslessSharePct),
                                    "Lossless",
                                    palette,
                                    Modifier.weight(1f)
                                )
                                WrappedMiniStat(
                                    if (summary.avgBitrateKbps > 0) "${summary.avgBitrateKbps}" else "—",
                                    "Avg kbps",
                                    palette,
                                    Modifier.weight(1f)
                                )
                                WrappedMiniStat(
                                    summary.topOutputRoute,
                                    "Top Output",
                                    palette,
                                    Modifier.weight(1f)
                                )
                            }
                            if (summary.formatBreakdown.isNotEmpty()) {
                                Text("Formats", style = MaterialTheme.typography.titleSmall, color = palette.primaryText)
                                summary.formatBreakdown.take(4).forEach { item ->
                                    WrappedShareBarRow(item, palette)
                                }
                            }
                            if (summary.outputRouteBreakdown.isNotEmpty()) {
                                Spacer(modifier = Modifier.height(4.dp))
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Rounded.Headphones, contentDescription = null, tint = palette.accent, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Output Devices", style = MaterialTheme.typography.titleSmall, color = palette.primaryText)
                                }
                                summary.outputRouteBreakdown.forEach { item ->
                                    WrappedShareBarRow(item, palette)
                                }
                            }
                        }
                    }

                    // Time-of-Day 24h Histogram & Streaks
                    item(key = "time_streaks") {
                        WrappedSectionCard(
                            title = "Peak Hour & Streaks",
                            icon = Icons.Rounded.Schedule,
                            palette = palette,
                            onShare = {
                                exportSlideTarget = WrappedSlideType.TIME_STREAKS
                                showExportSheet = true
                            }
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                WrappedMiniStat(formatShortHour(summary.peakHour), "Peak Hour", palette, Modifier.weight(1f))
                                WrappedMiniStat("${summary.longestStreakDays}d", "Best Streak", palette, Modifier.weight(1f))
                                WrappedMiniStat("${summary.activeDays}d", "Active Days", palette, Modifier.weight(1f))
                            }
                            HourlyListeningHistogram(
                                hourlyMs = summary.hourlyMs,
                                accent = palette.accent,
                                trackColor = palette.bgBottom.copy(alpha = 0.55f),
                                labelColor = palette.secondaryText
                            )
                            val totalSplit = (summary.weekdayMs + summary.weekendMs).coerceAtLeast(1L)
                            val wkPct = ((summary.weekdayMs * 100f) / totalSplit).toInt()
                            val wePct = 100 - wkPct
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("Weekdays: $wkPct%", style = MaterialTheme.typography.bodySmall, color = palette.secondaryText)
                                Text("Weekends: $wePct%", style = MaterialTheme.typography.bodySmall, color = palette.secondaryText)
                            }
                            LinearProgressIndicator(
                                progress = { (wkPct / 100f).coerceIn(0f, 1f) },
                                color = palette.accent,
                                trackColor = palette.secondaryText.copy(alpha = 0.25f),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(8.dp)
                                    .clip(RoundedCornerShape(4.dp))
                            )
                        }
                    }

                    // Loyalty & Discovery
                    item(key = "loyalty_discovery") {
                        WrappedSectionCard(
                            title = "Loyalty & Discovery",
                            icon = Icons.Rounded.LocalFireDepartment,
                            palette = palette
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                WrappedMiniStat(
                                    String.format("%.0f%%", summary.discoveryRatePct),
                                    "Discovery",
                                    palette,
                                    Modifier.weight(1f)
                                )
                                WrappedMiniStat(
                                    maskNum(summary.newTracksCount.toString()),
                                    "New Tracks",
                                    palette,
                                    Modifier.weight(1f)
                                )
                                WrappedMiniStat(
                                    maskNum(summary.repeatTracksCount.toString()),
                                    "Repeats",
                                    palette,
                                    Modifier.weight(1f)
                                )
                            }
                            if (summary.mostReplayedSingleDayCount > 0) {
                                Surface(
                                    shape = RoundedCornerShape(16.dp),
                                    color = palette.accent.copy(alpha = 0.14f),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier.padding(14.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(Icons.Rounded.Repeat, contentDescription = null, tint = palette.accent)
                                        Spacer(modifier = Modifier.width(10.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text("Most Replayed in One Day", style = MaterialTheme.typography.labelSmall, color = palette.accent)
                                            Text(
                                                maskIfInitials(summary.mostReplayedSingleDayTitle, cfg.privacyInitialsOnly),
                                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                                color = palette.primaryText,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                "${maskIfInitials(summary.mostReplayedSingleDayArtist, cfg.privacyInitialsOnly)} · ${maskNum("${summary.mostReplayedSingleDayCount}x")}",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = palette.secondaryText
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Bottom quick actions
                item(key = "footer_actions") {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                exportSlideTarget = null
                                showExportSheet = true
                            },
                            shape = RoundedCornerShape(22.dp),
                            modifier = Modifier.weight(1f).testTag("wrapped_footer_export")
                        ) {
                            Icon(Icons.Rounded.IosShare, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Share Card")
                        }
                        OutlinedButton(
                            onClick = { showStudioSettings = true },
                            shape = RoundedCornerShape(22.dp),
                            modifier = Modifier.weight(1f).testTag("wrapped_footer_settings")
                        ) {
                            Icon(Icons.Rounded.Tune, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Customize")
                        }
                    }
                    Spacer(modifier = Modifier.height(20.dp))
                }
            }
        }
    }

    if (showStory) {
        WrappedStoryScreen(
            prefs = prefs,
            summary = summary,
            palette = palette,
            onClose = { showStory = false },
            onShareSlide = { slide ->
                exportSlideTarget = slide
                showExportSheet = true
            }
        )
    }

    if (showStudioSettings) {
        WrappedStudioSettingsSheet(
            config = cfg,
            periodLabel = summary.periodLabel.ifBlank { period.type.label },
            hiddenFolders = hiddenFolders,
            onUpdateWrapped = onUpdateWrapped,
            onResetPeriod = {
                onResetPeriod(period)
                showStudioSettings = false
            },
            onDismiss = { showStudioSettings = false }
        )
    }

    if (showExportSheet) {
        WrappedExportSheet(
            summary = summary,
            config = cfg,
            slide = exportSlideTarget,
            palette = palette,
            customBgUri = prefs.skin.customBgUri,
            onUpdateWrapped = onUpdateWrapped,
            onNotify = onNotify,
            onDismiss = { showExportSheet = false }
        )
    }

    if (showYearPicker) {
        AlertDialog(
            onDismissRequest = { showYearPicker = false },
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            title = { Text("Select Year") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    availableYears.forEach { yr ->
                        TextButton(
                            onClick = {
                                showYearPicker = false
                                onSelectPeriod(period.copy(type = WrappedPeriodType.YEARLY, year = yr))
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(yr.toString(), style = MaterialTheme.typography.titleMedium)
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showYearPicker = false }) { Text("Close") }
            }
        )
    }

    if (showCustomRangeDialog) {
        val pickerState = rememberDateRangePickerState(
            initialSelectedStartDateMillis = period.customStartMs,
            initialSelectedEndDateMillis = period.customEndMs
        )
        AlertDialog(
            onDismissRequest = { showCustomRangeDialog = false },
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            title = { Text("Select Date Range") },
            text = {
                DateRangePicker(
                    state = pickerState,
                    modifier = Modifier.height(380.dp)
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val s = pickerState.selectedStartDateMillis
                        val e = pickerState.selectedEndDateMillis
                        if (s != null && e != null) {
                            onSelectPeriod(
                                period.copy(
                                    type = WrappedPeriodType.CUSTOM,
                                    customStartMs = s,
                                    customEndMs = e + 86_399_000L
                                )
                            )
                        }
                        showCustomRangeDialog = false
                    }
                ) { Text("Apply") }
            },
            dismissButton = {
                TextButton(onClick = { showCustomRangeDialog = false }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun WrappedMiniStat(
    value: String,
    label: String,
    palette: WrappedPaletteUi,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = palette.bgBottom.copy(alpha = 0.55f),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(vertical = 10.dp, horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                value,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = palette.primaryText,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                label,
                style = MaterialTheme.typography.labelSmall,
                color = palette.secondaryText,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun WrappedSectionCard(
    title: String,
    icon: ImageVector,
    palette: WrappedPaletteUi,
    onShare: (() -> Unit)? = null,
    content: @Composable () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = palette.cardBg,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(icon, contentDescription = null, tint = palette.accent, modifier = Modifier.size(20.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    title,
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.Bold,
                        fontFamily = palette.fontFamily
                    ),
                    color = palette.primaryText,
                    modifier = Modifier.weight(1f)
                )
                if (onShare != null) {
                    IconButton(onClick = onShare) {
                        Icon(Icons.Rounded.IosShare, contentDescription = "Share $title", tint = palette.secondaryText, modifier = Modifier.size(18.dp))
                    }
                }
            }
            content()
        }
    }
}

@Composable
private fun WrappedRankedCard(
    title: String,
    items: List<RankedWrappedItem>,
    palette: WrappedPaletteUi,
    config: WrappedConfig,
    onShare: () -> Unit
) {
    val maskNum: (String) -> String = { if (config.privacyBlurCounts) "•••" else it }
    WrappedSectionCard(
        title = title,
        icon = Icons.Rounded.AutoAwesome,
        palette = palette,
        onShare = onShare
    ) {
        items.forEachIndexed { idx, item ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    "${idx + 1}",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = palette.accent,
                    modifier = Modifier.width(24.dp)
                )
                AlbumArtImage(
                    artUri = item.artworkUri?.let(Uri::parse),
                    contentDescription = item.title,
                    cornerRadius = 10.dp,
                    targetSizePx = 128,
                    modifier = Modifier.size(44.dp)
                )
                Spacer(modifier = Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        maskIfInitials(item.title, config.privacyInitialsOnly),
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = palette.primaryText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        maskIfInitials(item.subtitle, config.privacyInitialsOnly),
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.secondaryText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text(maskNum("${item.playCount}x"), style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = palette.accent)
                    Text(maskNum(formatDurationHms(item.totalMs)), style = MaterialTheme.typography.labelSmall, color = palette.secondaryText)
                }
            }
        }
    }
}

@Composable
private fun WrappedCoverGridCard(
    title: String,
    items: List<RankedWrappedItem>,
    palette: WrappedPaletteUi,
    config: WrappedConfig,
    onShare: () -> Unit
) {
    val maskNum: (String) -> String = { if (config.privacyBlurCounts) "•••" else it }
    WrappedSectionCard(
        title = title,
        icon = Icons.Rounded.Headphones,
        palette = palette,
        onShare = onShare
    ) {
        val rows = items.chunked(2)
        rows.forEach { pair ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                pair.forEachIndexed { colIdx, item ->
                    val rank = rows.indexOf(pair) * 2 + colIdx + 1
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = palette.bgBottom.copy(alpha = 0.55f),
                        modifier = Modifier.weight(1f)
                    ) {
                        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Box(modifier = Modifier.fillMaxWidth().aspectRatio(1f)) {
                                AlbumArtImage(
                                    artUri = item.artworkUri?.let(Uri::parse),
                                    contentDescription = item.title,
                                    cornerRadius = 12.dp,
                                    targetSizePx = 192,
                                    modifier = Modifier.fillMaxSize()
                                )
                                Box(
                                    modifier = Modifier
                                        .padding(6.dp)
                                        .size(24.dp)
                                        .clip(CircleShape)
                                        .background(palette.accent)
                                        .align(Alignment.TopStart),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        "$rank",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = ensureReadableOn(palette.accent)
                                    )
                                }
                            }
                            Text(
                                maskIfInitials(item.title, config.privacyInitialsOnly),
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = palette.primaryText,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                "${maskNum("${item.playCount} plays")} · ${maskNum(formatDurationHms(item.totalMs))}",
                                style = MaterialTheme.typography.labelSmall,
                                color = palette.secondaryText,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
                if (pair.size == 1) Spacer(modifier = Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun WrappedAlbumsGenresCard(
    albums: List<RankedWrappedItem>,
    genres: List<RankedWrappedItem>,
    palette: WrappedPaletteUi,
    config: WrappedConfig
) {
    WrappedSectionCard(
        title = "Top Albums & Genres",
        icon = Icons.Rounded.AutoAwesome,
        palette = palette
    ) {
        if (albums.isNotEmpty()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                albums.forEach { album ->
                    Column(modifier = Modifier.width(104.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        AlbumArtImage(
                            artUri = album.artworkUri?.let(Uri::parse),
                            contentDescription = album.title,
                            cornerRadius = 12.dp,
                            targetSizePx = 192,
                            modifier = Modifier.size(104.dp)
                        )
                        Text(
                            maskIfInitials(album.title, config.privacyInitialsOnly),
                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                            color = palette.primaryText,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            maskIfInitials(album.subtitle, config.privacyInitialsOnly),
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.secondaryText,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
        if (genres.isNotEmpty()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                genres.forEach { g ->
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = palette.accent.copy(alpha = 0.14f)
                    ) {
                        Text(
                            text = "${g.title} · ${if (config.privacyBlurCounts) "•••" else "${g.playCount}"}",
                            style = MaterialTheme.typography.labelMedium,
                            color = palette.accent,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun WrappedShareBarRow(item: ShareBreakdownItem, palette: WrappedPaletteUi) {
    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(item.label, style = MaterialTheme.typography.bodySmall, color = palette.primaryText)
            Text(
                String.format("%.0f%% • %s", item.percentage, formatDurationHms(item.totalMs)),
                style = MaterialTheme.typography.labelSmall,
                color = palette.secondaryText
            )
        }
        LinearProgressIndicator(
            progress = { (item.percentage / 100f).coerceIn(0f, 1f) },
            color = palette.accent,
            trackColor = palette.secondaryText.copy(alpha = 0.2f),
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(RoundedCornerShape(3.dp))
        )
    }
}

@Composable
internal fun HourlyListeningHistogram(
    hourlyMs: List<Long>,
    accent: Color,
    trackColor: Color,
    labelColor: Color,
    modifier: Modifier = Modifier
) {
    val maxVal = remember(hourlyMs) { (hourlyMs.maxOrNull() ?: 0L).coerceAtLeast(1L) }
    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(78.dp)
        ) {
            val count = hourlyMs.size.coerceAtLeast(1)
            val gap = 3.dp.toPx()
            val barW = ((size.width - gap * (count - 1)) / count).coerceAtLeast(2f)
            hourlyMs.forEachIndexed { idx, value ->
                val x = idx * (barW + gap)
                val frac = (value.toFloat() / maxVal.toFloat()).coerceIn(0f, 1f)
                val barH = (size.height * frac).coerceAtLeast(4.dp.toPx())
                drawRoundRect(
                    color = trackColor,
                    topLeft = Offset(x, 0f),
                    size = Size(barW, size.height),
                    cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx())
                )
                drawRoundRect(
                    color = accent,
                    topLeft = Offset(x, size.height - barH),
                    size = Size(barW, barH),
                    cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx())
                )
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            listOf("12A", "6A", "12P", "6P", "11P").forEach { lbl ->
                Text(lbl, style = MaterialTheme.typography.labelSmall, color = labelColor)
            }
        }
    }
}
