package com.example.audio

import androidx.media3.common.C
import androidx.media3.common.audio.AudioProcessor
import androidx.media3.common.audio.AudioProcessor.AudioFormat
import androidx.media3.common.util.UnstableApi
import com.example.domain.model.AmbientSoundType
import com.example.domain.model.DitherMode
import com.example.domain.model.DspConfig
import com.example.domain.model.DspTelemetry
import com.example.domain.model.EQ_FREQS_10
import com.example.domain.model.EQ_FREQS_15
import com.example.domain.model.EQ_FREQS_31
import com.example.domain.model.EQ_FREQS_32
import com.example.domain.model.EQ_FREQS_5
import com.example.domain.model.EqMode
import com.example.domain.model.ParametricFilterType
import com.example.domain.model.ReverbPreset
import com.example.domain.model.VocalProcessMode
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.concurrent.atomic.AtomicLong
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.log10
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.math.tanh

/**
 * 10-Layer Audiophile 64-bit IEEE-754 Double DSP AudioProcessor for ExoPlayer DefaultAudioSink.
 *
 * - Layer 1: Pure Direct / Bit-Transparent Bypass (zero coloration, zero legacy audiofx stacking)
 * - Layer 2: End-to-end 64-bit Double math for PCM_16, PCM_24, PCM_32, PCM_FLOAT (zero-alloc loop)
 * - Layer 3: RBJ Cookbook biquads (PK, LSC, HSC, LP, HP, BP) w/ isolated L/R states & ~15ms smoothing
 * - Layer 4: Stereo-linked Lookahead True-Peak Limiter (-0.3 dBFS ceiling, -1.5 dBFS soft-knee tanh)
 * - Layer 5: 1-LSB TPDF Dithering & Noise Shaping on 16-bit integer output; float passthrough
 * - Layer 6: Sub-120 Hz mono-safe M/S Stereo, 700 Hz / 275 µs Crossfeed, DC-blocked 2nd-order Warmth
 * - Layer 7: Peak-capped ReplayGain (gain * peak <= -0.5 dBFS)
 * - Layer 9: Lock-free atomic diagnostics telemetry (auto headroom, limiter GR, NaN guards, underruns)
 */
@UnstableApi
class PowerampDspAudioProcessor : AudioProcessor {

    @Volatile
    private var config: DspConfig = DspConfig()

    @Volatile
    private var replayGainLinear: Double = 1.0

    @Volatile
    private var fadeGainLinear: Double = 1.0

    @Volatile
    private var visualizerEnabled: Boolean = false

    @Volatile
    private var visualizerIntervalSamples: Int = 2048

    // Double-buffered visualizer arrays (zero per-frame allocations)
    private val vizBufA = FloatArray(24)
    private val vizBufB = FloatArray(24)
    private var vizToggle = false

    private val _visualizerLevels = MutableStateFlow(vizBufA)
    val visualizerLevels: StateFlow<FloatArray> = _visualizerLevels.asStateFlow()

    private val _outputSampleRate = MutableStateFlow(48000)
    val outputSampleRate: StateFlow<Int> = _outputSampleRate.asStateFlow()

    // Lock-free atomic DSP Diagnostics telemetry
    private val processedBuffers = AtomicLong(0L)
    private val peakFrameMicros = AtomicLong(0L)
    private val slowFrameCount = AtomicLong(0L)
    private val limiterOverloadCount = AtomicLong(0L)
    private val bufferUnderrunCount = AtomicLong(0L)
    private val nanGuardCount = AtomicLong(0L)

    @Volatile
    private var activeFilterCount = 0

    @Volatile
    private var cachedAutoHeadroomDb: Float = 0f

    @Volatile
    private var lastLimiterGrDb: Float = 0f

    @Volatile
    private var activeNodesSummary: String = "Flat"

    private var inputAudioFormat: AudioFormat = AudioFormat.NOT_SET
    private var outputAudioFormat: AudioFormat = AudioFormat.NOT_SET
    private var buffer: ByteBuffer = AudioProcessor.EMPTY_BUFFER
    private var outputBuffer: ByteBuffer = AudioProcessor.EMPTY_BUFFER
    private var inputEnded = false

    // Pre-allocated 64-bit Double scratch buffers (zero allocation in queueInput)
    private var scratchL: DoubleArray = DoubleArray(0)
    private var scratchR: DoubleArray = DoubleArray(0)

    // Layer 3: Precision 64-bit RBJ Biquads with completely isolated L/R states
    private var activeFilters: Array<StereoBiquad64> = emptyArray()
    private var activeFiltersLeft: Array<StereoBiquad64> = emptyArray()
    private var activeFiltersRight: Array<StereoBiquad64> = emptyArray()
    private var useSeparateLrFilters = false
    private val bassShelf = StereoBiquad64()
    private val trebleShelf = StereoBiquad64()
    private var lastBuiltConfig: DspConfig? = null
    private var lastSampleRate: Int = 0

    // Layer 4: Stereo-linked Lookahead True-Peak Limiter
    private val peakLimiter = LookaheadPeakLimiter64()

    // Pre-allocated Schroeder reverb (Double internal math)
    private var reverbProcessor: LightweightReverb64? = null
    private var lastReverbPreset: ReverbPreset = ReverbPreset.OFF
    private var lastReverbSampleRate: Int = 0

    // Fast xorshift64 state for TPDF / noise-shaped dither (zero allocation)
    private var rngState: Long = 0x13579BDF2468ACE1L
    private var ditherErrL: Double = 0.0
    private var ditherErrR: Double = 0.0

    // Target vs. smoothed linear parameters (~15 ms exponential ramp to prevent zipper noise)
    private var targetPreGain: Double = 1.0
    private var targetDvcScale: Double = 1.0
    private var targetWidth: Double = 1.0
    private var targetBalL: Double = 1.0
    private var targetBalR: Double = 1.0
    private var targetCrossfeed: Double = 0.0
    private var targetTubeAmt: Double = 0.0

    private var smoothPreGain: Double = 1.0
    private var smoothWidth: Double = 1.0
    private var smoothBalL: Double = 1.0
    private var smoothBalR: Double = 1.0
    private var smoothCrossfeed: Double = 0.0
    private var smoothTubeAmt: Double = 0.0
    private var smoothCoeff: Double = 0.002 // updated per sample rate (~15 ms)

    // Visualizer accumulator (Float, low overhead)
    private val vizAccum = FloatArray(24)
    private var vizSampleCounter = 0
    private var prevSample = 0f
    private var lowBandState = 0f
    private var midBandState = 0f

    // Layer 6: Phase-coherent Psychoacoustic states (Double, sample-rate scaled)
    // Binaural Crossfeed: 256-sample ring buffer covers 275 µs up to 768 kHz
    private val crossfeedDelayL = DoubleArray(256)
    private val crossfeedDelayR = DoubleArray(256)
    private var crossfeedWriteIdx = 0
    private var crossfeedDelaySamples = 13 // ~275 µs at 48 kHz
    private var crossfeedLpAlpha = 0.088 // ~700 Hz at 48 kHz
    private var crossfeedLpL = 0.0
    private var crossfeedLpR = 0.0

    // 120 Hz mono-coherent bass crossover for M/S stereo widening
    private var stereoBassAlpha = 0.0156
    private var stereoBassL = 0.0
    private var stereoBassR = 0.0

    // Tube warmth gentle DC blocker
    private var tubeDcPrevX_L = 0.0
    private var tubeDcPrevY_L = 0.0
    private var tubeDcPrevX_R = 0.0
    private var tubeDcPrevY_R = 0.0

    // Loudness contour (calibrated 80 Hz LP + gentle 10 kHz air LP)
    private var loudBassAlpha = 0.01
    private var loudHighAlpha = 0.45
    private var loudBassL = 0.0
    private var loudBassR = 0.0
    private var loudLpForHighL = 0.0
    private var loudLpForHighR = 0.0

    // Night Mode Compressor (~8 ms attack, ~160 ms release)
    private var compAttackAlpha = 0.003
    private var compReleaseAlpha = 0.00013
    private var compEnvelope = 0.0

    // Ambient / Vinyl Crackle states (softly shaped, zero harsh spikes)
    private var ambientBrownState = 0.0
    private var ambientLpState = 0.0
    private var needleDropSamplesLeft = 0
    private var needleDropTotalSamples = 1

    // Sub-80 Hz beat-synced haptic pulse detector
    private val _beatPulseSeq = MutableStateFlow(0L)
    val beatPulseSeq: StateFlow<Long> = _beatPulseSeq.asStateFlow()
    private var beatLowState = 0.0
    private var beatCooldownSamples = 0
    private var beatEnabled = false

    fun setBeatPulseActive(active: Boolean) {
        beatEnabled = active
    }

    fun triggerVinylNeedleDrop(durationMs: Int = 380) {
        val sr = _outputSampleRate.value.coerceAtLeast(16000)
        val total = (sr * durationMs) / 1000
        needleDropTotalSamples = total.coerceAtLeast(1)
        needleDropSamplesLeft = total
    }

    fun updateConfig(newConfig: DspConfig) {
        config = newConfig
    }

