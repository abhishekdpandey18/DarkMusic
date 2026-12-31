package com.example.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Equalizer
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.audio.UsbDacStatus
import com.example.domain.model.AmbientSoundType
import com.example.domain.model.AppPreferences
import com.example.domain.model.AudioBufferPreset
import com.example.domain.model.CrossfadeCurve
import com.example.domain.model.DitherMode
import com.example.domain.model.DspConfig
import com.example.domain.model.EqMode
import com.example.domain.model.ReplayGainMode
import com.example.domain.model.ResamplerQuality
import com.example.domain.model.ReverbPreset
import com.example.domain.model.SkinConfig
import com.example.domain.model.StudioConfig
import com.example.domain.model.VocalProcessMode
import com.example.ui.theme.LocalReadableAccent

@Composable
internal fun SettingsMenuAudioDspScreen(
    prefs: AppPreferences,
    usbDacStatus: UsbDacStatus,
    highlightId: String?,
    listState: LazyListState,
    onBack: () -> Unit,
    onOpenEqualizer: () -> Unit,
    onUpdateDsp: ((DspConfig) -> DspConfig) -> Unit,
    onUpdateSkin: ((SkinConfig) -> SkinConfig) -> Unit,
    onUpdateStudio: ((StudioConfig) -> StudioConfig) -> Unit,
    onSetSkipSilence: (Boolean) -> Unit,
    onSetSmartVolume: (Boolean) -> Unit,
    onResetSection: () -> Unit,
    volumeBoostStatus: com.example.domain.model.VolumeBoostStatus = com.example.domain.model.VolumeBoostStatus(),
    onOpenVolumeBooster: () -> Unit = {}
) {
    val d = prefs.dsp
    val keys = listOf(
        "m5_eq_deck", "m5_lr_eq", "m5_dvc", "m5_stereo",
        "m5_speed_pitch", "m5_reverb", "m5_replaygain",
        "m5_precision", "m5_crossfade", "m5_buffer_size", "m5_signal_auto",
        "m5_analog_warmth", "m5_ambient_mixer", "m5_vocal_night", "m5_usb_dac_safety"
    )
    LaunchedEffect(highlightId) {
        val mapped = when (highlightId) {
            "m5_autoeq" -> "m5_eq_deck"
            "m5_tone" -> "m5_lr_eq"
            "m5_preamp_lim" -> "m5_dvc"
            "m5_dither" -> "m5_precision"
            "m5_vol_steps", "m5_play_fade" -> "m5_crossfade"
            else -> highlightId
        }
        val idx = keys.indexOf(mapped)
        if (idx >= 0) listState.animateScrollToItem(idx)
    }

    OneUiSubpageScaffold(
        menu = SettingsMenuId.AUDIO_DSP,
        onBack = onBack,
        onResetSection = onResetSection,
        listState = listState
    ) {
        item(key = "m5_volume_booster") {
            VolumeBoosterSettingsCard(
                studio = prefs.studio,
                status = volumeBoostStatus,
                onUpdateStudio = onUpdateStudio,
                onOpenVolumeBooster = onOpenVolumeBooster
            )
        }

        item(key = "m5_eq_deck") {
            OneUiHighlightCard(highlighted = highlightId in listOf("m5_eq_deck", "m5_autoeq")) {
                Row(
                    modifier = Modifier.fillMaxWidth().clickable(onClick = onOpenEqualizer).padding(vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Rounded.Equalizer, contentDescription = null, tint = LocalReadableAccent.current)
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Open Full Equalizer & DSP Deck", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = MaterialTheme.colorScheme.onSurface)
                        Text("5–32 Graphic & 64-band Parametric EQ, AutoEq .txt import & Auto-EQ rules", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Icon(Icons.Rounded.ChevronRight, contentDescription = null, tint = LocalReadableAccent.current)
                }
                OneUiToggleRow("Pure Direct Bypass", "Bit-transparent mode: bypass all EQ, tone, crossfeed & limiter", d.pureDirectBypass) { v -> onUpdateDsp { it.copy(pureDirectBypass = v) } }
                OneUiToggleRow("Enable DSP Processing", "Master bypass switch for EQ, tone & effects", d.enabled) { v -> onUpdateDsp { it.copy(enabled = v) } }
                OneUiChipSelectorRow(
                    label = "EQ Band Mode",
                    options = EqMode.entries.map { it.label },
                    selectedIndex = EqMode.entries.indexOf(d.eqMode),
                    onSelect = { i -> onUpdateDsp { it.copy(eqMode = EqMode.entries[i]) } }
                )
            }
        }

        item(key = "m5_lr_eq") {
            OneUiSectionHeader("EQ Banks & Tone")
            Spacer(modifier = Modifier.height(4.dp))
            OneUiHighlightCard(highlighted = highlightId in listOf("m5_lr_eq", "m5_tone")) {
                OneUiToggleRow("Independent L/R EQ Banks", "Separate EQ curves for Left and Right channels", d.independentLrEq) { v -> onUpdateDsp { it.copy(independentLrEq = v) } }
                OneUiToggleRow("Smooth Tone Gains", "Musical shelf response for Bass & Treble knobs", d.smoothToneGains) { v -> onUpdateDsp { it.copy(smoothToneGains = v) } }
                OneUiSliderRow("Bass Shelf Boost", String.format("%+.1f dB", d.bassDb), d.bassDb, -12f..12f) { v -> onUpdateDsp { it.copy(bassDb = v) } }
                OneUiSliderRow("Treble Shelf Boost", String.format("%+.1f dB", d.trebleDb), d.trebleDb, -12f..12f) { v -> onUpdateDsp { it.copy(trebleDb = v) } }
            }
        }

        item(key = "m5_dvc") {
            OneUiSectionHeader("Headroom & DVC")
            Spacer(modifier = Modifier.height(4.dp))
            OneUiHighlightCard(highlighted = highlightId in listOf("m5_dvc", "m5_preamp_lim")) {
                OneUiSliderRow("Preamp Gain", String.format("%+.1f dB", d.preampDb), d.preampDb, -12f..12f) { v -> onUpdateDsp { it.copy(preampDb = v) } }
                OneUiToggleRow("Auto Dynamic Headroom", "Automatically lowers gain when positive EQ boosts exceed 0 dB", d.autoHeadroomEnabled) { v -> onUpdateDsp { it.copy(autoHeadroomEnabled = v) } }
                OneUiToggleRow("Lookahead True-Peak Limiter", "Stereo-linked limiter (-0.3 dBFS ceiling) prevents clipping", d.limiterEnabled) { v -> onUpdateDsp { it.copy(limiterEnabled = v) } }
                OneUiToggleRow("Direct Volume Control (DVC)", "Extended dynamic headroom via software gain stage", d.dvcHeadroomEnabled) { v -> onUpdateDsp { it.copy(dvcHeadroomEnabled = v) } }
                if (d.dvcHeadroomEnabled) {
                    FallbackBadge("Software headroom fallback active on non-root Android devices")
                }
            }
        }

        item(key = "m5_stereo") {
            OneUiSectionHeader("Spatial & Playback")
            Spacer(modifier = Modifier.height(4.dp))
            OneUiHighlightCard(highlighted = highlightId == "m5_stereo") {
                OneUiSliderRow("Stereo Width", "${(d.stereoWidth * 100).toInt()}%", d.stereoWidth, -1f..1f) { v -> onUpdateDsp { it.copy(stereoWidth = v) } }
                OneUiSliderRow("L / R Balance", String.format("%+.0f%%", d.balance * 100f), d.balance, -1f..1f) { v -> onUpdateDsp { it.copy(balance = v) } }
                OneUiToggleRow("Mono Downmix", "Sum stereo channels for single-ear listening", d.monoDownmix) { v -> onUpdateDsp { it.copy(monoDownmix = v) } }
            }
        }

        item(key = "m5_speed_pitch") {
            OneUiHighlightCard(highlighted = highlightId == "m5_speed_pitch") {
                OneUiSliderRow("Tempo Speed", String.format("%.2fx", d.playbackSpeed), d.playbackSpeed, 0.5f..2.0f) { v -> onUpdateDsp { it.copy(playbackSpeed = v) } }
                OneUiSliderRow("Pitch Shift", String.format("%+.1f st", d.pitchSemitones), d.pitchSemitones, -12f..12f) { v -> onUpdateDsp { it.copy(pitchSemitones = v) } }
            }
        }

        item(key = "m5_reverb") {
            OneUiHighlightCard(highlighted = highlightId == "m5_reverb") {
                OneUiChipSelectorRow(
                    label = "Room Reverb Preset",
                    options = ReverbPreset.entries.map { it.label },
                    selectedIndex = ReverbPreset.entries.indexOf(d.reverbPreset),
                    onSelect = { i -> onUpdateDsp { it.copy(reverbPreset = ReverbPreset.entries[i]) } }
                )
                if (d.reverbPreset != ReverbPreset.OFF) {
                    OneUiSliderRow("Reverb Wet Mix", "${(d.reverbWet * 100).toInt()}%", d.reverbWet, 0f..0.8f) { v -> onUpdateDsp { it.copy(reverbWet = v) } }
                }
            }
        }

        item(key = "m5_replaygain") {
            OneUiHighlightCard(highlighted = highlightId == "m5_replaygain") {
                OneUiChipSelectorRow(
                    label = "ReplayGain Mode",
                    options = ReplayGainMode.entries.map { it.label },
                    selectedIndex = ReplayGainMode.entries.indexOf(d.replayGainMode),
                    onSelect = { i -> onUpdateDsp { it.copy(replayGainMode = ReplayGainMode.entries[i]) } }
                )
                OneUiSliderRow("ReplayGain Preamp", String.format("%+.1f dB", d.replayGainPreampDb), d.replayGainPreampDb, -10f..10f) { v -> onUpdateDsp { it.copy(replayGainPreampDb = v) } }
            }
        }

        item(key = "m5_precision") {
            OneUiSectionHeader("Precision & Resampling")
            Spacer(modifier = Modifier.height(4.dp))
            OneUiHighlightCard(highlighted = highlightId in listOf("m5_precision", "m5_dither")) {
                OneUiToggleRow("64-bit Float Internal DSP", "Double-precision RBJ math with float sink passthrough", d.floatPrecisionDsp) { v -> onUpdateDsp { it.copy(floatPrecisionDsp = v) } }
                OneUiChipSelectorRow(
                    label = "Resampler Quality",
                    options = ResamplerQuality.entries.map { it.label },
                    selectedIndex = ResamplerQuality.entries.indexOf(d.resamplerQuality),
                    onSelect = { i -> onUpdateDsp { it.copy(resamplerQuality = ResamplerQuality.entries[i]) } }
                )
                OneUiChipSelectorRow(
                    label = "Dither Mode",
                    options = DitherMode.entries.map { it.label },
                    selectedIndex = DitherMode.entries.indexOf(d.ditherMode),
                    onSelect = { i -> onUpdateDsp { it.copy(ditherMode = DitherMode.entries[i]) } }
                )
            }
        }

        item(key = "m5_crossfade") {
            OneUiSectionHeader("Transitions & Volume")
            Spacer(modifier = Modifier.height(4.dp))
            OneUiHighlightCard(highlighted = highlightId in listOf("m5_crossfade", "m5_vol_steps", "m5_play_fade")) {
                OneUiToggleRow("Gapless Playback", "Seamless album & live-set track transitions", d.gaplessEnabled) { v -> onUpdateDsp { it.copy(gaplessEnabled = v) } }
                OneUiSliderRow("Track Crossfade", "${d.crossfadeSeconds}s", d.crossfadeSeconds.toFloat(), 0f..10f) { v -> onUpdateDsp { it.copy(crossfadeSeconds = v.toInt()) } }
                OneUiSliderRow("Play/Pause Fade Duration", "${d.playPauseFadeMs} ms", d.playPauseFadeMs.toFloat(), 0f..1500f) { v -> onUpdateDsp { it.copy(playPauseFadeMs = v.toInt(), crossfadePauseResumeMs = v.toInt()) } }
                OneUiSliderRow("Seek Fade", "${d.crossfadeSeekMs} ms", d.crossfadeSeekMs.toFloat(), 0f..500f) { v -> onUpdateDsp { it.copy(crossfadeSeekMs = v.toInt()) } }
                val stepOptions = listOf(30, 50, 100)
                OneUiChipSelectorRow(
                    label = "Volume Steps",
                    options = stepOptions.map { "$it steps" },
                    selectedIndex = stepOptions.indexOf(d.volumeSteps).coerceAtLeast(0),
                    onSelect = { i -> onUpdateDsp { it.copy(volumeSteps = stepOptions[i]) } }
                )
            }
        }

        item(key = "m5_buffer_size") {
            OneUiHighlightCard(highlighted = highlightId == "m5_buffer_size") {
                val activeIdx = AudioBufferPreset.entries.indexOfFirst { d.bufferSizeMs <= it.bufferMs + 100 }.coerceAtLeast(1)
                OneUiChipSelectorRow(
                    label = "Audio Buffer Size",
                    options = AudioBufferPreset.entries.map { it.label },
                    selectedIndex = activeIdx,
                    onSelect = { i -> onUpdateDsp { it.copy(bufferSizeMs = AudioBufferPreset.entries[i].bufferMs) } }
                )
            }
        }

        item(key = "m5_signal_auto") {
            OneUiHighlightCard(highlighted = highlightId == "m5_signal_auto") {
                OneUiToggleRow("Show Signal Path Badge", "Codec, sample rate, bit depth & route on Now Playing", prefs.skin.showSignalPathBadge) { v -> onUpdateSkin { it.copy(showSignalPathBadge = v) } }
                OneUiToggleRow("Skip Silence", "Automatically fast-forward dead air between tracks", prefs.skipSilence, onSetSkipSilence)
                OneUiToggleRow("Silence Trimmer", "Trim quiet lead-in/out gaps during gapless transitions", d.silenceTrimmerEnabled) { v -> onUpdateDsp { it.copy(silenceTrimmerEnabled = v) } }
                OneUiToggleRow("Smart Volume Leveling", "Balance quiet and loud songs dynamically", prefs.smartVolume, onSetSmartVolume)
                OneUiToggleRow("Per-Genre Soundstage", "Slightly widen ambient/classical & tighten rock/pop", d.perGenreStageEnabled) { v -> onUpdateDsp { it.copy(perGenreStageEnabled = v) } }
            }
        }

        item(key = "m5_analog_warmth") {
            OneUiSectionHeader("Analog, Crossfeed & Psychoacoustics")
            Spacer(modifier = Modifier.height(4.dp))
            OneUiHighlightCard(highlighted = highlightId == "m5_analog_warmth") {
                OneUiToggleRow("Virtual Vinyl Needle Drop", "Play a soft needle settle & surface intro on track change", prefs.studio.vinylNeedleDropEnabled) { v -> onUpdateStudio { it.copy(vinylNeedleDropEnabled = v) } }
                OneUiSliderRow("Vinyl Surface Crackle", "${(d.vinylCrackleAmount * 100).toInt()}%", d.vinylCrackleAmount, 0f..1f) { v -> onUpdateDsp { it.copy(vinylCrackleAmount = v) } }
                OneUiSliderRow("Headphone Crossfeed", "${(d.crossfeedAmount * 100).toInt()}%", d.crossfeedAmount, 0f..1f) { v -> onUpdateDsp { it.copy(crossfeedAmount = v) } }
                OneUiSliderRow("Tube / Tape Warmth", "${(d.tubeWarmth * 100).toInt()}%", d.tubeWarmth, 0f..1f) { v -> onUpdateDsp { it.copy(tubeWarmth = v) } }
                OneUiToggleRow("Dynamic Loudness Contour", "Fletcher-Munson bass & airy high boost at low volume", d.loudnessContourEnabled) { v -> onUpdateDsp { it.copy(loudnessContourEnabled = v) } }
            }
        }

        item(key = "m5_ambient_mixer") {
            OneUiSectionHeader("Ambient Soundscape Mixer")
            Spacer(modifier = Modifier.height(4.dp))
            OneUiHighlightCard(highlighted = highlightId == "m5_ambient_mixer") {
                OneUiChipSelectorRow(
                    label = "Layered Ambience",
                    options = AmbientSoundType.entries.map { it.label },
                    selectedIndex = AmbientSoundType.entries.indexOf(d.ambientMixType),
                    onSelect = { i -> onUpdateDsp { it.copy(ambientMixType = AmbientSoundType.entries[i]) } }
                )
                if (d.ambientMixType != AmbientSoundType.OFF) {
                    OneUiSliderRow("Ambience Volume", "${(d.ambientMixVolume * 100).toInt()}%", d.ambientMixVolume, 0f..1f) { v -> onUpdateDsp { it.copy(ambientMixVolume = v) } }
                }
            }
        }

        item(key = "m5_vocal_night") {
            OneUiSectionHeader("Vocals, Night Mode & Crossfade Curve")
            Spacer(modifier = Modifier.height(4.dp))
            OneUiHighlightCard(highlighted = highlightId == "m5_vocal_night") {
                OneUiChipSelectorRow(
                    label = "Vocal Processing",
                    options = VocalProcessMode.entries.map { it.label },
                    selectedIndex = VocalProcessMode.entries.indexOf(d.vocalMode),
                    onSelect = { i -> onUpdateDsp { it.copy(vocalMode = VocalProcessMode.entries[i]) } }
                )
                if (d.vocalMode != VocalProcessMode.NORMAL) {
                    OneUiSliderRow("Vocal Effect Intensity", "${(d.vocalAmount * 100).toInt()}%", d.vocalAmount, 0f..1f) { v -> onUpdateDsp { it.copy(vocalAmount = v) } }
                }
                OneUiToggleRow("Night Mode Compressor", "Tame loud drum & chorus peaks for late-night listening", d.nightCompressorEnabled) { v -> onUpdateDsp { it.copy(nightCompressorEnabled = v) } }
                if (d.nightCompressorEnabled) {
                    OneUiSliderRow("Compression Strength", "${(d.nightCompressorAmount * 100).toInt()}%", d.nightCompressorAmount, 0f..1f) { v -> onUpdateDsp { it.copy(nightCompressorAmount = v) } }
                }
                OneUiChipSelectorRow(
                    label = "Crossfade Curve",
                    options = CrossfadeCurve.entries.map { it.label },
                    selectedIndex = CrossfadeCurve.entries.indexOf(d.crossfadeCurve),
                    onSelect = { i -> onUpdateDsp { it.copy(crossfadeCurve = CrossfadeCurve.entries[i]) } }
                )
                OneUiToggleRow("BPM-Aware Crossfade", "Match crossfade timing cleanly to track tempo", d.bpmCrossfadeEnabled) { v -> onUpdateDsp { it.copy(bpmCrossfadeEnabled = v) } }
                OneUiToggleRow("Logarithmic Sleep Fade", "Natural perceptual fade curve for sleep timer", d.logarithmicFadeEnabled) { v -> onUpdateDsp { it.copy(logarithmicFadeEnabled = v) } }
            }
        }

        item(key = "m5_usb_dac_safety") {
            OneUiSectionHeader("USB DAC, Ducking & Ear Protection")
            Spacer(modifier = Modifier.height(4.dp))
            OneUiHighlightCard(highlighted = highlightId == "m5_usb_dac_safety") {
                OneUiToggleRow("USB DAC Exclusive Mode", "Prefer direct USB-C hi-res output when attached", d.usbDacExclusiveEnabled) { v -> onUpdateDsp { it.copy(usbDacExclusiveEnabled = v) } }
                FallbackBadge(usbDacStatus.bitPerfectNote)
                OneUiSliderRow("Navigation Ducking Level", "${d.navDuckingPercent}%", d.navDuckingPercent.toFloat(), 0f..100f) { v -> onUpdateDsp { it.copy(navDuckingPercent = v.toInt()) } }
                OneUiToggleRow("Ear Protection Reminder", "Warn after continuous loud headphone listening", d.earProtectionEnabled) { v -> onUpdateDsp { it.copy(earProtectionEnabled = v) } }
                if (d.earProtectionEnabled) {
                    OneUiSliderRow("Session Reminder Limit", "${d.earProtectionLimitMin} min", d.earProtectionLimitMin.toFloat(), 15f..180f) { v -> onUpdateDsp { it.copy(earProtectionLimitMin = v.toInt()) } }
                }
            }
        }
    }
}
