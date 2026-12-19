package com.example.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CleaningServices
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.domain.model.DeviceRamTier
import com.example.domain.model.DiagnosticsSnapshot
import com.example.domain.model.HardwareRamInfo
import kotlinx.coroutines.delay

@Composable
fun RamProfileOnboardingScreen(
    hardwareInfo: HardwareRamInfo,
    onContinue: (DeviceRamTier) -> Unit
) {
    var selectedTier by remember(hardwareInfo) {
        mutableStateOf(hardwareInfo.recommendedTier)
    }
    val glowColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)
    val bgColor = MaterialTheme.colorScheme.background

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(bgColor)
            .drawBehind {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(glowColor, Color.Transparent),
                        center = Offset(size.width * 0.5f, size.height * 0.14f),
                        radius = size.width * 0.85f
                    ),
                    radius = size.width * 0.85f,
                    center = Offset(size.width * 0.5f, size.height * 0.14f)
                )
            }
            .statusBarsPadding()
            .navigationBarsPadding(),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 560.dp)
                .padding(horizontal = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Spacer(modifier = Modifier.height(44.dp))

                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primaryContainer,
                    modifier = Modifier.size(68.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.Memory,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(34.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(24.dp))

                Text(
                    text = "Optimize for Your Device",
                    style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onBackground
                )

                Spacer(modifier = Modifier.height(10.dp))

                Text(
                    text = "Detected ${String.format("%.1f GB", hardwareInfo.totalRamGb)} RAM" +
                        (if (hardwareInfo.isLowRamDevice) " (Low-RAM)" else "") +
                        ". Choose a performance profile to tune image caching, blur effects, animations, and DSP polling.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Spacer(modifier = Modifier.height(28.dp))

                Column(
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    DeviceRamTier.entries.forEach { tier ->
                        val isSelected = tier == selectedTier
                        val isRecommended = tier == hardwareInfo.recommendedTier
                        val cardBg by animateColorAsState(
                            targetValue = if (isSelected) {
                                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.68f)
                            } else {
                                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
                            },
                            animationSpec = tween(180),
                            label = "tier_bg"
                        )
                        val borderColor by animateColorAsState(
                            targetValue = if (isSelected) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.outlineVariant
                            },
                            animationSpec = tween(180),
                            label = "tier_border"
                        )

                        Surface(
                            shape = RoundedCornerShape(22.dp),
                            color = cardBg,
                            border = BorderStroke(
                                width = if (isSelected) 1.5.dp else 1.dp,
                                color = borderColor
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 72.dp)
                                .clip(RoundedCornerShape(22.dp))
                                .clickable { selectedTier = tier }
                                .testTag("ram_tier_option_${tier.name.lowercase()}")
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(14.dp),
                                modifier = Modifier.padding(horizontal = 18.dp, vertical = 16.dp)
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Text(
                                            text = tier.label,
                                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                                            color = if (isSelected) {
                                                MaterialTheme.colorScheme.onPrimaryContainer
                                            } else {
                                                MaterialTheme.colorScheme.onSurface
                                            }
                                        )
                                        if (isRecommended) {
                                            Surface(
                                                shape = RoundedCornerShape(10.dp),
                                                color = MaterialTheme.colorScheme.primary
                                            ) {
                                                Text(
                                                    text = "Recommended",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onPrimary,
                                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                                )
                                            }
                                        }
                                    }
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = tier.subtitle,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }

                                Icon(
                                    imageVector = if (isSelected) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                                    contentDescription = if (isSelected) "Selected" else "Not selected",
                                    tint = if (isSelected) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
                                    },
                                    modifier = Modifier.size(24.dp)
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(20.dp))

                Text(
                    text = "You can change this anytime in Settings → RAM & Performance Profile.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.85f)
                )

                Spacer(modifier = Modifier.height(24.dp))
            }

            Button(
                onClick = { onContinue(selectedTier) },
                shape = CircleShape,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp, bottom = 20.dp)
                    .height(52.dp)
                    .testTag("ram_setup_apply_button")
            ) {
                Text(
                    text = "Continue",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold)
                )
            }
        }
    }
}

