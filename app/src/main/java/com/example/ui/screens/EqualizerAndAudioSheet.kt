package com.example.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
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
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material.icons.rounded.FileOpen
import com.example.audio.PowerampDspAudioProcessor
import com.example.domain.model.BUILT_IN_AUTOEQ_PRESETS
import com.example.domain.model.DitherMode
import com.example.domain.model.DspConfig
import com.example.domain.model.EQ_FREQS_10
import com.example.domain.model.EQ_FREQS_15
import com.example.domain.model.EQ_FREQS_31
import com.example.domain.model.EQ_FREQS_32
import com.example.domain.model.EQ_FREQS_5
import com.example.domain.model.EqAutoRule
import com.example.domain.model.EqAutoRuleType
import com.example.domain.model.EqMode
import com.example.domain.model.ParametricBand
import com.example.domain.model.ParametricFilterType
import com.example.domain.model.ReplayGainMode
import com.example.domain.model.ResamplerQuality
import com.example.domain.model.ReverbPreset
import androidx.compose.foundation.BorderStroke
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material.icons.rounded.Warning
import com.example.domain.model.DspTelemetry
import com.example.domain.model.SavedEqPreset
import com.example.domain.model.SignalPathInfo
import com.example.domain.model.Track
import com.example.ui.components.DspRotaryKnob
import kotlinx.coroutines.delay
import java.util.Locale
import kotlin.math.log10
import kotlin.math.pow
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@androidx.annotation.OptIn(androidx.media3.common.util.UnstableApi::class)
@Composable
fun EqualizerAndAudioSheet(
    dsp: DspConfig,
    skipSilence: Boolean,
    smartVolume: Boolean,
    signalPath: SignalPathInfo,
    currentTrack: Track?,
    allPresets: List<SavedEqPreset>,
    autoRules: List<EqAutoRule>,
    sleepTimerActive: Boolean,
    sleepTimerLabel: String?,
    onUpdateDsp: ((DspConfig) -> DspConfig) -> Unit,
    onApplyPreset: (SavedEqPreset) -> Unit,
    onSavePreset: (String) -> Unit,
    onAssignAutoRule: (EqAutoRuleType, String, SavedEqPreset) -> Unit,
    onDeleteAutoRule: (Long) -> Unit,
    onSetSkipSilence: (Boolean) -> Unit,
    onSetSmartVolume: (Boolean) -> Unit,
    onSetSleepTimer: (Int, Boolean) -> Unit,
    onCancelSleepTimer: () -> Unit,
    onImportAutoEq: (Uri) -> Unit,
    onDismiss: () -> Unit,
    loadDspTelemetry: () -> DspTelemetry = { DspTelemetry() }
) {
    var showSaveDialog by remember { mutableStateOf(false) }
    var customMinutesText by remember { mutableStateOf("45") }
    var editingLeftChannel by remember { mutableStateOf(true) }
    var telemetry by remember { mutableStateOf(loadDspTelemetry()) }
    LaunchedEffect(Unit) {
        while (true) {
            telemetry = loadDspTelemetry()
            delay(400L)
        }
    }
    val autoEqLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri -> uri?.let(onImportAutoEq) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 680.dp)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Header + Master Toggle
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            Icons.Rounded.GraphicEq,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Audio DSP & Equalizer", style = MaterialTheme.typography.titleLarge)
                    }
                    Text(
                        "${signalPath.badgeText} · ${signalPath.outputDeviceName}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Switch(
                    checked = dsp.enabled && !dsp.pureDirectBypass,
                    enabled = !dsp.pureDirectBypass,
                    onCheckedChange = { onUpdateDsp { c -> c.copy(enabled = it) } },
                    modifier = Modifier.testTag("eq_enable_switch")
                )
            }

            // Layer 1: Pure Direct / Bit-Transparent Bypass Toggle
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = if (dsp.pureDirectBypass) {
                    MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.72f)
                } else {
                    MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
                },
                border = BorderStroke(
                    width = if (dsp.pureDirectBypass) 1.5.dp else 1.dp,
                    color = if (dsp.pureDirectBypass) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.outlineVariant
                    }
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
                        Text(
                            text = "Pure Direct Bypass",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = if (dsp.pureDirectBypass) {
                                MaterialTheme.colorScheme.onPrimaryContainer
                            } else {
                                MaterialTheme.colorScheme.onSurface
                            }
                        )
                        Text(
                            text = if (dsp.pureDirectBypass) {
                                "Bit-transparent: all EQ, tone, crossfeed & limiter bypassed"
                            } else {
                                "A/B compare raw untouched ExoPlayer audio vs 64-bit DSP"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = if (dsp.pureDirectBypass) {
                                MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f)
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            }
                        )
                    }
                    Switch(
                        checked = dsp.pureDirectBypass,
                        onCheckedChange = { bypass ->
                            onUpdateDsp { c -> c.copy(pureDirectBypass = bypass) }
                        },
                        modifier = Modifier.testTag("eq_pure_direct_switch")
                    )
                }
            }

            // Layer 9: Live Signal Path & Fidelity Inspector
            SignalPathInspectorCard(signalPath = signalPath, telemetry = telemetry)

            // Live Frequency Response Curve
            EqResponseCurve(dsp = dsp, modifier = Modifier.fillMaxWidth().height(92.dp))

            // Mode Switcher (Default: 10-Band Graphic; supports 5/10/15/31/32-Band & Parametric)
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                EqMode.entries.forEach { mode ->
                    FilterChip(
                        selected = dsp.eqMode == mode,
                        onClick = { onUpdateDsp { c -> c.copy(eqMode = mode) } },
                        label = { Text(mode.label) },
                        modifier = Modifier.testTag("eq_mode_${mode.name.lowercase()}")
                    )
                }
            }

            // Presets Row + Save Button
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                allPresets.forEach { preset ->
                    FilterChip(
                        selected = dsp.activePresetName == preset.name,
                        onClick = { onApplyPreset(preset) },
                        label = { Text(preset.name) }
                    )
                }
                OutlinedButton(
                    onClick = { showSaveDialog = true },
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier.height(36.dp)
                ) {
                    Icon(Icons.Rounded.Save, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Save", style = MaterialTheme.typography.labelMedium)
                }
            }

            // Built-in AutoEq Library + EqualizerAPO .txt Importer
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedButton(
                    onClick = { autoEqLauncher.launch(arrayOf("text/plain", "*/*")) },
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier.height(36.dp)
                ) {
                    Icon(Icons.Rounded.FileOpen, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Import AutoEq", style = MaterialTheme.typography.labelMedium)
                }
                BUILT_IN_AUTOEQ_PRESETS.forEach { preset ->
                    FilterChip(
                        selected = dsp.activePresetName == preset.name,
                        onClick = { onApplyPreset(preset) },
                        label = { Text(preset.name.removePrefix("AutoEq: "), style = MaterialTheme.typography.labelSmall) }
                    )
                }
            }

            // Independent L/R Channel EQ toggle (10-band mode)
            if (dsp.eqMode == EqMode.GRAPHIC_10) {
                ToggleRow("Independent L/R EQ", "Shape Left and Right channels separately", dsp.independentLrEq) { lr ->
                    onUpdateDsp { c ->
                        c.copy(
                            independentLrEq = lr,
                            bands10LeftDb = if (lr && c.bands10LeftDb.all { it == 0f }) c.bands10Db else c.bands10LeftDb,
                            bands10RightDb = if (lr && c.bands10RightDb.all { it == 0f }) c.bands10Db else c.bands10RightDb
                        )
                    }
                }
                if (dsp.independentLrEq) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(selected = editingLeftChannel, onClick = { editingLeftChannel = true }, label = { Text("Left (L)") })
                        FilterChip(selected = !editingLeftChannel, onClick = { editingLeftChannel = false }, label = { Text("Right (R)") })
                    }
                }
            }

            // Active EQ Editor
            when (dsp.eqMode) {
                EqMode.GRAPHIC_5 -> {
                    val mapped = PowerampDspAudioProcessor.interpolateGains(EQ_FREQS_10, dsp.bands10Db, EQ_FREQS_5)
                    GraphicBandSliders(
                        freqs = EQ_FREQS_5,
                        levels = mapped,
                        enabled = dsp.enabled,
                        onChangeBand = { idx, db ->
                            val targetF = EQ_FREQS_5[idx]
                            val closest10 = EQ_FREQS_10.indices.minByOrNull { kotlin.math.abs(EQ_FREQS_10[it] - targetF) } ?: idx
                            onUpdateDsp { c ->
                                val next = c.bands10Db.toMutableList()
                                while (next.size < 10) next.add(0f)
                                next[closest10] = db
                                c.copy(bands10Db = next, activePresetName = "Custom")
                            }
                        }
                    )
                }
                EqMode.GRAPHIC_10 -> {
                    val levels = when {
                        dsp.independentLrEq && editingLeftChannel -> dsp.bands10LeftDb
                        dsp.independentLrEq -> dsp.bands10RightDb
                        else -> dsp.bands10Db
                    }
                    GraphicBandSliders(
                        freqs = EQ_FREQS_10,
                        levels = levels,
                        enabled = dsp.enabled,
                        onChangeBand = { idx, db ->
                            onUpdateDsp { c ->
                                if (c.independentLrEq) {
                                    if (editingLeftChannel) {
                                        val next = c.bands10LeftDb.toMutableList()
                                        while (next.size <= idx) next.add(0f)
                                        next[idx] = db
                                        c.copy(bands10LeftDb = next, activePresetName = "Custom")
                                    } else {
                                        val next = c.bands10RightDb.toMutableList()
                                        while (next.size <= idx) next.add(0f)
                                        next[idx] = db
                                        c.copy(bands10RightDb = next, activePresetName = "Custom")
                                    }
                                } else {
                                    val next = c.bands10Db.toMutableList()
                                    while (next.size <= idx) next.add(0f)
                                    next[idx] = db
                                    c.copy(bands10Db = next, activePresetName = "Custom")
                                }
                            }
                        }
                    )
                }
                EqMode.GRAPHIC_15 -> {
                    val mapped = PowerampDspAudioProcessor.interpolateGains(EQ_FREQS_10, dsp.bands10Db, EQ_FREQS_15)
                    GraphicBandSliders(
                        freqs = EQ_FREQS_15,
                        levels = mapped,
                        enabled = dsp.enabled,
                        compact = true,
                        onChangeBand = { idx, db ->
                            val targetF = EQ_FREQS_15[idx]
                            val closest10 = EQ_FREQS_10.indices.minByOrNull { kotlin.math.abs(EQ_FREQS_10[it] - targetF) } ?: 0
                            onUpdateDsp { c ->
                                val next = c.bands10Db.toMutableList()
                                while (next.size < 10) next.add(0f)
                                next[closest10] = db
                                c.copy(bands10Db = next, activePresetName = "Custom")
                            }
                        }
                    )
                }
                EqMode.GRAPHIC_31 -> GraphicBandSliders(
                    freqs = EQ_FREQS_31,
                    levels = dsp.bands31Db,
                    enabled = dsp.enabled,
                    compact = true,
                    onChangeBand = { idx, db ->
                        onUpdateDsp { c ->
                            val next = c.bands31Db.toMutableList()
                            while (next.size <= idx) next.add(0f)
                            next[idx] = db
                            c.copy(bands31Db = next, activePresetName = "Custom")
                        }
                    }
                )
                EqMode.GRAPHIC_32 -> {
                    val mapped = PowerampDspAudioProcessor.interpolateGains(EQ_FREQS_31, dsp.bands31Db, EQ_FREQS_32)
                    GraphicBandSliders(
                        freqs = EQ_FREQS_32,
                        levels = mapped,
                        enabled = dsp.enabled,
                        compact = true,
                        onChangeBand = { idx, db ->
                            val targetF = EQ_FREQS_32[idx]
                            val closest31 = EQ_FREQS_31.indices.minByOrNull { kotlin.math.abs(EQ_FREQS_31[it] - targetF) } ?: 0
                            onUpdateDsp { c ->
                                val next = c.bands31Db.toMutableList()
                                while (next.size < 31) next.add(0f)
                                next[closest31] = db
                                c.copy(bands31Db = next, activePresetName = "Custom")
                            }
                        }
                    )
                }
                EqMode.PARAMETRIC -> ParametricEqEditor(
                    bands = dsp.parametricBands,
                    enabled = dsp.enabled,
                    onUpdateBands = { next ->
                        onUpdateDsp { c -> c.copy(parametricBands = next, activePresetName = "Custom") }
                    }
                )
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            // Tone & Stereo Rotary Knobs
            Text("Tone, Preamp & Stereo Field", style = MaterialTheme.typography.titleMedium)
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                DspRotaryKnob(
                    label = "Bass",
                    valueText = formatDb(dsp.bassDb),
                    value = dsp.bassDb,
                    valueRange = -12f..12f,
                    enabled = dsp.enabled,
                    onValueChange = { v -> onUpdateDsp { it.copy(bassDb = v) } }
                )
                DspRotaryKnob(
                    label = "Treble",
                    valueText = formatDb(dsp.trebleDb),
                    value = dsp.trebleDb,
                    valueRange = -12f..12f,
                    enabled = dsp.enabled,
                    onValueChange = { v -> onUpdateDsp { it.copy(trebleDb = v) } }
                )
                DspRotaryKnob(
                    label = "Preamp",
                    valueText = formatDb(dsp.preampDb),
                    value = dsp.preampDb,
                    valueRange = -12f..12f,
                    enabled = dsp.enabled,
                    onValueChange = { v -> onUpdateDsp { it.copy(preampDb = v) } }
                )
                DspRotaryKnob(
                    label = "Stereo",
                    valueText = "${(dsp.stereoWidth * 100).toInt()}%",
                    value = dsp.stereoWidth,
                    valueRange = -0.8f..1.0f,
                    enabled = dsp.enabled,
                    onValueChange = { v -> onUpdateDsp { it.copy(stereoWidth = v) } }
                )
                DspRotaryKnob(
                    label = "Balance",
                    valueText = when {
                        dsp.balance < -0.05f -> "L${(-dsp.balance * 100).toInt()}"
                        dsp.balance > 0.05f -> "R${(dsp.balance * 100).toInt()}"
                        else -> "C"
                    },
                    value = dsp.balance,
                    valueRange = -1f..1f,
                    enabled = dsp.enabled,
                    onValueChange = { v -> onUpdateDsp { it.copy(balance = v) } }
                )
                DspRotaryKnob(
                    label = "Tempo",
                    valueText = String.format(Locale.US, "%.2fx", dsp.playbackSpeed),
                    value = dsp.playbackSpeed,
                    valueRange = 0.5f..2.0f,
                    enabled = true,
                    onValueChange = { v -> onUpdateDsp { it.copy(playbackSpeed = v) } }
                )
                DspRotaryKnob(
                    label = "Pitch",
                    valueText = "${if (dsp.pitchSemitones >= 0) "+" else ""}${String.format(Locale.US, "%.1f", dsp.pitchSemitones)} st",
                    value = dsp.pitchSemitones,
                    valueRange = -12f..12f,
                    enabled = true,
                    onValueChange = { v -> onUpdateDsp { it.copy(pitchSemitones = v) } }
                )
            }

            ToggleRow("Smooth Tone Gains", "Gentle automatic headroom scaling under heavy Bass/Treble boost", dsp.smoothToneGains) {
                onUpdateDsp { c -> c.copy(smoothToneGains = it) }
            }
            LabeledSlider(
                label = "Bass Shelf Freq / Q",
                valueText = "${dsp.bassFreqHz.roundToInt()} Hz · Q ${String.format(Locale.US, "%.2f", dsp.bassQ)}",
                value = dsp.bassFreqHz,
                range = 35f..240f,
                onValueChange = { f -> onUpdateDsp { it.copy(bassFreqHz = f) } }
            )
            LabeledSlider(
                label = "Treble Shelf Freq / Q",
                valueText = "${dsp.trebleFreqHz.roundToInt()} Hz · Q ${String.format(Locale.US, "%.2f", dsp.trebleQ)}",
                value = dsp.trebleFreqHz,
                range = 3000f..14000f,
                onValueChange = { f -> onUpdateDsp { it.copy(trebleFreqHz = f) } }
            )

            Text("Room Reverb & Acoustic Space", style = MaterialTheme.typography.titleSmall)
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ReverbPreset.entries.forEach { preset ->
                    FilterChip(
                        selected = dsp.reverbPreset == preset,
                        onClick = { onUpdateDsp { it.copy(reverbPreset = preset, reverbWet = preset.wetMix.takeIf { w -> w > 0f } ?: it.reverbWet) } },
                        label = { Text(preset.label) }
                    )
                }
            }
            if (dsp.reverbPreset != ReverbPreset.OFF) {
                LabeledSlider(
                    label = "Reverb Wet Mix",
                    valueText = "${(dsp.reverbWet * 100).roundToInt()}%",
                    value = dsp.reverbWet,
                    range = 0.05f..0.70f,
                    onValueChange = { w -> onUpdateDsp { it.copy(reverbWet = w) } }
                )
            }

            ToggleRow("Mono Downmix", "Sum stereo channels cleanly to mono", dsp.monoDownmix) {
                onUpdateDsp { c -> c.copy(monoDownmix = it) }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            // Smart Preset Auto-Assignment
            val activePresetObj = allPresets.firstOrNull { it.name == dsp.activePresetName }
                ?: allPresets.firstOrNull()
            if (activePresetObj != null) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Auto-Assign \"${activePresetObj.name}\"", style = MaterialTheme.typography.titleSmall)
                }
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(onClick = { onAssignAutoRule(EqAutoRuleType.DEVICE, signalPath.outputDeviceName, activePresetObj) }) {
                        Text("To ${signalPath.outputDeviceName}")
                    }
                    if (currentTrack != null) {
                        OutlinedButton(onClick = { onAssignAutoRule(EqAutoRuleType.GENRE, currentTrack.genre, activePresetObj) }) {
                            Text("Genre: ${currentTrack.genre}")
                        }
                        OutlinedButton(onClick = { onAssignAutoRule(EqAutoRuleType.ALBUM, currentTrack.album, activePresetObj) }) {
                            Text("This Album")
                        }
                        OutlinedButton(onClick = { onAssignAutoRule(EqAutoRuleType.TRACK, currentTrack.id.toString(), activePresetObj) }) {
                            Text("This Song")
                        }
                    }
                }
                if (autoRules.isNotEmpty()) {
                    autoRules.take(6).forEach { rule ->
                        val pName = allPresets.firstOrNull { it.id == rule.presetId }?.name ?: "Preset"
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                "${rule.ruleType.label}: ${rule.matchKey} → $pName",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.weight(1f)
                            )
                            IconButton(onClick = { onDeleteAutoRule(rule.id) }) {
                                Icon(Icons.Rounded.Close, contentDescription = "Delete rule", modifier = Modifier.size(16.dp))
                            }
                        }
                    }
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            // Pro Playback Engine Options
            Text("Pro Playback Engine", style = MaterialTheme.typography.titleMedium)
            ToggleRow("Auto Dynamic Headroom", "Automatically lowers gain so positive EQ boosts stay clip-free", dsp.autoHeadroomEnabled) {
                onUpdateDsp { c -> c.copy(autoHeadroomEnabled = it) }
            }
            ToggleRow("Anti-Clipping Limiter", "Stereo-linked lookahead true-peak limiter (-0.3 dBFS ceiling)", dsp.limiterEnabled) {
                onUpdateDsp { c -> c.copy(limiterEnabled = it) }
            }
            ToggleRow("DVC Headroom Mode", "Lowers digital ceiling for cleaner high-gain EQ curves", dsp.dvcHeadroomEnabled) {
                onUpdateDsp { c -> c.copy(dvcHeadroomEnabled = it) }
            }
            Text("ReplayGain Mode", style = MaterialTheme.typography.titleSmall)
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ReplayGainMode.entries.forEach { mode ->
                    FilterChip(
                        selected = dsp.replayGainMode == mode,
                        onClick = { onUpdateDsp { c -> c.copy(replayGainMode = mode) } },
                        label = { Text(mode.label) }
                    )
                }
            }
            Text("Crossfade — Track Change (${dsp.crossfadeSeconds}s)", style = MaterialTheme.typography.titleSmall)
            Slider(
                value = dsp.crossfadeSeconds.toFloat(),
                onValueChange = { v -> onUpdateDsp { it.copy(crossfadeSeconds = v.toInt()) } },
                valueRange = 0f..10f,
                steps = 9
            )
            Text("Crossfade — Pause / Resume (${dsp.crossfadePauseResumeMs} ms)", style = MaterialTheme.typography.titleSmall)
            Slider(
                value = dsp.crossfadePauseResumeMs.toFloat(),
                onValueChange = { v -> onUpdateDsp { it.copy(crossfadePauseResumeMs = v.toInt()) } },
                valueRange = 0f..800f
            )
            Text("Crossfade — Seek Smooth (${dsp.crossfadeSeekMs} ms)", style = MaterialTheme.typography.titleSmall)
            Slider(
                value = dsp.crossfadeSeekMs.toFloat(),
                onValueChange = { v -> onUpdateDsp { it.copy(crossfadeSeekMs = v.toInt()) } },
                valueRange = 0f..300f
            )
            Text("Volume Steps (${dsp.volumeSteps})", style = MaterialTheme.typography.titleSmall)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(30, 50, 100).forEach { steps ->
                    FilterChip(
                        selected = dsp.volumeSteps == steps,
                        onClick = { onUpdateDsp { it.copy(volumeSteps = steps) } },
                        label = { Text("$steps steps") }
                    )
                }
            }
            ToggleRow("64-Bit Float Internal DSP & Float Sink", "Double-precision RBJ math with hardware float passthrough", dsp.floatPrecisionDsp) {
                onUpdateDsp { c -> c.copy(floatPrecisionDsp = it) }
            }
            Text("Resampler Quality", style = MaterialTheme.typography.titleSmall)
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ResamplerQuality.entries.forEach { q ->
                    FilterChip(
                        selected = dsp.resamplerQuality == q,
                        onClick = { onUpdateDsp { it.copy(resamplerQuality = q) } },
                        label = { Text(q.label) }
                    )
                }
            }
            Text("Output Dither", style = MaterialTheme.typography.titleSmall)
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                DitherMode.entries.forEach { dm ->
                    FilterChip(
                        selected = dsp.ditherMode == dm,
                        onClick = { onUpdateDsp { it.copy(ditherMode = dm) } },
                        label = { Text(dm.label) }
                    )
                }
            }
            Text("Audio Buffer Size (${dsp.bufferSizeMs} ms)", style = MaterialTheme.typography.titleSmall)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(250, 500, 1000, 1500).forEach { ms ->
                    FilterChip(
                        selected = dsp.bufferSizeMs == ms,
                        onClick = { onUpdateDsp { it.copy(bufferSizeMs = ms) } },
                        label = { Text("${ms}ms") }
                    )
                }
            }
            ToggleRow("Gapless Playback", "Seamless zero-gap transition between tracks", dsp.gaplessEnabled) {
                onUpdateDsp { c -> c.copy(gaplessEnabled = it) }
            }
            ToggleRow("Smart Volume", "Gentle volume leveling across dynamic tracks", smartVolume, onSetSmartVolume)
            ToggleRow("Skip Silence", "Automatically trim silent gaps", skipSilence, onSetSkipSilence)

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            // Sleep Timer
            Text("Sleep Timer", style = MaterialTheme.typography.titleMedium)
            if (sleepTimerActive && sleepTimerLabel != null) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Active: $sleepTimerLabel", color = com.example.ui.theme.LocalReadableAccent.current)
                    OutlinedButton(onClick = onCancelSleepTimer) { Text("Cancel") }
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf(15 to "15m", 30 to "30m", 60 to "1h", 120 to "2h").forEach { (mins, label) ->
                    FilterChip(selected = false, onClick = { onSetSleepTimer(mins, false) }, label = { Text(label) })
                }
                FilterChip(selected = false, onClick = { onSetSleepTimer(0, true) }, label = { Text("End of track") })
            }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = customMinutesText,
                    onValueChange = { customMinutesText = it.filter(Char::isDigit).take(3) },
                    label = { Text("Custom minutes") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1f)
                )
                OutlinedButton(
                    onClick = { customMinutesText.toIntOrNull()?.takeIf { it > 0 }?.let { onSetSleepTimer(it, false) } },
                    shape = RoundedCornerShape(20.dp),
                    modifier = Modifier.height(50.dp)
                ) { Text("Set") }
            }
        }
    }

    if (showSaveDialog) {
        var name by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showSaveDialog = false },
            containerColor = MaterialTheme.colorScheme.surface,
            title = { Text("Save EQ Preset") },
            text = {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Preset name (e.g. Sony WH-1000XM5)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (name.isNotBlank()) onSavePreset(name.trim())
                        showSaveDialog = false
                    },
                    enabled = name.isNotBlank()
                ) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { showSaveDialog = false }) { Text("Cancel") }
            }
        )
    }
}