    /**
     * Layer 7: Peak-capped ReplayGain.
     * Ensures positive boost never drives known track peaks above -0.5 dBFS (0.94406).
     */
    fun setReplayGain(db: Float, peakLinear: Float = 1.0f) {
        val clampedDb = db.coerceIn(-18.0f, 12.0f).toDouble()
        var linear = 10.0.pow(clampedDb / 20.0)
        val safePeak = peakLinear.toDouble().coerceAtLeast(0.0)
        if (safePeak > 0.0 && linear > 1.0) {
            val maxSafeLinear = REPLAY_GAIN_PEAK_CEILING / safePeak
            if (linear > maxSafeLinear) {
                linear = maxSafeLinear
            }
        }
        replayGainLinear = linear.coerceIn(0.05, 4.0)
    }

    fun setReplayGainDb(db: Float) {
        setReplayGain(db, peakLinear = 1.0f)
    }

    fun setFadeGain(gain: Float) {
        fadeGainLinear = gain.toDouble().coerceIn(0.0, 1.0)
    }

    fun setVisualizerActive(active: Boolean) {
        visualizerEnabled = active
        if (!active) {
            vizBufA.fill(0f)
            vizBufB.fill(0f)
            vizAccum.fill(0f)
            vizSampleCounter = 0
            _visualizerLevels.value = if (vizToggle) vizBufB else vizBufA
            vizToggle = !vizToggle
        }
    }

    fun setVisualizerIntervalSamples(samples: Int) {
        visualizerIntervalSamples = samples.coerceIn(512, 8192)
    }

    fun incrementUnderrunCount() {
        bufferUnderrunCount.incrementAndGet()
    }

    fun getTelemetry(): DspTelemetry = DspTelemetry(
        processedBuffers = processedBuffers.get(),
        peakFrameMicros = peakFrameMicros.get(),
        slowFrameCount = slowFrameCount.get(),
        activeFilterCount = activeFilterCount,
        sampleRateHz = _outputSampleRate.value,
        bufferMs = config.bufferSizeMs,
        bufferUnderrunCount = bufferUnderrunCount.get(),
        autoHeadroomDb = cachedAutoHeadroomDb,
        limiterGainReductionDb = lastLimiterGrDb,
        limiterOverloadCount = limiterOverloadCount.get(),
        internalPrecisionLabel = if (config.pureDirectBypass) "Bypass (Untouched)" else "64-bit Float",
        outputEncodingLabel = encodingLabel(outputAudioFormat.encoding),
        pureDirectActive = config.pureDirectBypass,
        nanGuardCount = nanGuardCount.get(),
        activeNodesSummary = activeNodesSummary
    )

    fun getLimiterOverloadCount(): Long = limiterOverloadCount.get()

    fun resetLimiterOverloadCount() {
        limiterOverloadCount.set(0L)
        lastLimiterGrDb = 0f
    }

    fun resetTelemetry() {
        processedBuffers.set(0L)
        peakFrameMicros.set(0L)
        slowFrameCount.set(0L)
        limiterOverloadCount.set(0L)
        bufferUnderrunCount.set(0L)
        nanGuardCount.set(0L)
        lastLimiterGrDb = 0f
    }

    private fun encodingLabel(encoding: Int): String = when (encoding) {
        C.ENCODING_PCM_FLOAT -> "32-bit Float"
        C.ENCODING_PCM_32BIT -> "PCM 32-bit"
        C.ENCODING_PCM_24BIT -> "PCM 24-bit"
        C.ENCODING_PCM_16BIT -> "PCM 16-bit"
        else -> "PCM"
    }

    private fun bytesPerSample(encoding: Int): Int = when (encoding) {
        C.ENCODING_PCM_16BIT -> 2
        C.ENCODING_PCM_24BIT -> 3
        C.ENCODING_PCM_32BIT, C.ENCODING_PCM_FLOAT -> 4
        else -> 0
    }

    override fun configure(inputAudioFormat: AudioFormat): AudioFormat {
        val enc = inputAudioFormat.encoding
        if (enc != C.ENCODING_PCM_16BIT &&
            enc != C.ENCODING_PCM_24BIT &&
            enc != C.ENCODING_PCM_32BIT &&
            enc != C.ENCODING_PCM_FLOAT
        ) {
            throw AudioProcessor.UnhandledAudioFormatException(inputAudioFormat)
        }
        this.inputAudioFormat = inputAudioFormat
        this.outputAudioFormat = inputAudioFormat
        val sr = inputAudioFormat.sampleRate.coerceAtLeast(8000)
        _outputSampleRate.value = sr
        configureSampleRateConstants(sr)
        peakLimiter.configure(sr)
        rebuildFiltersIfNeeded(sr, force = true, snapImmediate = true)
        return outputAudioFormat
    }

    private fun configureSampleRateConstants(sampleRate: Int) {
        val fs = sampleRate.toDouble().coerceAtLeast(8000.0)
        smoothCoeff = (1.0 - exp(-1.0 / (fs * 0.015))).coerceIn(0.0005, 0.25)
        crossfeedDelaySamples = (fs * 0.000275).toInt().coerceIn(4, 240)
        crossfeedLpAlpha = (1.0 - exp(-2.0 * PI * 700.0 / fs)).coerceIn(0.01, 0.95)
        stereoBassAlpha = (1.0 - exp(-2.0 * PI * 120.0 / fs)).coerceIn(0.001, 0.35)
        loudBassAlpha = (1.0 - exp(-2.0 * PI * 85.0 / fs)).coerceIn(0.001, 0.3)
        loudHighAlpha = (1.0 - exp(-2.0 * PI * 9000.0 / fs)).coerceIn(0.05, 0.92)
        compAttackAlpha = (1.0 - exp(-1.0 / (fs * 0.008))).coerceIn(0.0005, 0.2)
        compReleaseAlpha = (1.0 - exp(-1.0 / (fs * 0.160))).coerceIn(0.00002, 0.05)
    }

    override fun isActive(): Boolean = inputAudioFormat != AudioFormat.NOT_SET

