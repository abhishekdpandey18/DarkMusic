package com.example.domain.model

import androidx.compose.runtime.Immutable

enum class EqMode(val label: String) {
    GRAPHIC_5("5-Band"),
    GRAPHIC_10("10-Band"),
    GRAPHIC_15("15-Band"),
    GRAPHIC_31("31-Band"),
    GRAPHIC_32("32-Band"),
    PARAMETRIC("Parametric")
}

enum class ParametricFilterType(val label: String) {
    PEAKING("Peak"),
    LOW_SHELF("Low Shelf"),
    HIGH_SHELF("High Shelf"),
    LOW_PASS("Low Pass"),
    HIGH_PASS("High Pass"),
    BAND_PASS("Band Pass")
}

enum class ReverbPreset(val label: String, val wetMix: Float, val roomSize: Float, val damping: Float) {
    OFF("Off", 0f, 0f, 0f),
    SMALL_ROOM("Small Room", 0.16f, 0.35f, 0.55f),
    STUDIO("Studio", 0.22f, 0.48f, 0.45f),
    HALL("Concert Hall", 0.34f, 0.78f, 0.30f),
    ARENA("Arena", 0.42f, 0.90f, 0.25f),
    PLATE("Warm Plate", 0.28f, 0.62f, 0.20f)
}

enum class ResamplerQuality(val label: String) {
    FAST("Fast (Low CPU)"),
    STANDARD("Standard"),
    HIGH_PRECISION("High Precision")
}

enum class DitherMode(val label: String) {
    OFF("Off"),
    TRIANGULAR("TPDF Dither"),
    SHAPED("Noise-Shaped")
}

@Immutable
data class ParametricBand(
    val id: Int,
    val freqHz: Float,
    val gainDb: Float,
    val q: Float = 1.4f,
    val filterType: ParametricFilterType = ParametricFilterType.PEAKING,
    val enabled: Boolean = true
)

enum class ReplayGainMode(val label: String) {
    OFF("Off"),
    TRACK("Track"),
    ALBUM("Album"),
    SMART("Smart")
}

enum class EqAutoRuleType(val label: String) {
    DEVICE("Output Device"),
    GENRE("Genre"),
    ALBUM("Album"),
    TRACK("Song")
}

@Immutable
data class SavedEqPreset(
    val id: Long = 0L,
    val name: String,
    val mode: EqMode = EqMode.GRAPHIC_10,
    val bands10Db: List<Float> = List(10) { 0f },
    val bands31Db: List<Float> = List(31) { 0f },
    val parametricBands: List<ParametricBand> = DEFAULT_PARAMETRIC_BANDS,
    val preampDb: Float = 0f,
    val bassDb: Float = 0f,
    val trebleDb: Float = 0f,
    val stereoWidth: Float = 0f,
    val balance: Float = 0f,
    val monoDownmix: Boolean = false
)

@Immutable
data class EqAutoRule(
    val id: Long = 0L,
    val ruleType: EqAutoRuleType,
    val matchKey: String,
    val presetId: Long
)

@Immutable
data class SignalPathInfo(
    val codec: String = "—",
    val bitDepth: Int = 16,
    val sourceSampleRateHz: Int = 44100,
    val outputSampleRateHz: Int = 48000,
    val outputDeviceName: String = "Phone Speaker",
    val outputDeviceType: String = "SPEAKER",
    val bitrateKbps: Int = 0
) {
    val badgeText: String
        get() {
            val srcKhz = formatKhz(sourceSampleRateHz)
            val outKhz = formatKhz(outputSampleRateHz)
            return "$codec • ${bitDepth}-bit / $srcKhz → $outKhz"
        }

    private fun formatKhz(hz: Int): String {
        val khz = hz / 1000f
        return if (khz % 1f == 0f) "${khz.toInt()} kHz" else String.format(java.util.Locale.US, "%.1f kHz", khz)
    }
}