@androidx.annotation.OptIn(androidx.media3.common.util.UnstableApi::class)
@Composable
private fun EqResponseCurve(dsp: DspConfig, modifier: Modifier = Modifier) {
    val accent = if (dsp.enabled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f)
    val gridColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
        modifier = modifier
    ) {
        Canvas(modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 8.dp)) {
            val midY = size.height / 2f
            // Zero dB center line + ±6dB lines
            drawLine(gridColor, Offset(0f, midY), Offset(size.width, midY), strokeWidth = 1.dp.toPx())
            drawLine(gridColor.copy(alpha = 0.25f), Offset(0f, midY * 0.5f), Offset(size.width, midY * 0.5f), strokeWidth = 0.8.dp.toPx())
            drawLine(gridColor.copy(alpha = 0.25f), Offset(0f, midY * 1.5f), Offset(size.width, midY * 1.5f), strokeWidth = 0.8.dp.toPx())

            val steps = 80
            val minLog = log10(20f)
            val maxLog = log10(20_000f)
            val path = Path()
            val fillPath = Path()

            for (i in 0..steps) {
                val frac = i.toFloat() / steps
                val freq = 10f.pow(minLog + frac * (maxLog - minLog))
                val db = PowerampDspAudioProcessor.computeFrequencyResponseDb(dsp, freq)
                val x = frac * size.width
                val y = (midY - (db / 16f) * (size.height * 0.45f)).coerceIn(4f, size.height - 4f)
                if (i == 0) {
                    path.moveTo(x, y)
                    fillPath.moveTo(x, size.height)
                    fillPath.lineTo(x, y)
                } else {
                    path.lineTo(x, y)
                    fillPath.lineTo(x, y)
                }
            }
            fillPath.lineTo(size.width, size.height)
            fillPath.close()

            drawPath(
                fillPath,
                brush = Brush.verticalGradient(listOf(accent.copy(alpha = 0.35f), accent.copy(alpha = 0.02f)))
            )
            drawPath(path, color = accent, style = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round))
        }
    }
}