    override fun queueInput(inputBuffer: ByteBuffer) {
        val remaining = inputBuffer.remaining()
        if (remaining == 0) return

        val startNs = System.nanoTime()
        val cfg = config
        val sampleRate = inputAudioFormat.sampleRate.coerceAtLeast(8000)
        val channels = inputAudioFormat.channelCount.coerceAtLeast(1)
        val encoding = inputAudioFormat.encoding
        val bps = bytesPerSample(encoding)
        if (bps == 0) return

        val frameSize = bps * channels
        val frames = remaining / frameSize
        if (frames <= 0) return

        // Grow output ByteBuffer only when capacity is insufficient
        if (buffer.capacity() < remaining) {
            buffer = ByteBuffer.allocateDirect(remaining).order(ByteOrder.LITTLE_ENDIAN)
        } else {
            buffer.clear()
            buffer.order(ByteOrder.LITTLE_ENDIAN)
        }
        inputBuffer.order(ByteOrder.LITTLE_ENDIAN)

        // LAYER 1: True Bit-Transparent Pure Direct Bypass — untouched copy, zero DSP coloration
        if (cfg.pureDirectBypass) {
            lastLimiterGrDb = 0f
            cachedAutoHeadroomDb = 0f
            activeFilterCount = 0
            activeNodesSummary = "Pure Direct Bypass"
            val oldLimit = inputBuffer.limit()
            inputBuffer.limit(inputBuffer.position() + frames * frameSize)
            buffer.put(inputBuffer)
            inputBuffer.limit(oldLimit)
            buffer.flip()
            outputBuffer = buffer
            recordTimingTelemetry(startNs, frames, sampleRate)
            return
        }

        rebuildFiltersIfNeeded(sampleRate, force = false, snapImmediate = false)

        // Grow 64-bit Double scratch arrays only when a larger frame batch arrives
        if (scratchL.size < frames) {
            scratchL = DoubleArray(frames)
            scratchR = DoubleArray(frames)
        }

        // LAYER 2: Decode PCM_16 / PCM_24 / PCM_32 / PCM_FLOAT -> normalized Double [-1.0, +1.0]
        val sL = scratchL
        val sR = scratchR
        val extraChannels = channels - 2
        when (encoding) {
            C.ENCODING_PCM_16BIT -> {
                for (f in 0 until frames) {
                    val l = inputBuffer.short.toDouble() / 32768.0
                    val r = if (channels >= 2) inputBuffer.short.toDouble() / 32768.0 else l
                    if (extraChannels > 0) inputBuffer.position(inputBuffer.position() + extraChannels * 2)
                    sL[f] = l
                    sR[f] = r
                }
            }
            C.ENCODING_PCM_24BIT -> {
                for (f in 0 until frames) {
                    val l = readPcm24Sample(inputBuffer)
                    val r = if (channels >= 2) readPcm24Sample(inputBuffer) else l
                    if (extraChannels > 0) inputBuffer.position(inputBuffer.position() + extraChannels * 3)
                    sL[f] = l
                    sR[f] = r
                }
            }
            C.ENCODING_PCM_32BIT -> {
                for (f in 0 until frames) {
                    val l = inputBuffer.int.toDouble() / 2147483648.0
                    val r = if (channels >= 2) inputBuffer.int.toDouble() / 2147483648.0 else l
                    if (extraChannels > 0) inputBuffer.position(inputBuffer.position() + extraChannels * 4)
                    sL[f] = l
                    sR[f] = r
                }
            }
            C.ENCODING_PCM_FLOAT -> {
                for (f in 0 until frames) {
                    val l = inputBuffer.float.toDouble()
                    val r = if (channels >= 2) inputBuffer.float.toDouble() else l
                    if (extraChannels > 0) inputBuffer.position(inputBuffer.position() + extraChannels * 4)
                    sL[f] = l
                    sR[f] = r
                }
            }
        }

        val desiredPreGain = targetPreGain * replayGainLinear * fadeGainLinear * targetDvcScale
        val useEq = cfg.enabled
        val useBass = useEq && abs(cfg.bassDb) > 0.05f
        val useTreble = useEq && abs(cfg.trebleDb) > 0.05f
        val useWidth = useEq && !cfg.monoDownmix && (abs(cfg.stereoWidth) > 0.01f || cfg.perGenreStageEnabled)
        val useLimiter = cfg.limiterEnabled
        val mono = cfg.monoDownmix
        val separateLr = useSeparateLrFilters
        val filters = activeFilters
        val filtersL = activeFiltersLeft
        val filtersR = activeFiltersRight
        val filterCount = if (separateLr) filtersL.size else filters.size
        val rev = if (useEq && cfg.reverbPreset != ReverbPreset.OFF && cfg.reverbWet > 0.01f) reverbProcessor else null
        val revWet = cfg.reverbWet.toDouble().coerceIn(0.0, 0.70)
        val ditherMode = cfg.ditherMode
        val vocalMode = cfg.vocalMode
        val vocalAmt = cfg.vocalAmount.toDouble().coerceIn(0.0, 1.0)
        val nightComp = cfg.nightCompressorEnabled
        val nightAmt = cfg.nightCompressorAmount.toDouble().coerceIn(0.0, 1.0)
        val loudnessOn = cfg.loudnessContourEnabled
        val vinylAmt = cfg.vinylCrackleAmount.toDouble().coerceIn(0.0, 1.0)
        val ambType = cfg.ambientMixType
        val ambVol = cfg.ambientMixVolume.toDouble().coerceIn(0.0, 0.65)
        val coeffStep = smoothCoeff
        var maxGrThisBlock = 0.0

        val flatTransparent = !useEq &&
            abs(desiredPreGain - 1.0) < 1e-5 &&
            abs(smoothPreGain - 1.0) < 1e-5 &&
            !mono &&
            targetCrossfeed < 0.005 && smoothCrossfeed < 0.005 &&
            targetTubeAmt < 0.005 && smoothTubeAmt < 0.005 &&
            vocalMode == VocalProcessMode.NORMAL &&
            !loudnessOn && !nightComp &&
            needleDropSamplesLeft == 0 && vinylAmt < 0.005 &&
            ambType == AmbientSoundType.OFF

        for (f in 0 until frames) {
            var left = sL[f]
            var right = sR[f]

            if (!flatTransparent) {
                // Smooth parameter ramps (~15 ms) eliminate zipper noise during slider sweeps
                smoothPreGain += (desiredPreGain - smoothPreGain) * coeffStep
                smoothWidth += (targetWidth - smoothWidth) * coeffStep
                smoothBalL += (targetBalL - smoothBalL) * coeffStep
                smoothBalR += (targetBalR - smoothBalR) * coeffStep
                smoothCrossfeed += (targetCrossfeed - smoothCrossfeed) * coeffStep
                smoothTubeAmt += (targetTubeAmt - smoothTubeAmt) * coeffStep

                left *= smoothPreGain
                right *= smoothPreGain

                // Vocal Isolator / Boost (M/S center processing, OFF by default)
                if (vocalMode == VocalProcessMode.KARAOKE_REDUCE && !mono) {
                    val mid = 0.5 * (left + right)
                    val side = 0.5 * (left - right)
                    val cut = 1.0 - (vocalAmt * 0.85)
                    val sideGain = 1.0 + vocalAmt * 0.15
                    left = mid * cut + side * sideGain
                    right = mid * cut - side * sideGain
                } else if (vocalMode == VocalProcessMode.VOCAL_BOOST) {
                    val mid = 0.5 * (left + right)
                    val side = 0.5 * (left - right)
                    val boost = 1.0 + (vocalAmt * 0.40)
                    left = mid * boost + side * 0.90
                    right = mid * boost - side * 0.90
                }

                // LAYER 3: Precision 64-bit RBJ Biquad Bank with isolated L/R states
                if (useEq) {
                    if (separateLr) {
                        for (i in 0 until filterCount) {
                            left = filtersL[i].processLeft(left, coeffStep)
                            right = filtersR[i].processRight(right, coeffStep)
                        }
                    } else {
                        for (i in 0 until filterCount) {
                            val fl = filters[i]
                            left = fl.processLeft(left, coeffStep)
                            right = fl.processRight(right, coeffStep)
                        }
                    }
                    if (useBass) {
                        left = bassShelf.processLeft(left, coeffStep)
                        right = bassShelf.processRight(right, coeffStep)
                    }
                    if (useTreble) {
                        left = trebleShelf.processLeft(left, coeffStep)
                        right = trebleShelf.processRight(right, coeffStep)
                    }

                    if (rev != null) {
                        val wetL = rev.processLeft(left)
                        val wetR = rev.processRight(right)
                        left = left * (1.0 - revWet * 0.35) + wetL * revWet
                        right = right * (1.0 - revWet * 0.35) + wetR * revWet
                    }

                    // LAYER 6: Mono / Bass-Coherent M/S Stereo Widening (< 120 Hz stays centered)
                    if (mono) {
                        val m = 0.5 * (left + right)
                        left = m
                        right = m
                    } else if (useWidth) {
                        stereoBassL += (left - stereoBassL) * stereoBassAlpha
                        stereoBassR += (right - stereoBassR) * stereoBassAlpha
                        val lowMono = 0.5 * (stereoBassL + stereoBassR)
                        val hiL = left - stereoBassL
                        val hiR = right - stereoBassR
                        val hiMid = 0.5 * (hiL + hiR)
                        val hiSide = 0.5 * (hiL - hiR) * smoothWidth
                        left = lowMono + hiMid + hiSide
                        right = lowMono + hiMid - hiSide
                    }

                    left *= smoothBalL
                    right *= smoothBalR
                }

                // LAYER 6: Binaural Crossfeed (~275 µs sample-rate-scaled delay + ~700 Hz LP)
                if (smoothCrossfeed > 0.005 && !mono) {
                    val readIdx = (crossfeedWriteIdx - crossfeedDelaySamples + 256) and 255
                    crossfeedDelayL[crossfeedWriteIdx] = left
                    crossfeedDelayR[crossfeedWriteIdx] = right
                    crossfeedLpL += (crossfeedDelayR[readIdx] - crossfeedLpL) * crossfeedLpAlpha
                    crossfeedLpR += (crossfeedDelayL[readIdx] - crossfeedLpR) * crossfeedLpAlpha
                    val bleed = smoothCrossfeed * 0.30
                    val dryScale = 1.0 - bleed * 0.30
                    left = left * dryScale + crossfeedLpL * bleed
                    right = right * dryScale + crossfeedLpR * bleed
                    crossfeedWriteIdx = (crossfeedWriteIdx + 1) and 255
                }

                // LAYER 6: Subtle DC-blocked 2nd-order Tube/Tape Warmth (OFF by default)
                if (smoothTubeAmt > 0.005) {
                    val drive = 1.0 + smoothTubeAmt * 0.85
                    val k2 = 0.045 * smoothTubeAmt
                    val satL = (tanh(left * drive) + k2 * left * left) / (1.0 + smoothTubeAmt * 0.25)
                    val satR = (tanh(right * drive) + k2 * right * right) / (1.0 + smoothTubeAmt * 0.25)
                    val dcL = satL - tubeDcPrevX_L + 0.995 * tubeDcPrevY_L
                    val dcR = satR - tubeDcPrevX_R + 0.995 * tubeDcPrevY_R
                    tubeDcPrevX_L = satL; tubeDcPrevY_L = dcL
                    tubeDcPrevX_R = satR; tubeDcPrevY_R = dcR
                    left = dcL
                    right = dcR
                }

                // Dynamic Loudness Contour (calibrated 85 Hz bass + smooth 9 kHz air)
                if (loudnessOn) {
                    loudBassL += (left - loudBassL) * loudBassAlpha
                    loudBassR += (right - loudBassR) * loudBassAlpha
                    loudLpForHighL += (left - loudLpForHighL) * loudHighAlpha
                    loudLpForHighR += (right - loudLpForHighR) * loudHighAlpha
                    val airL = left - loudLpForHighL
                    val airR = right - loudLpForHighR
                    left += loudBassL * 0.22 + airL * 0.08
                    right += loudBassR * 0.22 + airR * 0.08
                }

                // Night Mode Compressor (~8 ms attack, ~160 ms release, OFF by default)
                if (nightComp) {
                    val peak = max(abs(left), abs(right))
                    val alpha = if (peak > compEnvelope) compAttackAlpha else compReleaseAlpha
                    compEnvelope += (peak - compEnvelope) * alpha
                    val threshold = 0.24
                    val makeup = 1.12 + nightAmt * 0.16
                    val gain = if (compEnvelope > threshold) {
                        val over = compEnvelope / threshold
                        val ratio = 1.0 + nightAmt * 2.5
                        (over.pow((1.0 / ratio) - 1.0)) * makeup
                    } else {
                        makeup
                    }
                    left *= gain
                    right *= gain
                }

                // Virtual Vinyl Needle Drop (smoothly enveloped, zero harsh raw pops)
                if (needleDropSamplesLeft > 0) {
                    val env = needleDropSamplesLeft.toDouble() / needleDropTotalSamples.toDouble()
                    val thump = sin(needleDropSamplesLeft * 0.025) * 0.04 * env
                    val n = nextUnitDouble() * 0.022 * env + thump
                    left += n
                    right += n
                    needleDropSamplesLeft--
                }
                if (vinylAmt > 0.005) {
                    val white = nextUnitDouble()
                    val tick = if (abs(white) > 0.496) white * 0.18 else 0.0
                    val dust = (white * 0.010 + tick) * vinylAmt
                    left += dust
                    right += dust * 0.94
                }

                // Ambient Soundscape Mixer
                if (ambType != AmbientSoundType.OFF && ambVol > 0.005) {
                    val w = nextUnitDouble()
                    val amb = when (ambType) {
                        AmbientSoundType.RAIN -> {
                            ambientLpState = ambientLpState * 0.72 + w * 0.28
                            (ambientLpState * 0.55 + w * 0.18) * ambVol * 0.30
                        }
                        AmbientSoundType.FIREPLACE -> {
                            ambientBrownState = (ambientBrownState + w * 0.03).coerceIn(-0.45, 0.45)
                            val crackle = if (abs(w) > 0.492) w * 0.28 else 0.0
                            (ambientBrownState * 0.30 + crackle) * ambVol * 0.34
                        }
                        AmbientSoundType.CAFE -> {
                            ambientBrownState = (ambientBrownState + w * 0.02).coerceIn(-0.4, 0.4)
                            ambientLpState = ambientLpState * 0.88 + w * 0.12
                            (ambientBrownState * 0.35 + ambientLpState * 0.28) * ambVol * 0.30
                        }
                        AmbientSoundType.VINYL_DUST -> {
                            val pop = if (abs(w) > 0.495) w * 0.25 else 0.0
                            (w * 0.015 + pop) * ambVol * 0.38
                        }
                        AmbientSoundType.BROWN_NOISE -> {
                            ambientBrownState = (ambientBrownState + w * 0.03).coerceIn(-0.55, 0.55)
                            ambientBrownState * ambVol * 0.28
                        }
                        AmbientSoundType.OFF -> 0.0
                    }
                    left += amb
                    right += amb * 0.96
                }
            }

            // NaN / Infinity safety guard (Layer 3 mandate)
            if (!left.isFinite()) {
                left = 0.0
                nanGuardCount.incrementAndGet()
            }
            if (!right.isFinite()) {
                right = 0.0
                nanGuardCount.incrementAndGet()
            }

            // Sub-80 Hz Beat Peak Pulse Detector
            if (beatEnabled) {
                val monoSample = 0.5 * (left + right)
                beatLowState = beatLowState * 0.985 + monoSample * 0.015
                if (beatCooldownSamples > 0) {
                    beatCooldownSamples--
                } else if (abs(beatLowState) > 0.29) {
                    _beatPulseSeq.value = _beatPulseSeq.value + 1L
                    beatCooldownSamples = (sampleRate * 0.28).toInt().coerceAtLeast(3000)
                }
            }

            // LAYER 4: Stereo-Linked Lookahead True-Peak Limiter (-0.3 dBFS ceiling + soft-knee tanh)
            if (useLimiter) {
                peakLimiter.processStereo(left, right)
                left = peakLimiter.outL
                right = peakLimiter.outR
                val grDb = peakLimiter.lastGainReductionDb
                if (grDb > maxGrThisBlock) maxGrThisBlock = grDb
                if (grDb > 0.2) limiterOverloadCount.incrementAndGet()
            } else {
                if (abs(left) > 1.0 || abs(right) > 1.0) {
                    limiterOverloadCount.incrementAndGet()
                }
                left = left.coerceIn(-1.0, 1.0)
                right = right.coerceIn(-1.0, 1.0)
            }

            if (visualizerEnabled) {
                accumulateVisualizer(left.toFloat(), right.toFloat())
            }

            // LAYER 5: Output Formatting & TPDF Dither
            when (encoding) {
                C.ENCODING_PCM_16BIT -> {
                    val outL = quantize16WithDither(left * 32767.0, ditherMode, isLeft = true)
                    buffer.putShort(outL)
                    if (channels >= 2) {
                        val outR = quantize16WithDither(right * 32767.0, ditherMode, isLeft = false)
                        buffer.putShort(outR)
                    }
                    for (c in 0 until extraChannels) buffer.putShort(0)
                }
                C.ENCODING_PCM_24BIT -> {
                    writePcm24Sample(buffer, left)
                    if (channels >= 2) writePcm24Sample(buffer, right)
                    for (c in 0 until extraChannels) {
                        buffer.put(0); buffer.put(0); buffer.put(0)
                    }
                }
                C.ENCODING_PCM_32BIT -> {
                    buffer.putInt((left.coerceIn(-1.0, 1.0) * 2147483647.0).toInt())
                    if (channels >= 2) buffer.putInt((right.coerceIn(-1.0, 1.0) * 2147483647.0).toInt())
                    for (c in 0 until extraChannels) buffer.putInt(0)
                }
                C.ENCODING_PCM_FLOAT -> {
                    buffer.putFloat(left.toFloat())
                    if (channels >= 2) buffer.putFloat(right.toFloat())
                    for (c in 0 until extraChannels) buffer.putFloat(0f)
                }
            }
        }

        // Decay HUD limiter GR readout smoothly
        val prevGr = lastLimiterGrDb.toDouble()
        lastLimiterGrDb = (if (maxGrThisBlock > prevGr) maxGrThisBlock else prevGr * 0.80).toFloat()

        if (visualizerEnabled && vizSampleCounter >= visualizerIntervalSamples) {
            emitVisualizerFrame()
        }

        buffer.flip()
        outputBuffer = buffer
        recordTimingTelemetry(startNs, frames, sampleRate)
    }