@Immutable
data class DspConfig(
    val enabled: Boolean = false,
    val eqMode: EqMode = EqMode.GRAPHIC_10,
    val activePresetName: String = "Flat",
    val bands10Db: List<Float> = List(10) { 0f },
    val bands31Db: List<Float> = List(31) { 0f },
    // Independent L/R EQ channels (#19)
    val independentLrEq: Boolean = false,
    val bands10LeftDb: List<Float> = List(10) { 0f },
    val bands10RightDb: List<Float> = List(10) { 0f },
    // Up to 64 parametric bands (#18)
    val parametricBands: List<ParametricBand> = DEFAULT_PARAMETRIC_BANDS,
    val preampDb: Float = 0f,
    // Separate Bass & Treble knobs with center freq & Q (#21) + smooth tone gains (#22)
    val bassDb: Float = 0f,
    val bassFreqHz: Float = 80f,
    val bassQ: Float = 0.7f,
    val trebleDb: Float = 0f,
    val trebleFreqHz: Float = 10000f,
    val trebleQ: Float = 0.7f,
    val smoothToneGains: Boolean = true,
    val stereoWidth: Float = 0f, // -1f..1f
    val balance: Float = 0f, // -1f (L) .. +1f (R)
    val monoDownmix: Boolean = false,
    val limiterEnabled: Boolean = true,
    val dvcHeadroomEnabled: Boolean = false,
    // 10-Layer Audiophile Engine controls
    val pureDirectBypass: Boolean = false,
    val autoHeadroomEnabled: Boolean = true,
    // Reverb & Room (#28)
    val reverbPreset: ReverbPreset = ReverbPreset.OFF,
    val reverbWet: Float = 0.25f,
    // ReplayGain (#34)
    val replayGainMode: ReplayGainMode = ReplayGainMode.OFF,
    val replayGainPreampDb: Float = 0f,
    // Tempo / Speed independent of Pitch (#27)
    val playbackSpeed: Float = 1.0f,
    val pitchSemitones: Float = 0f,
    // Custom Volume Steps (#31), Precision (#32), Resampler & Dither (#33)
    val volumeSteps: Int = 30,
    val floatPrecisionDsp: Boolean = true,
    val resamplerQuality: ResamplerQuality = ResamplerQuality.HIGH_PRECISION,
    val ditherMode: DitherMode = DitherMode.TRIANGULAR,
    // Crossfade & Gapless Smoothing (#35)
    val crossfadeSeconds: Int = 0,
    val gaplessEnabled: Boolean = true,
    val fadeInOutMs: Int = 220,
    val crossfadePauseResumeMs: Int = 220,
    val crossfadeSeekMs: Int = 90,
    val bufferSizeMs: Int = 500,
    val playPauseFadeMs: Int = 220,
    // Batch 1: Analog, Spatial & Psychoacoustic DSP (Features 1, 13–25, 89)
    val vinylCrackleAmount: Float = 0f,
    val crossfeedAmount: Float = 0f,
    val tubeWarmth: Float = 0f,
    val loudnessContourEnabled: Boolean = false,
    val ambientMixType: AmbientSoundType = AmbientSoundType.OFF,
    val ambientMixVolume: Float = 0.25f,
    val vocalMode: VocalProcessMode = VocalProcessMode.NORMAL,
    val vocalAmount: Float = 0.75f,
    val nightCompressorEnabled: Boolean = false,
    val nightCompressorAmount: Float = 0.55f,
    val logarithmicFadeEnabled: Boolean = true,
    val earProtectionEnabled: Boolean = false,
    val earProtectionLimitMin: Int = 60,
    val navDuckingPercent: Int = 25,
    val silenceTrimmerEnabled: Boolean = false,
    val bpmCrossfadeEnabled: Boolean = false,
    val perGenreStageEnabled: Boolean = false,
    val usbDacExclusiveEnabled: Boolean = false,
    val crossfadeCurve: CrossfadeCurve = CrossfadeCurve.EQUAL_POWER
)

enum class AudioBufferPreset(val label: String, val bufferMs: Int) {
    SMALL("Small (Low Latency)", 200),
    MEDIUM("Medium (Balanced)", 500),
    LARGE("Large (Anti-Skip)", 1200)
}

val EQ_FREQS_5: List<Float> = listOf(60f, 230f, 910f, 3600f, 14000f)

val EQ_FREQS_10: List<Float> = listOf(31f, 62f, 125f, 250f, 500f, 1000f, 2000f, 4000f, 8000f, 16000f)

val EQ_FREQS_15: List<Float> = listOf(
    25f, 40f, 63f, 100f, 160f, 250f, 400f, 630f, 1000f, 1600f, 2500f, 4000f, 6300f, 10000f, 16000f
)

val EQ_FREQS_31: List<Float> = listOf(
    20f, 25f, 31.5f, 40f, 50f, 63f, 80f, 100f, 125f, 160f,
    200f, 250f, 315f, 400f, 500f, 630f, 800f, 1000f, 1250f, 1600f,
    2000f, 2500f, 3150f, 4000f, 5000f, 6300f, 8000f, 10000f, 12500f, 16000f, 20000f
)