@Composable
private fun GraphicBandSliders(
    freqs: List<Float>,
    levels: List<Float>,
    enabled: Boolean,
    compact: Boolean = false,
    onChangeBand: (Int, Float) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(if (compact) 4.dp else 8.dp)
    ) {
        freqs.forEachIndexed { idx, freq ->
            val db = levels.getOrElse(idx) { 0f }
            val label = when {
                freq >= 1000f -> {
                    val k = freq / 1000f
                    if (k % 1f == 0f) "${k.toInt()}k" else String.format(Locale.US, "%.1fk", k)
                }
                else -> "${freq.toInt()}"
            }
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.width(if (compact) 52.dp else 64.dp)
            ) {
                Text(
                    formatDb(db),
                    style = MaterialTheme.typography.labelSmall,
                    color = if (enabled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(2.dp))
                androidx.compose.material3.Slider(
                    value = db,
                    onValueChange = { onChangeBand(idx, it) },
                    valueRange = -15f..15f,
                    enabled = enabled,
                    modifier = Modifier.width(if (compact) 50.dp else 62.dp)
                )
                Text(
                    label,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun ParametricEqEditor(
    bands: List<ParametricBand>,
    enabled: Boolean,
    onUpdateBands: (List<ParametricBand>) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        bands.forEachIndexed { idx, band ->
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            "Band ${idx + 1} · ${band.freqHz.toInt()} Hz · ${formatDb(band.gainDb)} · Q ${String.format(Locale.US, "%.1f", band.q)}",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold)
                        )
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Switch(
                                checked = band.enabled,
                                onCheckedChange = { on ->
                                    val next = bands.toMutableList()
                                    next[idx] = band.copy(enabled = on)
                                    onUpdateBands(next)
                                },
                                enabled = enabled
                            )
                            if (bands.size > 1) {
                                IconButton(onClick = {
                                    onUpdateBands(bands.filterIndexed { i, _ -> i != idx })
                                }) {
                                    Icon(Icons.Rounded.Close, contentDescription = "Remove band", modifier = Modifier.size(16.dp))
                                }
                            }
                        }
                    }
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        ParametricFilterType.entries.forEach { ft ->
                            FilterChip(
                                selected = band.filterType == ft,
                                onClick = {
                                    val next = bands.toMutableList()
                                    next[idx] = band.copy(filterType = ft)
                                    onUpdateBands(next)
                                },
                                label = { Text(ft.label, style = MaterialTheme.typography.labelSmall) }
                            )
                        }
                    }
                    Text("Frequency (${band.freqHz.toInt()} Hz)", style = MaterialTheme.typography.labelSmall)
                    Slider(
                        value = log10(band.freqHz.coerceIn(25f, 18000f)),
                        onValueChange = { lv ->
                            val next = bands.toMutableList()
                            next[idx] = band.copy(freqHz = 10f.pow(lv))
                            onUpdateBands(next)
                        },
                        valueRange = log10(25f)..log10(18000f),
                        enabled = enabled && band.enabled
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Gain (${formatDb(band.gainDb)})", style = MaterialTheme.typography.labelSmall)
                            Slider(
                                value = band.gainDb,
                                onValueChange = { g ->
                                    val next = bands.toMutableList()
                                    next[idx] = band.copy(gainDb = g)
                                    onUpdateBands(next)
                                },
                                valueRange = -15f..15f,
                                enabled = enabled && band.enabled
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Q (${String.format(Locale.US, "%.2f", band.q)})", style = MaterialTheme.typography.labelSmall)
                            Slider(
                                value = band.q,
                                onValueChange = { q ->
                                    val next = bands.toMutableList()
                                    next[idx] = band.copy(q = q)
                                    onUpdateBands(next)
                                },
                                valueRange = 0.3f..10f,
                                enabled = enabled && band.enabled
                            )
                        }
                    }
                }
            }
        }
        if (bands.size < 64) {
            OutlinedButton(
                onClick = {
                    val nextId = (bands.maxOfOrNull { it.id } ?: 0) + 1
                    onUpdateBands(bands + ParametricBand(nextId, 1000f, 0f, 1.4f, ParametricFilterType.PEAKING))
                },
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Add Parametric Band")
            }
        }
    }
}