    private fun recordTimingTelemetry(startNs: Long, frames: Int, sampleRate: Int) {
        val elapsedMicros = (System.nanoTime() - startNs) / 1_000L
        processedBuffers.incrementAndGet()
        var prevPeak = peakFrameMicros.get()
        while (elapsedMicros > prevPeak && !peakFrameMicros.compareAndSet(prevPeak, elapsedMicros)) {
            prevPeak = peakFrameMicros.get()
        }
        val budgetMicros = if (sampleRate > 0) (frames.toLong() * 1_000_000L) / sampleRate else 20_000L
        if (budgetMicros > 0L && elapsedMicros > (budgetMicros * 85L) / 100L) {
            slowFrameCount.incrementAndGet()
        }
    }

    private fun readPcm24Sample(buf: ByteBuffer): Double {
        val b0 = buf.get().toInt() and 0xFF
        val b1 = buf.get().toInt() and 0xFF
        val b2 = buf.get().toInt() // signed MSB
        val raw = (b2 shl 16) or (b1 shl 8) or b0
        return raw.toDouble() / 8388608.0
    }

    private fun writePcm24Sample(buf: ByteBuffer, sample: Double) {
        val v = (sample.coerceIn(-1.0, 1.0) * 8388607.0).toInt().coerceIn(-8388608, 8388607)
        buf.put((v and 0xFF).toByte())
        buf.put(((v ushr 8) and 0xFF).toByte())
        buf.put(((v ushr 16) and 0xFF).toByte())
    }

    private fun accumulateVisualizer(left: Float, right: Float) {
        val sample = 0.5f * (left + right)
        lowBandState = lowBandState * 0.94f + sample * 0.06f
        midBandState = midBandState * 0.72f + (sample - lowBandState) * 0.28f
        val highSample = sample - prevSample
        prevSample = sample

        val lowMag = abs(lowBandState)
        val midMag = abs(midBandState)
        val highMag = abs(highSample)

        val bucket = vizSampleCounter % 24
        val blended = when {
            bucket < 7 -> lowMag * 1.8f + midMag * 0.3f
            bucket < 16 -> midMag * 1.9f + lowMag * 0.25f + highMag * 0.35f
            else -> highMag * 2.1f + midMag * 0.35f
        }
        vizAccum[bucket] = max(vizAccum[bucket], blended)
        vizSampleCounter++
    }

    private fun emitVisualizerFrame() {
        val prev = _visualizerLevels.value
        val target = if (vizToggle) vizBufB else vizBufA
        vizToggle = !vizToggle
        for (i in 0 until 24) {
            val raw = (vizAccum[i] * 2.8f).coerceIn(0f, 1f)
            vizAccum[i] = 0f
            target[i] = if (raw > prev[i]) prev[i] * 0.3f + raw * 0.7f
            else prev[i] * 0.78f + raw * 0.22f
        }
        vizSampleCounter = 0
        _visualizerLevels.value = target
    }