val EQ_FREQS_32: List<Float> = listOf(
    16f, 20f, 25f, 31.5f, 40f, 50f, 63f, 80f, 100f, 125f, 160f,
    200f, 250f, 315f, 400f, 500f, 630f, 800f, 1000f, 1250f, 1600f,
    2000f, 2500f, 3150f, 4000f, 5000f, 6300f, 8000f, 10000f, 12500f, 16000f, 20000f
)

val DEFAULT_PARAMETRIC_BANDS: List<ParametricBand> = listOf(
    ParametricBand(1, 60f, 0f, 0.7f, ParametricFilterType.LOW_SHELF),
    ParametricBand(2, 220f, 0f, 1.4f, ParametricFilterType.PEAKING),
    ParametricBand(3, 1000f, 0f, 1.4f, ParametricFilterType.PEAKING),
    ParametricBand(4, 3800f, 0f, 1.4f, ParametricFilterType.PEAKING),
    ParametricBand(5, 11000f, 0f, 0.7f, ParametricFilterType.HIGH_SHELF)
)

val BUILT_IN_DSP_PRESETS: List<SavedEqPreset> = listOf(
    SavedEqPreset(id = -101, name = "Flat", bands10Db = List(10) { 0f }),
    SavedEqPreset(id = -102, name = "Bass & Treble", bands10Db = listOf(5f, 4f, 2f, 0f, -1f, 0f, 1f, 3f, 5f, 5f), bassDb = 3f, trebleDb = 2f),
    SavedEqPreset(id = -103, name = "Rock", bands10Db = listOf(5f, 4f, 2f, -1f, -2f, 0f, 2f, 4f, 5f, 4f), bassDb = 2f),
    SavedEqPreset(id = -104, name = "Pop", bands10Db = listOf(-1f, 1f, 3f, 4f, 3f, 1f, -1f, 1f, 2f, 2f)),
    SavedEqPreset(id = -105, name = "Classical", bands10Db = listOf(3f, 2f, 1f, 0f, -1f, 0f, 1f, 3f, 4f, 4f), stereoWidth = 0.25f),
    SavedEqPreset(id = -106, name = "Jazz", bands10Db = listOf(3f, 2f, 1f, 2f, -1f, -1f, 1f, 2f, 3f, 4f)),
    SavedEqPreset(id = -107, name = "Vocal Boost", bands10Db = listOf(-2f, -1f, 0f, 2f, 4f, 4f, 3f, 1f, 0f, -1f)),
    SavedEqPreset(id = -108, name = "Electronic", bands10Db = listOf(6f, 5f, 3f, 0f, -2f, -1f, 1f, 3f, 5f, 6f), bassDb = 4f, stereoWidth = 0.35f)
)