@Composable
private fun SignalPathInspectorCard(
    signalPath: SignalPathInfo,
    telemetry: DspTelemetry
) {
    val hasOverload = telemetry.limiterOverloadCount > 0L || telemetry.nanGuardCount > 0L
    val sourceRate = if (signalPath.sourceSampleRateHz > 0) {
        String.format(Locale.US, "%.1f kHz", signalPath.sourceSampleRateHz / 1000.0)
    } else "—"
    val sinkRate = if (telemetry.sampleRateHz > 0) {
        String.format(Locale.US, "%.1f kHz", telemetry.sampleRateHz / 1000.0)
    } else if (signalPath.outputSampleRateHz > 0) {
        String.format(Locale.US, "%.1f kHz", signalPath.outputSampleRateHz / 1000.0)
    } else "Idle"
    val bitratePart = if (signalPath.bitrateKbps > 0) " · ${signalPath.bitrateKbps} kbps" else ""

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("signal_path_inspector_card")
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Icon(
                        imageVector = if (hasOverload) Icons.Rounded.Warning else Icons.Rounded.Verified,
                        contentDescription = null,
                        tint = if (hasOverload) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = "Signal Path & Fidelity Inspector",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                Text(
                    text = if (telemetry.pureDirectActive) "BYPASS" else "64-BIT",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.primary
                )
            }
            InspectorRow(
                label = "Source",
                value = "${signalPath.codec} · ${signalPath.bitDepth}-bit · $sourceRate$bitratePart"
            )
            InspectorRow(
                label = "DSP Engine",
                value = if (telemetry.pureDirectActive) {
                    "Bypass (Untouched)"
                } else {
                    "${telemetry.internalPrecisionLabel} · ${telemetry.activeNodesSummary}"
                }
            )
            InspectorRow(
                label = "Headroom / GR",
                value = String.format(
                    Locale.US,
                    "Auto %.1f dB · Lim %.1f dB · Ovl %d",
                    telemetry.autoHeadroomDb,
                    telemetry.limiterGainReductionDb,
                    telemetry.limiterOverloadCount
                )
            )
            InspectorRow(
                label = "Output Sink",
                value = "${signalPath.outputDeviceName} · $sinkRate · ${telemetry.outputEncodingLabel}"
            )
            if (telemetry.bufferUnderrunCount > 0L || telemetry.nanGuardCount > 0L) {
                InspectorRow(
                    label = "Integrity",
                    value = "Underruns: ${telemetry.bufferUnderrunCount} · NaN guards: ${telemetry.nanGuardCount}"
                )
            }
        }
    }
}

@Composable
private fun InspectorRow(label: String, value: String) {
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
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1
        )
    }
}

private fun formatDb(db: Float): String =
    if (db > 0.05f) String.format(Locale.US, "+%.1f", db)
    else String.format(Locale.US, "%.1f", db)