    private fun nextUnitDouble(): Double {
        var x = rngState
        x = x xor (x shl 13)
        x = x xor (x ushr 7)
        x = x xor (x shl 17)
        rngState = x
        return ((x ushr 11).toDouble() / (1L shl 53).toDouble()) - 0.5
    }

    private fun quantize16WithDither(sampleScaled: Double, mode: DitherMode, isLeft: Boolean): Short {
        return when (mode) {
            DitherMode.OFF -> sampleScaled.toInt().coerceIn(-32768, 32767).toShort()
            DitherMode.TRIANGULAR -> {
                val tpdf = nextUnitDouble() + nextUnitDouble() // [-1.0, +1.0] 1-LSB TPDF
                (sampleScaled + tpdf).toInt().coerceIn(-32768, 32767).toShort()
            }
            DitherMode.SHAPED -> {
                val err = if (isLeft) ditherErrL else ditherErrR
                val tpdf = (nextUnitDouble() + nextUnitDouble()) * 0.7
                val dithered = sampleScaled + tpdf + err * 0.5
                val q = dithered.toInt().coerceIn(-32768, 32767)
                if (isLeft) ditherErrL = sampleScaled - q else ditherErrR = sampleScaled - q
                q.toShort()
            }
        }
    }

    private fun computeAutoHeadroomDb(cfg: DspConfig): Double {
        if (!cfg.enabled || !cfg.autoHeadroomEnabled) return 0.0
        var maxPositive = 0.0
        if (cfg.bassDb > maxPositive) maxPositive = cfg.bassDb.toDouble()
        if (cfg.trebleDb > maxPositive) maxPositive = cfg.trebleDb.toDouble()

        val eqMax = when (cfg.eqMode) {
            EqMode.GRAPHIC_5 -> interpolateGains(EQ_FREQS_10, cfg.bands10Db, EQ_FREQS_5).maxOrNull() ?: 0f
            EqMode.GRAPHIC_10 -> {
                if (cfg.independentLrEq) {
                    max(cfg.bands10LeftDb.maxOrNull() ?: 0f, cfg.bands10RightDb.maxOrNull() ?: 0f)
                } else cfg.bands10Db.maxOrNull() ?: 0f
            }
            EqMode.GRAPHIC_15 -> interpolateGains(EQ_FREQS_10, cfg.bands10Db, EQ_FREQS_15).maxOrNull() ?: 0f
            EqMode.GRAPHIC_31 -> cfg.bands31Db.maxOrNull() ?: 0f
            EqMode.GRAPHIC_32 -> interpolateGains(EQ_FREQS_31, cfg.bands31Db, EQ_FREQS_32).maxOrNull() ?: 0f
            EqMode.PARAMETRIC -> cfg.parametricBands.filter { it.enabled }.maxOfOrNull { it.gainDb } ?: 0f
        }
        val totalPeak = maxPositive + max(0.0, eqMax.toDouble())
        return if (totalPeak > 0.05) -totalPeak.coerceIn(0.0, 15.0) else 0.0
    }

    private fun buildNodesSummary(cfg: DspConfig): String {
        if (cfg.pureDirectBypass) return "Pure Direct Bypass"
        val nodes = ArrayList<String>(6)
        if (cfg.enabled) nodes.add(cfg.eqMode.label)
        if (cfg.enabled && abs(cfg.bassDb) > 0.05f) nodes.add("Bass")
        if (cfg.enabled && abs(cfg.trebleDb) > 0.05f) nodes.add("Treble")
        if (cfg.enabled && cfg.reverbPreset != ReverbPreset.OFF) nodes.add("Reverb")
        if (cfg.crossfeedAmount > 0.01f) nodes.add("Crossfeed")
        if (cfg.tubeWarmth > 0.01f) nodes.add("Warmth")
        if (cfg.nightCompressorEnabled) nodes.add("NightComp")
        if (cfg.loudnessContourEnabled) nodes.add("Loudness")
        if (cfg.limiterEnabled) nodes.add("Limiter")
        return if (nodes.isEmpty()) "Flat Transparent" else nodes.joinToString(" · ")
    }

    private fun rebuildFiltersIfNeeded(sampleRate: Int, force: Boolean, snapImmediate: Boolean) {
        val cfg = config
        if (!force && cfg == lastBuiltConfig && sampleRate == lastSampleRate) return
        val sizeChanged = lastBuiltConfig?.eqMode != cfg.eqMode ||
            lastBuiltConfig?.independentLrEq != cfg.independentLrEq ||
            (cfg.eqMode == EqMode.PARAMETRIC && lastBuiltConfig?.parametricBands?.size != cfg.parametricBands.size)
        lastBuiltConfig = cfg
        lastSampleRate = sampleRate

        targetDvcScale = if (cfg.dvcHeadroomEnabled) 0.7079457843841379 else 1.0 // -3.0 dB
        val autoHrDb = computeAutoHeadroomDb(cfg)
        cachedAutoHeadroomDb = autoHrDb.toFloat()

        val preDb = if (cfg.enabled) {
            cfg.preampDb.toDouble() + cfg.replayGainPreampDb.toDouble() + autoHrDb
        } else {
            cfg.replayGainPreampDb.toDouble()
        }
        targetPreGain = 10.0.pow(preDb.coerceIn(-24.0, 12.0) / 20.0)
        val genreWide = if (cfg.perGenreStageEnabled) 1.15 else 1.0
        targetWidth = ((1.0 + cfg.stereoWidth.toDouble().coerceIn(-0.85, 0.80)) * genreWide).coerceIn(0.1, 1.85)
        targetBalL = if (cfg.balance > 0f) (1.0 - cfg.balance.toDouble().coerceIn(0.0, 1.0)) else 1.0
        targetBalR = if (cfg.balance < 0f) (1.0 + cfg.balance.toDouble().coerceIn(-1.0, 0.0)) else 1.0
        targetCrossfeed = cfg.crossfeedAmount.toDouble().coerceIn(0.0, 1.0)
        targetTubeAmt = cfg.tubeWarmth.toDouble().coerceIn(0.0, 1.0)
        activeNodesSummary = buildNodesSummary(cfg)

        if (snapImmediate || force) {
            smoothPreGain = targetPreGain * replayGainLinear * fadeGainLinear * targetDvcScale
            smoothWidth = targetWidth
            smoothBalL = targetBalL
            smoothBalR = targetBalR
            smoothCrossfeed = targetCrossfeed
            smoothTubeAmt = targetTubeAmt
        }

        if (sampleRate <= 0) {
            activeFilterCount = 0
            return
        }

        val fs = sampleRate.toDouble()
        bassShelf.configureLowShelf(fs, cfg.bassFreqHz.toDouble().coerceIn(30.0, 300.0), cfg.bassDb.toDouble(), cfg.bassQ.toDouble().coerceIn(0.1, 12.0), snapImmediate)
        trebleShelf.configureHighShelf(fs, cfg.trebleFreqHz.toDouble().coerceIn(2500.0, 16000.0), cfg.trebleDb.toDouble(), cfg.trebleQ.toDouble().coerceIn(0.1, 12.0), snapImmediate)

        if (cfg.reverbPreset != ReverbPreset.OFF &&
            (cfg.reverbPreset != lastReverbPreset || sampleRate != lastReverbSampleRate || reverbProcessor == null)
        ) {
            reverbProcessor = LightweightReverb64(sampleRate, cfg.reverbPreset)
            lastReverbPreset = cfg.reverbPreset
            lastReverbSampleRate = sampleRate
        } else if (cfg.reverbPreset == ReverbPreset.OFF) {
            lastReverbPreset = ReverbPreset.OFF
        }

        useSeparateLrFilters = cfg.eqMode == EqMode.GRAPHIC_10 && cfg.independentLrEq
        if (useSeparateLrFilters) {
            val snap = snapImmediate || sizeChanged || activeFiltersLeft.size != EQ_FREQS_10.size
            if (snap) {
                activeFiltersLeft = Array(EQ_FREQS_10.size) { StereoBiquad64() }
                activeFiltersRight = Array(EQ_FREQS_10.size) { StereoBiquad64() }
            }
            updateGraphicBank(activeFiltersLeft, fs, EQ_FREQS_10, cfg.bands10LeftDb, 1.41, snap)
            updateGraphicBank(activeFiltersRight, fs, EQ_FREQS_10, cfg.bands10RightDb, 1.41, snap)
            activeFilters = emptyArray()
            activeFilterCount = if (cfg.enabled) activeFiltersLeft.size +
                (if (abs(cfg.bassDb) > 0.05f) 1 else 0) + (if (abs(cfg.trebleDb) > 0.05f) 1 else 0) else 0
            return
        }

        when (cfg.eqMode) {
            EqMode.GRAPHIC_5 -> {
                val gains = interpolateGains(EQ_FREQS_10, cfg.bands10Db, EQ_FREQS_5)
                val snap = snapImmediate || sizeChanged || activeFilters.size != EQ_FREQS_5.size
                if (snap) activeFilters = Array(EQ_FREQS_5.size) { StereoBiquad64() }
                updateGraphicBank(activeFilters, fs, EQ_FREQS_5, gains, 0.9, snap)
            }
            EqMode.GRAPHIC_10 -> {
                val snap = snapImmediate || sizeChanged || activeFilters.size != EQ_FREQS_10.size
                if (snap) activeFilters = Array(EQ_FREQS_10.size) { StereoBiquad64() }
                updateGraphicBank(activeFilters, fs, EQ_FREQS_10, cfg.bands10Db, 1.41, snap)
            }
            EqMode.GRAPHIC_15 -> {
                val gains = interpolateGains(EQ_FREQS_10, cfg.bands10Db, EQ_FREQS_15)
                val snap = snapImmediate || sizeChanged || activeFilters.size != EQ_FREQS_15.size
                if (snap) activeFilters = Array(EQ_FREQS_15.size) { StereoBiquad64() }
                updateGraphicBank(activeFilters, fs, EQ_FREQS_15, gains, 2.2, snap)
            }
            EqMode.GRAPHIC_31 -> {
                val snap = snapImmediate || sizeChanged || activeFilters.size != EQ_FREQS_31.size
                if (snap) activeFilters = Array(EQ_FREQS_31.size) { StereoBiquad64() }
                updateGraphicBank(activeFilters, fs, EQ_FREQS_31, cfg.bands31Db, 4.32, snap)
            }
            EqMode.GRAPHIC_32 -> {
                val gains = interpolateGains(EQ_FREQS_31, cfg.bands31Db, EQ_FREQS_32)
                val snap = snapImmediate || sizeChanged || activeFilters.size != EQ_FREQS_32.size
                if (snap) activeFilters = Array(EQ_FREQS_32.size) { StereoBiquad64() }
                updateGraphicBank(activeFilters, fs, EQ_FREQS_32, gains, 4.45, snap)
            }
            EqMode.PARAMETRIC -> {
                val enabledBands = cfg.parametricBands.filter { it.enabled }.take(64)
                val snap = snapImmediate || sizeChanged || activeFilters.size != enabledBands.size
                if (snap) activeFilters = Array(enabledBands.size) { StereoBiquad64() }
                for (idx in enabledBands.indices) {
                    val band = enabledBands[idx]
                    val q = band.q.toDouble().coerceIn(0.1, 12.0)
                    val f = band.freqHz.toDouble().coerceIn(15.0, fs * 0.45)
                    val bq = activeFilters[idx]
                    when (band.filterType) {
                        ParametricFilterType.PEAKING -> bq.configurePeaking(fs, f, band.gainDb.toDouble(), q, snap)
                        ParametricFilterType.LOW_SHELF -> bq.configureLowShelf(fs, f, band.gainDb.toDouble(), q, snap)
                        ParametricFilterType.HIGH_SHELF -> bq.configureHighShelf(fs, f, band.gainDb.toDouble(), q, snap)
                        ParametricFilterType.LOW_PASS -> bq.configureLowPass(fs, f, q, snap)
                        ParametricFilterType.HIGH_PASS -> bq.configureHighPass(fs, f, q, snap)
                        ParametricFilterType.BAND_PASS -> bq.configureBandPass(fs, f, q, snap)
                    }
                }
            }
        }
        activeFiltersLeft = emptyArray()
        activeFiltersRight = emptyArray()
        activeFilterCount = if (cfg.enabled) {
            activeFilters.size + (if (abs(cfg.bassDb) > 0.05f) 1 else 0) +
                (if (abs(cfg.trebleDb) > 0.05f) 1 else 0) +
                (if (cfg.reverbPreset != ReverbPreset.OFF) 1 else 0)
        } else 0
    }