/** Built-in AutoEq-inspired headphone target correction library (#20). */
val BUILT_IN_AUTOEQ_PRESETS: List<SavedEqPreset> = listOf(
    SavedEqPreset(
        id = -201,
        name = "AutoEq: Harman Target",
        mode = EqMode.GRAPHIC_10,
        bands10Db = listOf(3.5f, 2.5f, 0.5f, -0.5f, 0f, 0.5f, 1.5f, 2.5f, 1.0f, 0f),
        preampDb = -3.5f
    ),
    SavedEqPreset(
        id = -202,
        name = "AutoEq: Sony WH-1000XM4",
        mode = EqMode.PARAMETRIC,
        parametricBands = listOf(
            ParametricBand(1, 105f, -4.8f, 0.7f, ParametricFilterType.LOW_SHELF),
            ParametricBand(2, 240f, -3.2f, 1.1f, ParametricFilterType.PEAKING),
            ParametricBand(3, 1800f, 2.8f, 1.6f, ParametricFilterType.PEAKING),
            ParametricBand(4, 3400f, 3.6f, 2.2f, ParametricFilterType.PEAKING),
            ParametricBand(5, 7600f, -1.8f, 2.5f, ParametricFilterType.PEAKING)
        ),
        preampDb = -3.6f
    ),
    SavedEqPreset(
        id = -203,
        name = "AutoEq: AirPods Pro 2",
        mode = EqMode.PARAMETRIC,
        parametricBands = listOf(
            ParametricBand(1, 80f, 1.8f, 0.7f, ParametricFilterType.LOW_SHELF),
            ParametricBand(2, 320f, -1.4f, 1.3f, ParametricFilterType.PEAKING),
            ParametricBand(3, 2400f, 1.9f, 1.8f, ParametricFilterType.PEAKING),
            ParametricBand(4, 6200f, -2.0f, 3.0f, ParametricFilterType.PEAKING),
            ParametricBand(5, 11000f, 1.5f, 0.7f, ParametricFilterType.HIGH_SHELF)
        ),
        preampDb = -2.2f
    ),
    SavedEqPreset(
        id = -204,
        name = "AutoEq: Sennheiser HD 600",
        mode = EqMode.PARAMETRIC,
        parametricBands = listOf(
            ParametricBand(1, 105f, 4.5f, 0.7f, ParametricFilterType.LOW_SHELF),
            ParametricBand(2, 180f, -1.2f, 1.4f, ParametricFilterType.PEAKING),
            ParametricBand(3, 3300f, -2.1f, 2.0f, ParametricFilterType.PEAKING),
            ParametricBand(4, 9500f, 1.8f, 0.9f, ParametricFilterType.HIGH_SHELF)
        ),
        preampDb = -4.5f
    ),
    SavedEqPreset(
        id = -205,
        name = "AutoEq: ATH-M50x",
        mode = EqMode.PARAMETRIC,
        parametricBands = listOf(
            ParametricBand(1, 105f, -3.5f, 0.7f, ParametricFilterType.LOW_SHELF),
            ParametricBand(2, 220f, -2.4f, 1.5f, ParametricFilterType.PEAKING),
            ParametricBand(3, 1400f, 2.6f, 1.6f, ParametricFilterType.PEAKING),
            ParametricBand(4, 4200f, 3.1f, 2.0f, ParametricFilterType.PEAKING),
            ParametricBand(5, 9200f, -3.2f, 2.8f, ParametricFilterType.PEAKING)
        ),
        preampDb = -3.1f
    ),
    SavedEqPreset(
        id = -206,
        name = "AutoEq: Beyerdynamic DT 770",
        mode = EqMode.PARAMETRIC,
        parametricBands = listOf(
            ParametricBand(1, 105f, -2.6f, 0.7f, ParametricFilterType.LOW_SHELF),
            ParametricBand(2, 210f, 2.8f, 1.8f, ParametricFilterType.PEAKING),
            ParametricBand(3, 3800f, 3.0f, 2.2f, ParametricFilterType.PEAKING),
            ParametricBand(4, 8300f, -5.2f, 3.5f, ParametricFilterType.PEAKING)
        ),
        preampDb = -3.2f
    )
)

/** Parses EqualizerAPO / AutoEq plain-text preset files into a Parametric SavedEqPreset. */
fun parseAutoEqText(name: String, rawText: String): SavedEqPreset? {
    var preamp = 0f
    val bands = mutableListOf<ParametricBand>()
    val preampRegex = Regex("""Preamp:\s*([+-]?\d+(?:\.\d+)?)\s*dB""", RegexOption.IGNORE_CASE)
    val filterRegex = Regex(
        """Filter\s+\d+:\s*ON\s+(PK|LSC|HSC|BP)\s+Fc\s+(\d+(?:\.\d+)?)\s*Hz\s+Gain\s+([+-]?\d+(?:\.\d+)?)\s*dB(?:\s+Q\s+(\d+(?:\.\d+)?))?""",
        RegexOption.IGNORE_CASE
    )
    rawText.lineSequence().forEach { line ->
        preampRegex.find(line)?.let { m ->
            preamp = m.groupValues[1].toFloatOrNull()?.coerceIn(-15f, 12f) ?: 0f
        }
        filterRegex.find(line)?.let { m ->
            if (bands.size < 64) {
                val type = when (m.groupValues[1].uppercase()) {
                    "LSC" -> ParametricFilterType.LOW_SHELF
                    "HSC" -> ParametricFilterType.HIGH_SHELF
                    "BP" -> ParametricFilterType.BAND_PASS
                    else -> ParametricFilterType.PEAKING
                }
                val fc = m.groupValues[2].toFloatOrNull()?.coerceIn(20f, 20000f) ?: return@let
                val gain = m.groupValues[3].toFloatOrNull()?.coerceIn(-15f, 15f) ?: 0f
                val q = m.groupValues[4].toFloatOrNull()?.coerceIn(0.2f, 12f) ?: 1.4f
                bands.add(ParametricBand(bands.size + 1, fc, gain, q, type, true))
            }
        }
    }
    if (bands.isEmpty()) return null
    return SavedEqPreset(
        name = name.ifBlank { "Imported AutoEq" },
        mode = EqMode.PARAMETRIC,
        parametricBands = bands,
        preampDb = preamp
    )
}