@Composable
internal fun DiagnosticsAndPerformanceCard(
    hardwareRamInfo: HardwareRamInfo,
    activeTier: DeviceRamTier,
    lightweightMode: Boolean,
    loadDiagnostics: suspend () -> DiagnosticsSnapshot,
    onSelectRamTier: (DeviceRamTier) -> Unit,
    onToggleLightweightMode: (Boolean) -> Unit,
    onClearCaches: () -> Unit,
    onDeltaSync: () -> Unit,
    onFullRescan: () -> Unit,
    onResetDsp: () -> Unit
) {
    var snapshot by remember { mutableStateOf(DiagnosticsSnapshot()) }

    // Poll strictly while this Settings card is composed; auto-stops immediately on exit
    LaunchedEffect(Unit) {
        while (true) {
            snapshot = loadDiagnostics()
            delay(1500L)
        }
    }

    val heapRatio = if (snapshot.maxHeapMb > 0f) {
        (snapshot.usedHeapMb / snapshot.maxHeapMb).coerceIn(0f, 1f)
    } else 0f

    SettingsGroupCard(title = "RAM & Performance Profile", icon = Icons.Rounded.Speed) {
        Text(
            text = "Device RAM detected: ${String.format("%.1f GB", hardwareRamInfo.totalRamGb)}" +
                (if (hardwareRamInfo.reducedSystemMotion) " · Reduced Motion On" else ""),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            DeviceRamTier.entries.forEach { tier ->
                FilterChip(
                    selected = tier == activeTier,
                    onClick = { onSelectRamTier(tier) },
                    label = {
                        Text(
                            text = when (tier) {
                                DeviceRamTier.LOW_2_3_GB -> "2–3 GB"
                                DeviceRamTier.MID_4_6_GB -> "4–6 GB"
                                DeviceRamTier.HIGH_8_PLUS_GB -> "8+ GB"
                            },
                            maxLines = 1
                        )
                    },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("settings_ram_tier_${tier.name.lowercase()}")
                )
            }
        }

        ToggleRow(
            title = "Lightweight Mode",
            subtitle = "Disable real-time blur, ambient gradients & visualizer stream for cooler battery and 60fps stability",
            checked = lightweightMode,
            onCheckedChange = onToggleLightweightMode
        )

        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

        // Live Memory Bar
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("App Heap RAM", style = MaterialTheme.typography.labelMedium)
                Text(
                    String.format("%.1f / %.0f MB", snapshot.usedHeapMb, snapshot.maxHeapMb),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary
                )
            }
            LinearProgressIndicator(
                progress = { heapRatio },
                color = if (heapRatio > 0.82f) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
                trackColor = MaterialTheme.colorScheme.surfaceVariant,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(4.dp))
            )
        }

        // Bounded Cache Metrics
        DiagnosticRow(
            label = "Coil Art Cache",
            value = String.format("%.1f / %.1f MB", snapshot.coilMemMb, snapshot.coilMemMaxMb)
        )
        DiagnosticRow(
            label = "Waveform LRU",
            value = "${snapshot.waveformCount} / ${snapshot.waveformMax} tracks"
        )
        DiagnosticRow(
            label = "Palette LRU",
            value = "${snapshot.paletteCount} / ${snapshot.paletteMax} albums"
        )
        DiagnosticRow(
            label = "Room Track Cache",
            value = "${snapshot.cachedTrackCount} indexed"
        )

        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

        // Layer 9: Signal Path & Fidelity Inspector
        val dsp = snapshot.dspTelemetry
        Text(
            text = "Signal Path & Fidelity Inspector",
            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
            color = MaterialTheme.colorScheme.primary
        )
        DiagnosticRow(
            label = "Source & Route",
            value = "${snapshot.currentCodec} · ${snapshot.bitDepth}-bit · ${snapshot.outputDevice}"
        )
        DiagnosticRow(
            label = "DSP Precision",
            value = if (dsp.pureDirectActive) "Pure Direct Bypass" else dsp.internalPrecisionLabel
        )
        DiagnosticRow(
            label = "Active Nodes",
            value = dsp.activeNodesSummary
        )
        DiagnosticRow(
            label = "Headroom / Limiter",
            value = String.format(
                "Auto %.1f dB · GR %.1f dB · Ovl %d",
                dsp.autoHeadroomDb,
                dsp.limiterGainReductionDb,
                dsp.limiterOverloadCount
            )
        )
        DiagnosticRow(
            label = "Output Sink",
            value = "${if (dsp.sampleRateHz > 0) "${dsp.sampleRateHz / 1000.0} kHz" else "Idle"} · ${dsp.outputEncodingLabel}"
        )
        DiagnosticRow(
            label = "Audio Integrity",
            value = "Underruns ${dsp.bufferUnderrunCount} · NaN guards ${dsp.nanGuardCount}"
        )
        DiagnosticRow(
            label = "DSP Buffers",
            value = "${dsp.processedBuffers} · Peak ${dsp.peakFrameMicros} µs · Slow ${dsp.slowFrameCount}"
        )

        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

        // Action Controls
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedButton(
                onClick = onClearCaches,
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier
                    .weight(1f)
                    .testTag("diag_clear_caches_button")
            ) {
                Icon(Icons.Rounded.CleaningServices, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Clear Caches", maxLines = 1)
            }
            OutlinedButton(
                onClick = onDeltaSync,
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier
                    .weight(1f)
                    .testTag("diag_delta_sync_button")
            ) {
                Icon(Icons.Rounded.Sync, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Delta Sync", maxLines = 1)
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedButton(
                onClick = onFullRescan,
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier
                    .weight(1f)
                    .testTag("diag_full_rescan_button")
            ) {
                Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Full Rescan", maxLines = 1)
            }
            OutlinedButton(
                onClick = onResetDsp,
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier
                    .weight(1f)
                    .testTag("diag_reset_dsp_button")
            ) {
                Icon(Icons.Rounded.RestartAlt, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Reset DSP", maxLines = 1)
            }
        }
    }
}

@Composable
private fun DiagnosticRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}