    private fun updateGraphicBank(
        bank: Array<StereoBiquad64>,
        fs: Double,
        freqs: List<Float>,
        gains: List<Float>,
        q: Double,
        snapImmediate: Boolean
    ) {
        for (idx in freqs.indices) {
            val freq = freqs[idx].toDouble().coerceIn(15.0, fs * 0.45)
            val gain = gains.getOrElse(idx) { 0f }.toDouble().coerceIn(-18.0, 18.0)
            val bq = bank[idx]
            when (idx) {
                0 -> bq.configureLowShelf(fs, freq, gain, 0.7071067811865476, snapImmediate)
                freqs.lastIndex -> bq.configureHighShelf(fs, freq, gain, 0.7071067811865476, snapImmediate)
                else -> bq.configurePeaking(fs, freq, gain, q, snapImmediate)
            }
        }
    }

    override fun queueEndOfStream() {
        inputEnded = true
    }

    override fun getOutput(): ByteBuffer {
        val out = outputBuffer
        outputBuffer = AudioProcessor.EMPTY_BUFFER
        return out
    }

    override fun isEnded(): Boolean = inputEnded && outputBuffer === AudioProcessor.EMPTY_BUFFER

    override fun flush() {
        outputBuffer = AudioProcessor.EMPTY_BUFFER
        inputEnded = false
        for (i in activeFilters.indices) activeFilters[i].reset()
        for (i in activeFiltersLeft.indices) activeFiltersLeft[i].reset()
        for (i in activeFiltersRight.indices) activeFiltersRight[i].reset()
        bassShelf.reset()
        trebleShelf.reset()
        reverbProcessor?.reset()
        peakLimiter.reset()
        crossfeedDelayL.fill(0.0)
        crossfeedDelayR.fill(0.0)
        crossfeedWriteIdx = 0
        crossfeedLpL = 0.0
        crossfeedLpR = 0.0
        stereoBassL = 0.0
        stereoBassR = 0.0
        tubeDcPrevX_L = 0.0; tubeDcPrevY_L = 0.0
        tubeDcPrevX_R = 0.0; tubeDcPrevY_R = 0.0
        loudBassL = 0.0; loudBassR = 0.0
        loudLpForHighL = 0.0; loudLpForHighR = 0.0
        compEnvelope = 0.0
        ambientBrownState = 0.0
        ambientLpState = 0.0
        needleDropSamplesLeft = 0
        beatLowState = 0.0
        beatCooldownSamples = 0
        lowBandState = 0f
        midBandState = 0f
        prevSample = 0f
        ditherErrL = 0.0
        ditherErrR = 0.0
        lastLimiterGrDb = 0f
    }

    override fun reset() {
        flush()
        buffer = AudioProcessor.EMPTY_BUFFER
        scratchL = DoubleArray(0)
        scratchR = DoubleArray(0)
        inputAudioFormat = AudioFormat.NOT_SET
        outputAudioFormat = AudioFormat.NOT_SET
        vizBufA.fill(0f)
        vizBufB.fill(0f)
        vizAccum.fill(0f)
        vizSampleCounter = 0
        _visualizerLevels.value = vizBufA
    }

    companion object {
        // -0.3 dBFS True-Peak Ceiling & -0.5 dBFS ReplayGain peak cap
        const val LIMITER_CEILING_LINEAR: Double = 0.9660508789898133 // 10^(-0.3/20)
        const val SOFT_KNEE_THRESHOLD: Double = 0.841395141645195   // 10^(-1.5/20)
        const val REPLAY_GAIN_PEAK_CEILING: Double = 0.9440608762859234 // 10^(-0.5/20)

        fun interpolateGains(srcFreqs: List<Float>, srcGains: List<Float>, targetFreqs: List<Float>): List<Float> {
            if (srcFreqs.isEmpty() || srcGains.isEmpty()) return List(targetFreqs.size) { 0f }
            return targetFreqs.map { tf ->
                val logT = log10(tf.coerceAtLeast(15f))
                val rightIdx = srcFreqs.indexOfFirst { it >= tf }
                when {
                    rightIdx <= 0 -> srcGains.getOrElse(0) { 0f }
                    rightIdx == -1 -> srcGains.lastOrNull() ?: 0f
                    else -> {
                        val lF = log10(srcFreqs[rightIdx - 1].coerceAtLeast(15f))
                        val rF = log10(srcFreqs[rightIdx].coerceAtLeast(15f))
                        val frac = ((logT - lF) / (rF - lF).coerceAtLeast(1e-4f)).coerceIn(0f, 1f)
                        val lG = srcGains.getOrElse(rightIdx - 1) { 0f }
                        val rG = srcGains.getOrElse(rightIdx) { 0f }
                        lG + (rG - lG) * frac
                    }
                }
            }
        }

        fun computeFrequencyResponseDb(config: DspConfig, freqHz: Float): Float {
            if (config.pureDirectBypass || !config.enabled) return 0f
            var totalDb = config.bassDb * lowShelfWeight(freqHz, config.bassFreqHz) +
                config.trebleDb * highShelfWeight(freqHz, config.trebleFreqHz)

            val logF = log10(freqHz.coerceAtLeast(15f))
            when (config.eqMode) {
                EqMode.GRAPHIC_5 -> {
                    val gains = interpolateGains(EQ_FREQS_10, config.bands10Db, EQ_FREQS_5)
                    for (i in EQ_FREQS_5.indices) {
                        totalDb += gains[i] * bellWeight(abs(logF - log10(EQ_FREQS_5[i])), 0.34f)
                    }
                }
                EqMode.GRAPHIC_10 -> {
                    val bank = if (config.independentLrEq) {
                        List(EQ_FREQS_10.size) { i ->
                            0.5f * (config.bands10LeftDb.getOrElse(i) { 0f } + config.bands10RightDb.getOrElse(i) { 0f })
                        }
                    } else config.bands10Db
                    for (i in EQ_FREQS_10.indices) {
                        totalDb += bank.getOrElse(i) { 0f } * bellWeight(abs(logF - log10(EQ_FREQS_10[i])), 0.24f)
                    }
                }
                EqMode.GRAPHIC_15 -> {
                    val gains = interpolateGains(EQ_FREQS_10, config.bands10Db, EQ_FREQS_15)
                    for (i in EQ_FREQS_15.indices) {
                        totalDb += gains[i] * bellWeight(abs(logF - log10(EQ_FREQS_15[i])), 0.16f)
                    }
                }
                EqMode.GRAPHIC_31 -> {
                    for (i in EQ_FREQS_31.indices) {
                        totalDb += config.bands31Db.getOrElse(i) { 0f } * bellWeight(abs(logF - log10(EQ_FREQS_31[i])), 0.09f)
                    }
                }
                EqMode.GRAPHIC_32 -> {
                    val gains = interpolateGains(EQ_FREQS_31, config.bands31Db, EQ_FREQS_32)
                    for (i in EQ_FREQS_32.indices) {
                        totalDb += gains[i] * bellWeight(abs(logF - log10(EQ_FREQS_32[i])), 0.085f)
                    }
                }
                EqMode.PARAMETRIC -> {
                    for (i in config.parametricBands.indices) {
                        val b = config.parametricBands[i]
                        if (!b.enabled) continue
                        totalDb += when (b.filterType) {
                            ParametricFilterType.LOW_SHELF -> b.gainDb * lowShelfWeight(freqHz, b.freqHz)
                            ParametricFilterType.HIGH_SHELF -> b.gainDb * highShelfWeight(freqHz, b.freqHz)
                            ParametricFilterType.LOW_PASS -> if (freqHz > b.freqHz) -12f * log10((freqHz / b.freqHz.coerceAtLeast(20f))).coerceAtLeast(0f) else 0f
                            ParametricFilterType.HIGH_PASS -> if (freqHz < b.freqHz) -12f * log10((b.freqHz / freqHz.coerceAtLeast(15f))).coerceAtLeast(0f) else 0f
                            ParametricFilterType.PEAKING -> {
                                val bw = (0.35f / b.q.coerceIn(0.1f, 12f))
                                b.gainDb * bellWeight(abs(logF - log10(b.freqHz.coerceAtLeast(20f))), bw)
                            }
                            ParametricFilterType.BAND_PASS -> {
                                val bw = (0.35f / b.q.coerceIn(0.1f, 12f))
                                (bellWeight(abs(logF - log10(b.freqHz.coerceAtLeast(20f))), bw) - 0.5f) * 6f
                            }
                        }
                    }
                }
            }
            return totalDb.coerceIn(-18f, 18f)
        }

        private fun bellWeight(logDist: Float, width: Float): Float {
            val x = logDist / width.coerceAtLeast(0.04f)
            return exp((-x * x * 1.15f).toDouble()).toFloat()
        }

        private fun lowShelfWeight(f: Float, cf: Float): Float {
            val ratio = (f / cf.coerceAtLeast(20f)).coerceAtLeast(0.01f)
            return (1f / (1f + ratio.pow(2.0f))).coerceIn(0f, 1f)
        }

        private fun highShelfWeight(f: Float, cf: Float): Float {
            val ratio = (cf / f.coerceAtLeast(20f)).coerceAtLeast(0.01f)
            return (1f / (1f + ratio.pow(2.0f))).coerceIn(0f, 1f)
        }
    }
}

/**
 * Layer 4: Stereo-Linked Lookahead True-Peak Limiter with gentle soft-knee tanh saturation.
 * - Ceiling: -0.3 dBFS (0.96605)
 * - Soft-knee onset: -1.5 dBFS (0.84140)
 * - Lookahead: ~3 ms, Attack: ~1 ms, Release: ~70 ms
 * - Zero heap allocations in processStereo()
 */
private class LookaheadPeakLimiter64 {
    private var delayL = DoubleArray(144)
    private var delayR = DoubleArray(144)
    private var delayLen = 144
    private var writeIdx = 0
    private var attackCoeff = 0.02
    private var releaseCoeff = 0.0003
    private var currentGain = 1.0

    var outL: Double = 0.0
        private set
    var outR: Double = 0.0
        private set
    var lastGainReductionDb: Double = 0.0
        private set

    fun configure(sampleRate: Int) {
        val fs = sampleRate.toDouble().coerceAtLeast(8000.0)
        delayLen = (fs * 0.003).toInt().coerceIn(24, 512)
        if (delayL.size != delayLen) {
            delayL = DoubleArray(delayLen)
            delayR = DoubleArray(delayLen)
        }
        attackCoeff = (1.0 - exp(-1.0 / (fs * 0.001))).coerceIn(0.005, 0.5)
        releaseCoeff = (1.0 - exp(-1.0 / (fs * 0.070))).coerceIn(0.00005, 0.05)
        reset()
    }

    fun processStereo(inL: Double, inR: Double) {
        // Gentle soft-knee tanh saturation only above -1.5 dBFS
        val sL = softKnee(inL)
        val sR = softKnee(inR)

        val delayedL = delayL[writeIdx]
        val delayedR = delayR[writeIdx]
        delayL[writeIdx] = sL
        delayR[writeIdx] = sR
        writeIdx = if (writeIdx + 1 >= delayLen) 0 else writeIdx + 1

        // Peak detection on incoming (lookahead) stereo sample
        val peak = max(abs(sL), abs(sR))
        val desiredGain = if (peak > PowerampDspAudioProcessor.LIMITER_CEILING_LINEAR) {
            PowerampDspAudioProcessor.LIMITER_CEILING_LINEAR / peak
        } else 1.0

        val coeff = if (desiredGain < currentGain) attackCoeff else releaseCoeff
        currentGain += (desiredGain - currentGain) * coeff
        val safeGain = currentGain.coerceIn(0.01, 1.0)

        var yL = delayedL * safeGain
        var yR = delayedR * safeGain
        // Hard safety guard strictly at -0.3 dBFS ceiling in case of instantaneous transient step
        val postPeak = max(abs(yL), abs(yR))
        if (postPeak > PowerampDspAudioProcessor.LIMITER_CEILING_LINEAR) {
            val clampScale = PowerampDspAudioProcessor.LIMITER_CEILING_LINEAR / postPeak
            yL *= clampScale
            yR *= clampScale
            lastGainReductionDb = -20.0 * log10((safeGain * clampScale).coerceAtLeast(1e-6))
        } else {
            lastGainReductionDb = if (safeGain < 0.9999) -20.0 * log10(safeGain) else 0.0
        }
        outL = yL
        outR = yR
    }

    private fun softKnee(x: Double): Double {
        val ax = abs(x)
        val knee = PowerampDspAudioProcessor.SOFT_KNEE_THRESHOLD
        val ceiling = PowerampDspAudioProcessor.LIMITER_CEILING_LINEAR
        if (ax <= knee) return x
        val span = (ceiling - knee).coerceAtLeast(1e-4)
        val shaped = knee + span * tanh((ax - knee) / span)
        return if (x >= 0.0) min(shaped, ceiling) else -min(shaped, ceiling)
    }

    fun reset() {
        delayL.fill(0.0)
        delayR.fill(0.0)
        writeIdx = 0
        currentGain = 1.0
        outL = 0.0
        outR = 0.0
        lastGainReductionDb = 0.0
    }
}

/**
 * Compact pre-allocated 2-comb + 1-allpass Schroeder stereo reverb in 64-bit Double.
 */
private class LightweightReverb64(sampleRate: Int, preset: ReverbPreset) {
    private val scale = (sampleRate / 44100.0).coerceIn(0.5, 4.0)
    private val room = preset.roomSize.toDouble().coerceIn(0.2, 0.90)
    private val damp = preset.damping.toDouble().coerceIn(0.1, 0.8)

    private val combL1 = CombDelay64((1116 * scale).toInt().coerceAtLeast(64), room * 0.84, damp)
    private val combL2 = CombDelay64((1356 * scale).toInt().coerceAtLeast(64), room * 0.80, damp)
    private val combR1 = CombDelay64((1188 * scale).toInt().coerceAtLeast(64), room * 0.84, damp)
    private val combR2 = CombDelay64((1422 * scale).toInt().coerceAtLeast(64), room * 0.80, damp)
    private val apL = AllpassDelay64((556 * scale).toInt().coerceAtLeast(32), 0.5)
    private val apR = AllpassDelay64((579 * scale).toInt().coerceAtLeast(32), 0.5)

    fun processLeft(x: Double): Double = apL.process((combL1.process(x) + combL2.process(x)) * 0.5)
    fun processRight(x: Double): Double = apR.process((combR1.process(x) + combR2.process(x)) * 0.5)

    fun reset() {
        combL1.reset(); combL2.reset(); combR1.reset(); combR2.reset()
        apL.reset(); apR.reset()
    }
}

private class CombDelay64(size: Int, private val feedback: Double, private val damp: Double) {
    private val buf = DoubleArray(size)
    private var idx = 0
    private var filterStore = 0.0
    fun process(x: Double): Double {
        val out = buf[idx]
        filterStore = out * (1.0 - damp) + filterStore * damp
        val next = x + filterStore * feedback
        buf[idx] = if (next.isFinite()) next else 0.0
        idx = if (idx + 1 >= buf.size) 0 else idx + 1
        return out
    }
    fun reset() { buf.fill(0.0); idx = 0; filterStore = 0.0 }
}

private class AllpassDelay64(size: Int, private val feedback: Double) {
    private val buf = DoubleArray(size)
    private var idx = 0
    fun process(x: Double): Double {
        val bufOut = buf[idx]
        val y = -x + bufOut
        val next = x + bufOut * feedback
        buf[idx] = if (next.isFinite()) next else 0.0
        idx = if (idx + 1 >= buf.size) 0 else idx + 1
        return y
    }
    fun reset() { buf.fill(0.0); idx = 0 }
}

/**
 * Layer 3: Precision 64-bit IEEE-754 RBJ Cookbook Biquad Filter.
 * - Completely isolated state variables per channel (L vs R)
 * - Target coefficient smoothing (~15 ms) prevents slider zipper noise / clicks
 * - Strict Q clamping [0.1..12.0] and NaN/Infinity reset protection
 */
private class StereoBiquad64 {
    // Active smoothed coefficients
    private var b0 = 1.0; private var b1 = 0.0; private var b2 = 0.0
    private var a1 = 0.0; private var a2 = 0.0

    // Target coefficients
    private var tb0 = 1.0; private var tb1 = 0.0; private var tb2 = 0.0
    private var ta1 = 0.0; private var ta2 = 0.0

    // Completely separate L / R filter delay states
    private var x1L = 0.0; private var x2L = 0.0; private var y1L = 0.0; private var y2L = 0.0
    private var x1R = 0.0; private var x2R = 0.0; private var y1R = 0.0; private var y2R = 0.0

    fun configurePeaking(fs: Double, f0: Double, gainDb: Double, q: Double, snap: Boolean) {
        if (abs(gainDb) < 0.01) { setIdentity(snap); return }
        val a = 10.0.pow(gainDb.coerceIn(-24.0, 24.0) / 40.0)
        val w0 = 2.0 * PI * f0.coerceIn(15.0, fs * 0.45) / fs
        val alpha = sin(w0) / (2.0 * q.coerceIn(0.1, 12.0))
        val cosW0 = cos(w0)
        normalize(1.0 + alpha * a, -2.0 * cosW0, 1.0 - alpha * a, 1.0 + alpha / a, -2.0 * cosW0, 1.0 - alpha / a, snap)
    }

    fun configureLowShelf(fs: Double, f0: Double, gainDb: Double, q: Double, snap: Boolean) {
        if (abs(gainDb) < 0.01) { setIdentity(snap); return }
        val a = 10.0.pow(gainDb.coerceIn(-24.0, 24.0) / 40.0)
        val w0 = 2.0 * PI * f0.coerceIn(15.0, fs * 0.45) / fs
        val sinW0 = sin(w0)
        val cosW0 = cos(w0)
        val alpha = sinW0 / (2.0 * q.coerceIn(0.1, 12.0))
        val twoSqrtAAlpha = 2.0 * sqrt(a) * alpha
        normalize(
            a * ((a + 1.0) - (a - 1.0) * cosW0 + twoSqrtAAlpha),
            2.0 * a * ((a - 1.0) - (a + 1.0) * cosW0),
            a * ((a + 1.0) - (a - 1.0) * cosW0 - twoSqrtAAlpha),
            (a + 1.0) + (a - 1.0) * cosW0 + twoSqrtAAlpha,
            -2.0 * ((a - 1.0) + (a + 1.0) * cosW0),
            (a + 1.0) + (a - 1.0) * cosW0 - twoSqrtAAlpha,
            snap
        )
    }

    fun configureHighShelf(fs: Double, f0: Double, gainDb: Double, q: Double, snap: Boolean) {
        if (abs(gainDb) < 0.01) { setIdentity(snap); return }
        val a = 10.0.pow(gainDb.coerceIn(-24.0, 24.0) / 40.0)
        val w0 = 2.0 * PI * f0.coerceIn(15.0, fs * 0.45) / fs
        val sinW0 = sin(w0)
        val cosW0 = cos(w0)
        val alpha = sinW0 / (2.0 * q.coerceIn(0.1, 12.0))
        val twoSqrtAAlpha = 2.0 * sqrt(a) * alpha
        normalize(
            a * ((a + 1.0) + (a - 1.0) * cosW0 + twoSqrtAAlpha),
            -2.0 * a * ((a - 1.0) + (a + 1.0) * cosW0),
            a * ((a + 1.0) + (a - 1.0) * cosW0 - twoSqrtAAlpha),
            (a + 1.0) - (a - 1.0) * cosW0 + twoSqrtAAlpha,
            2.0 * ((a - 1.0) - (a + 1.0) * cosW0),
            (a + 1.0) - (a - 1.0) * cosW0 - twoSqrtAAlpha,
            snap
        )
    }

    fun configureLowPass(fs: Double, f0: Double, q: Double, snap: Boolean) {
        val w0 = 2.0 * PI * f0.coerceIn(15.0, fs * 0.45) / fs
        val cosW0 = cos(w0)
        val alpha = sin(w0) / (2.0 * q.coerceIn(0.1, 12.0))
        normalize((1.0 - cosW0) * 0.5, 1.0 - cosW0, (1.0 - cosW0) * 0.5, 1.0 + alpha, -2.0 * cosW0, 1.0 - alpha, snap)
    }

    fun configureHighPass(fs: Double, f0: Double, q: Double, snap: Boolean) {
        val w0 = 2.0 * PI * f0.coerceIn(15.0, fs * 0.45) / fs
        val cosW0 = cos(w0)
        val alpha = sin(w0) / (2.0 * q.coerceIn(0.1, 12.0))
        normalize((1.0 + cosW0) * 0.5, -(1.0 + cosW0), (1.0 + cosW0) * 0.5, 1.0 + alpha, -2.0 * cosW0, 1.0 - alpha, snap)
    }

    fun configureBandPass(fs: Double, f0: Double, q: Double, snap: Boolean) {
        val w0 = 2.0 * PI * f0.coerceIn(15.0, fs * 0.45) / fs
        val alpha = sin(w0) / (2.0 * q.coerceIn(0.1, 12.0))
        val cosW0 = cos(w0)
        normalize(alpha, 0.0, -alpha, 1.0 + alpha, -2.0 * cosW0, 1.0 - alpha, snap)
    }

    private fun setIdentity(snap: Boolean) {
        tb0 = 1.0; tb1 = 0.0; tb2 = 0.0; ta1 = 0.0; ta2 = 0.0
        if (snap) {
            b0 = 1.0; b1 = 0.0; b2 = 0.0; a1 = 0.0; a2 = 0.0
        }
    }

    private fun normalize(nb0: Double, nb1: Double, nb2: Double, na0: Double, na1: Double, na2: Double, snap: Boolean) {
        val safeA0 = if (abs(na0) < 1e-12) 1e-12 else na0
        val inv = 1.0 / safeA0
        tb0 = (nb0 * inv).let { if (it.isFinite()) it else 1.0 }
        tb1 = (nb1 * inv).let { if (it.isFinite()) it else 0.0 }
        tb2 = (nb2 * inv).let { if (it.isFinite()) it else 0.0 }
        ta1 = (na1 * inv).let { if (it.isFinite()) it else 0.0 }
        ta2 = (na2 * inv).let { if (it.isFinite()) it else 0.0 }
        if (snap) {
            b0 = tb0; b1 = tb1; b2 = tb2; a1 = ta1; a2 = ta2
        }
    }

    private fun stepCoeffs(alpha: Double) {
        if (abs(tb0 - b0) > 1e-8 || abs(tb1 - b1) > 1e-8 || abs(tb2 - b2) > 1e-8 ||
            abs(ta1 - a1) > 1e-8 || abs(ta2 - a2) > 1e-8
        ) {
            b0 += (tb0 - b0) * alpha
            b1 += (tb1 - b1) * alpha
            b2 += (tb2 - b2) * alpha
            a1 += (ta1 - a1) * alpha
            a2 += (ta2 - a2) * alpha
        }
    }

    fun processLeft(x: Double, smoothAlpha: Double): Double {
        stepCoeffs(smoothAlpha)
        val y = b0 * x + b1 * x1L + b2 * x2L - a1 * y1L - a2 * y2L
        if (!y.isFinite()) {
            x1L = 0.0; x2L = 0.0; y1L = 0.0; y2L = 0.0
            return 0.0
        }
        x2L = x1L; x1L = x; y2L = y1L; y1L = y
        return y
    }

    fun processRight(x: Double, smoothAlpha: Double): Double {
        val y = b0 * x + b1 * x1R + b2 * x2R - a1 * y1R - a2 * y2R
        if (!y.isFinite()) {
            x1R = 0.0; x2R = 0.0; y1R = 0.0; y2R = 0.0
            return 0.0
        }
        x2R = x1R; x1R = x; y2R = y1R; y1R = y
        return y
    }

    fun reset() {
        x1L = 0.0; x2L = 0.0; y1L = 0.0; y2L = 0.0
        x1R = 0.0; x2R = 0.0; y1R = 0.0; y2R = 0.0
        b0 = tb0; b1 = tb1; b2 = tb2; a1 = ta1; a2 = ta2
    }
}
