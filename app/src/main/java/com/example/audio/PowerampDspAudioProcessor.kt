package com.example.audio

import androidx.media3.common.C
import androidx.media3.common.audio.AudioProcessor
import androidx.media3.common.audio.AudioProcessor.AudioFormat
import androidx.media3.common.util.UnstableApi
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
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.concurrent.atomic.AtomicLong
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.log10
import kotlin.math.max
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.math.tanh

/**
 * Real-time RBJ biquad PCM DSP AudioProcessor injected into ExoPlayer's DefaultAudioSink.
 * Level 3 Hardened:
 * - Precomputed linear gains (zero Math.pow per audio buffer)
 * - Double-buffered visualizer output (zero per-frame FloatArray allocations)
 * - NaN / Infinity safety guards on biquad feedback state
 * - Lightweight atomic DSP timing & slow-buffer telemetry for Settings Diagnostics
 */
@UnstableApi
class PowerampDspAudioProcessor : AudioProcessor {

    @Volatile
    private var config: DspConfig = DspConfig()

    @Volatile
    private var replayGainLinear: Float = 1.0f

    @Volatile
    private var fadeGainLinear: Float = 1.0f

    @Volatile
    private var visualizerEnabled: Boolean = false

    @Volatile
    private var visualizerIntervalSamples: Int = 2048

    // Double-buffered visualizer arrays to avoid allocating FloatArray(24) on the audio thread
    private val vizBufA = FloatArray(24)
    private val vizBufB = FloatArray(24)
    private var vizToggle = false

    private val _visualizerLevels = MutableStateFlow(vizBufA)
    val visualizerLevels: StateFlow<FloatArray> = _visualizerLevels.asStateFlow()

    private val _outputSampleRate = MutableStateFlow(48000)
    val outputSampleRate: StateFlow<Int> = _outputSampleRate.asStateFlow()

    // Lock-free DSP Diagnostics telemetry
    private val processedBuffers = AtomicLong(0L)
    private val peakFrameMicros = AtomicLong(0L)
    private val slowFrameCount = AtomicLong(0L)
    private val limiterOverloadCount = AtomicLong(0L)
    @Volatile
    private var activeFilterCount = 0

    private var inputAudioFormat: AudioFormat = AudioFormat.NOT_SET
    private var outputAudioFormat: AudioFormat = AudioFormat.NOT_SET
    private var buffer: ByteBuffer = AudioProcessor.EMPTY_BUFFER
    private var outputBuffer: ByteBuffer = AudioProcessor.EMPTY_BUFFER
    private var inputEnded = false

    private var activeFilters: Array<StereoBiquad> = emptyArray()
    private var activeFiltersLeft: Array<StereoBiquad> = emptyArray()
    private var activeFiltersRight: Array<StereoBiquad> = emptyArray()
    private var useSeparateLrFilters = false
    private val bassShelf: StereoBiquad = StereoBiquad()
    private val trebleShelf: StereoBiquad = StereoBiquad()
    private var lastBuiltConfig: DspConfig? = null
    private var lastSampleRate: Int = 0

    // Pre-allocated lightweight Schroeder reverb (zero per-sample allocation)
    private var reverbProcessor: LightweightReverb? = null
    private var lastReverbPreset: ReverbPreset = ReverbPreset.OFF
    private var lastReverbSampleRate: Int = 0

    // Fast xorshift32 state for TPDF / noise-shaped dither (zero allocation)
    private var rngState: Int = 0x13579BDF
    private var ditherErrL: Float = 0f
    private var ditherErrR: Float = 0f

    // Precomputed linear gains updated only when config changes
    private var cachedPreampLinear: Float = 1.0f
    private var cachedDvcScale: Float = 1.0f
    private var cachedWidth: Float = 1.0f
    private var cachedBalL: Float = 1.0f
    private var cachedBalR: Float = 1.0f

    // Reusable visualizer accumulator
    private val vizAccum = FloatArray(24)
    private var vizSampleCounter = 0
    private var prevSample = 0f
    private var lowBandState = 0f
    private var midBandState = 0f

    fun updateConfig(newConfig: DspConfig) {
        config = newConfig
    }

    fun setReplayGainDb(db: Float) {
        val clamped = db.coerceIn(-18f, 12f)
        replayGainLinear = 10.0.pow((clamped / 20.0)).toFloat()
    }

    fun setFadeGain(gain: Float) {
        fadeGainLinear = gain.coerceIn(0f, 1f)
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

    fun getTelemetry(): DspTelemetry = DspTelemetry(
        processedBuffers = processedBuffers.get(),
        peakFrameMicros = peakFrameMicros.get(),
        slowFrameCount = slowFrameCount.get(),
        activeFilterCount = activeFilterCount,
        sampleRateHz = _outputSampleRate.value,
        bufferMs = config.bufferSizeMs
    )

    fun getLimiterOverloadCount(): Long = limiterOverloadCount.get()

    fun resetLimiterOverloadCount() {
        limiterOverloadCount.set(0L)
    }

    fun resetTelemetry() {
        processedBuffers.set(0L)
        peakFrameMicros.set(0L)
        slowFrameCount.set(0L)
        limiterOverloadCount.set(0L)
    }

    override fun configure(inputAudioFormat: AudioFormat): AudioFormat {
        if (inputAudioFormat.encoding != C.ENCODING_PCM_16BIT) {
            throw AudioProcessor.UnhandledAudioFormatException(inputAudioFormat)
        }
        this.inputAudioFormat = inputAudioFormat
        this.outputAudioFormat = inputAudioFormat
        _outputSampleRate.value = inputAudioFormat.sampleRate
        rebuildFiltersIfNeeded(inputAudioFormat.sampleRate, force = true)
        return outputAudioFormat
    }

    override fun isActive(): Boolean = inputAudioFormat != AudioFormat.NOT_SET

    override fun queueInput(inputBuffer: ByteBuffer) {
        val remaining = inputBuffer.remaining()
        if (remaining == 0) return

        val startNs = System.nanoTime()
        val cfg = config
        val sampleRate = inputAudioFormat.sampleRate
        val channels = inputAudioFormat.channelCount

        rebuildFiltersIfNeeded(sampleRate, force = false)

        if (buffer.capacity() < remaining) {
            buffer = ByteBuffer.allocateDirect(remaining).order(ByteOrder.nativeOrder())
        } else {
            buffer.clear()
        }

        val totalPreGain = cachedPreampLinear * replayGainLinear * fadeGainLinear * cachedDvcScale
        val width = cachedWidth
        val balL = cachedBalL
        val balR = cachedBalR
        val useEq = cfg.enabled
        val useBass = useEq && abs(cfg.bassDb) > 0.05f
        val useTreble = useEq && abs(cfg.trebleDb) > 0.05f
        val useWidth = useEq && !cfg.monoDownmix && abs(cfg.stereoWidth) > 0.01f
        val useLimiter = cfg.limiterEnabled
        val mono = cfg.monoDownmix
        val separateLr = useSeparateLrFilters
        val filters = activeFilters
        val filtersL = activeFiltersLeft
        val filtersR = activeFiltersRight
        val filterCount = if (separateLr) filtersL.size else filters.size
        val rev = if (useEq && cfg.reverbPreset != ReverbPreset.OFF && cfg.reverbWet > 0.01f) reverbProcessor else null
        val revWet = cfg.reverbWet.coerceIn(0f, 0.75f)
        val ditherMode = cfg.ditherMode

        val frames = remaining / (2 * channels)
        inputBuffer.order(ByteOrder.LITTLE_ENDIAN)

        for (f in 0 until frames) {
            var left = inputBuffer.short.toFloat() / 32768f
            var right = if (channels >= 2) inputBuffer.short.toFloat() / 32768f else left
            if (channels > 2) {
                inputBuffer.position(inputBuffer.position() + (channels - 2) * 2)
            }

            left *= totalPreGain
            right *= totalPreGain

            if (useEq) {
                if (separateLr) {
                    for (i in 0 until filterCount) {
                        left = filtersL[i].processLeft(left)
                        right = filtersR[i].processRight(right)
                    }
                } else {
                    for (i in 0 until filterCount) {
                        val fl = filters[i]
                        left = fl.processLeft(left)
                        right = fl.processRight(right)
                    }
                }
                if (useBass) {
                    left = bassShelf.processLeft(left)
                    right = bassShelf.processRight(right)
                }
                if (useTreble) {
                    left = trebleShelf.processLeft(left)
                    right = trebleShelf.processRight(right)
                }

                if (rev != null) {
                    val wetL = rev.processLeft(left)
                    val wetR = rev.processRight(right)
                    left = left * (1f - revWet * 0.45f) + wetL * revWet
                    right = right * (1f - revWet * 0.45f) + wetR * revWet
                }

                if (mono) {
                    val m = 0.5f * (left + right)
                    left = m
                    right = m
                } else if (useWidth) {
                    val mid = 0.5f * (left + right)
                    val side = 0.5f * (left - right) * width
                    left = mid + side
                    right = mid - side
                }

                left *= balL
                right *= balR
            }

            // Guard against NaN/Infinity from extreme filter transitions
            if (!left.isFinite()) left = 0f
            if (!right.isFinite()) right = 0f

            if (useLimiter) {
                if (abs(left) > 0.96f || abs(right) > 0.96f) {
                    limiterOverloadCount.incrementAndGet()
                }
                left = softLimit(left)
                right = softLimit(right)
            } else {
                if (abs(left) > 1f || abs(right) > 1f) {
                    limiterOverloadCount.incrementAndGet()
                }
                left = left.coerceIn(-1f, 1f)
                right = right.coerceIn(-1f, 1f)
            }

            if (visualizerEnabled) {
                accumulateVisualizer(left, right)
            }

            val scaledL = left * 32767f
            val scaledR = right * 32767f
            val outL = quantizeWithDither(scaledL, ditherMode, isLeft = true)
            buffer.putShort(outL)
            if (channels >= 2) {
                val outR = quantizeWithDither(scaledR, ditherMode, isLeft = false)
                buffer.putShort(outR)
            }
            if (channels > 2) {
                var extra = channels - 2
                while (extra > 0) {
                    buffer.putShort(0)
                    extra--
                }
            }
        }

        if (visualizerEnabled && vizSampleCounter >= visualizerIntervalSamples) {
            emitVisualizerFrame()
        }

        buffer.flip()
        outputBuffer = buffer

        // Record lightweight timing diagnostics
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

    private fun nextUnitFloat(): Float {
        var x = rngState
        x = x xor (x shl 13)
        x = x xor (x ushr 17)
        x = x xor (x shl 5)
        rngState = x
        return ((x and 0xFFFF).toFloat() / 65535f) - 0.5f
    }

    private fun quantizeWithDither(sampleScaled: Float, mode: DitherMode, isLeft: Boolean): Short {
        return when (mode) {
            DitherMode.OFF -> sampleScaled.toInt().coerceIn(-32768, 32767).toShort()
            DitherMode.TRIANGULAR -> {
                val tpdf = nextUnitFloat() + nextUnitFloat()
                (sampleScaled + tpdf).toInt().coerceIn(-32768, 32767).toShort()
            }
            DitherMode.SHAPED -> {
                val err = if (isLeft) ditherErrL else ditherErrR
                val tpdf = (nextUnitFloat() + nextUnitFloat()) * 0.7f
                val dithered = sampleScaled + tpdf + err * 0.5f
                val q = dithered.toInt().coerceIn(-32768, 32767)
                if (isLeft) ditherErrL = sampleScaled - q else ditherErrR = sampleScaled - q
                q.toShort()
            }
        }
    }

    private fun softLimit(x: Float): Float {
        val ax = abs(x)
        return if (ax <= 0.85f) x else tanh(x.toDouble()).toFloat()
    }

    private fun rebuildFiltersIfNeeded(sampleRate: Int, force: Boolean) {
        val cfg = config
        if (!force && cfg == lastBuiltConfig && sampleRate == lastSampleRate) return
        lastBuiltConfig = cfg
        lastSampleRate = sampleRate

        // Precompute scalar DSP parameters once per config change
        cachedDvcScale = if (cfg.dvcHeadroomEnabled) 0.78f else 1.0f
        val toneCompensation = if (cfg.smoothToneGains && cfg.enabled) {
            val peakTone = max(abs(cfg.bassDb), abs(cfg.trebleDb))
            if (peakTone > 6f) -(peakTone - 6f) * 0.35f else 0f
        } else 0f
        cachedPreampLinear = if (cfg.enabled) {
            10.0.pow((cfg.preampDb + cfg.replayGainPreampDb + toneCompensation) / 20.0).toFloat()
        } else {
            10.0.pow(cfg.replayGainPreampDb / 20.0).toFloat()
        }
        cachedWidth = 1.0f + cfg.stereoWidth.coerceIn(-0.9f, 1.0f)
        cachedBalL = if (cfg.balance > 0f) (1f - cfg.balance) else 1f
        cachedBalR = if (cfg.balance < 0f) (1f + cfg.balance) else 1f

        if (sampleRate <= 0) {
            activeFilterCount = 0
            return
        }

        val bassF = cfg.bassFreqHz.coerceIn(30f, 300f)
        val bassQ = cfg.bassQ.coerceIn(0.3f, 2.0f)
        val trebleF = cfg.trebleFreqHz.coerceIn(2500f, 16000f)
        val trebleQ = cfg.trebleQ.coerceIn(0.3f, 2.0f)
        bassShelf.configureLowShelf(sampleRate.toFloat(), bassF, cfg.bassDb, bassQ)
        trebleShelf.configureHighShelf(sampleRate.toFloat(), trebleF, cfg.trebleDb, trebleQ)

        // Rebuild pre-allocated reverb buffer only when preset or sample rate changes
        if (cfg.reverbPreset != ReverbPreset.OFF &&
            (cfg.reverbPreset != lastReverbPreset || sampleRate != lastReverbSampleRate || reverbProcessor == null)
        ) {
            reverbProcessor = LightweightReverb(sampleRate, cfg.reverbPreset)
            lastReverbPreset = cfg.reverbPreset
            lastReverbSampleRate = sampleRate
        } else if (cfg.reverbPreset == ReverbPreset.OFF) {
            lastReverbPreset = ReverbPreset.OFF
        }

        useSeparateLrFilters = cfg.eqMode == EqMode.GRAPHIC_10 && cfg.independentLrEq
        if (useSeparateLrFilters) {
            activeFiltersLeft = buildGraphicBank(sampleRate, EQ_FREQS_10, cfg.bands10LeftDb, 1.41f)
            activeFiltersRight = buildGraphicBank(sampleRate, EQ_FREQS_10, cfg.bands10RightDb, 1.41f)
            activeFilters = emptyArray()
            activeFilterCount = if (cfg.enabled) activeFiltersLeft.size +
                (if (abs(cfg.bassDb) > 0.05f) 1 else 0) + (if (abs(cfg.trebleDb) > 0.05f) 1 else 0) else 0
            return
        }

        val built = when (cfg.eqMode) {
            EqMode.GRAPHIC_5 -> {
                val gains = interpolateGains(EQ_FREQS_10, cfg.bands10Db, EQ_FREQS_5)
                buildGraphicBank(sampleRate, EQ_FREQS_5, gains, 0.9f)
            }
            EqMode.GRAPHIC_10 -> buildGraphicBank(sampleRate, EQ_FREQS_10, cfg.bands10Db, 1.41f)
            EqMode.GRAPHIC_15 -> {
                val gains = interpolateGains(EQ_FREQS_10, cfg.bands10Db, EQ_FREQS_15)
                buildGraphicBank(sampleRate, EQ_FREQS_15, gains, 2.2f)
            }
            EqMode.GRAPHIC_31 -> buildGraphicBank(sampleRate, EQ_FREQS_31, cfg.bands31Db, 4.32f)
            EqMode.GRAPHIC_32 -> {
                val gains = interpolateGains(EQ_FREQS_31, cfg.bands31Db, EQ_FREQS_32)
                buildGraphicBank(sampleRate, EQ_FREQS_32, gains, 4.45f)
            }
            EqMode.PARAMETRIC -> {
                val enabledBands = cfg.parametricBands.filter { it.enabled }.take(64)
                Array(enabledBands.size) { idx ->
                    val band = enabledBands[idx]
                    StereoBiquad().apply {
                        val q = band.q.coerceIn(0.2f, 12f)
                        val f = band.freqHz.coerceIn(20f, sampleRate * 0.45f)
                        when (band.filterType) {
                            ParametricFilterType.PEAKING -> configurePeaking(sampleRate.toFloat(), f, band.gainDb, q)
                            ParametricFilterType.LOW_SHELF -> configureLowShelf(sampleRate.toFloat(), f, band.gainDb, q)
                            ParametricFilterType.HIGH_SHELF -> configureHighShelf(sampleRate.toFloat(), f, band.gainDb, q)
                            ParametricFilterType.BAND_PASS -> configureBandPass(sampleRate.toFloat(), f, q)
                        }
                    }
                }
            }
        }
        activeFilters = built
        activeFiltersLeft = emptyArray()
        activeFiltersRight = emptyArray()
        activeFilterCount = if (cfg.enabled) {
            built.size + (if (abs(cfg.bassDb) > 0.05f) 1 else 0) + (if (abs(cfg.trebleDb) > 0.05f) 1 else 0) +
                (if (cfg.reverbPreset != ReverbPreset.OFF) 1 else 0)
        } else 0
    }

    private fun buildGraphicBank(sampleRate: Int, freqs: List<Float>, gains: List<Float>, q: Float): Array<StereoBiquad> =
        Array(freqs.size) { idx ->
            val freq = freqs[idx]
            val gain = gains.getOrElse(idx) { 0f }
            StereoBiquad().apply {
                when (idx) {
                    0 -> configureLowShelf(sampleRate.toFloat(), freq, gain, 0.707f)
                    freqs.lastIndex -> configureHighShelf(sampleRate.toFloat(), freq, gain, 0.707f)
                    else -> configurePeaking(sampleRate.toFloat(), freq, gain, q)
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
        lowBandState = 0f
        midBandState = 0f
        prevSample = 0f
        ditherErrL = 0f
        ditherErrR = 0f
    }

    override fun reset() {
        flush()
        buffer = AudioProcessor.EMPTY_BUFFER
        inputAudioFormat = AudioFormat.NOT_SET
        outputAudioFormat = AudioFormat.NOT_SET
        vizBufA.fill(0f)
        vizBufB.fill(0f)
        vizAccum.fill(0f)
        vizSampleCounter = 0
        _visualizerLevels.value = vizBufA
    }

    companion object {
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
            if (!config.enabled) return 0f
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
                            ParametricFilterType.PEAKING -> {
                                val bw = (0.35f / b.q.coerceIn(0.25f, 10f))
                                b.gainDb * bellWeight(abs(logF - log10(b.freqHz.coerceAtLeast(20f))), bw)
                            }
                            ParametricFilterType.BAND_PASS -> {
                                val bw = (0.35f / b.q.coerceIn(0.25f, 10f))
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
            return kotlin.math.exp((-x * x * 1.15f).toDouble()).toFloat()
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
 * Compact pre-allocated 2-comb + 1-allpass Schroeder stereo reverb.
 * Zero allocations in processLeft/processRight.
 */
private class LightweightReverb(sampleRate: Int, preset: ReverbPreset) {
    private val scale = (sampleRate / 44100f).coerceIn(0.5f, 4f)
    private val room = preset.roomSize.coerceIn(0.2f, 0.92f)
    private val damp = preset.damping.coerceIn(0.1f, 0.8f)

    private val combL1 = CombDelay((1116 * scale).toInt().coerceAtLeast(64), room * 0.86f, damp)
    private val combL2 = CombDelay((1356 * scale).toInt().coerceAtLeast(64), room * 0.82f, damp)
    private val combR1 = CombDelay((1188 * scale).toInt().coerceAtLeast(64), room * 0.86f, damp)
    private val combR2 = CombDelay((1422 * scale).toInt().coerceAtLeast(64), room * 0.82f, damp)
    private val apL = AllpassDelay((556 * scale).toInt().coerceAtLeast(32), 0.5f)
    private val apR = AllpassDelay((579 * scale).toInt().coerceAtLeast(32), 0.5f)

    fun processLeft(x: Float): Float = apL.process((combL1.process(x) + combL2.process(x)) * 0.5f)
    fun processRight(x: Float): Float = apR.process((combR1.process(x) + combR2.process(x)) * 0.5f)

    fun reset() {
        combL1.reset(); combL2.reset(); combR1.reset(); combR2.reset()
        apL.reset(); apR.reset()
    }
}

private class CombDelay(size: Int, private val feedback: Float, private val damp: Float) {
    private val buf = FloatArray(size)
    private var idx = 0
    private var filterStore = 0f
    fun process(x: Float): Float {
        val out = buf[idx]
        filterStore = out * (1f - damp) + filterStore * damp
        val next = x + filterStore * feedback
        buf[idx] = if (next.isFinite()) next else 0f
        idx = if (idx + 1 >= buf.size) 0 else idx + 1
        return out
    }
    fun reset() { buf.fill(0f); idx = 0; filterStore = 0f }
}

private class AllpassDelay(size: Int, private val feedback: Float) {
    private val buf = FloatArray(size)
    private var idx = 0
    fun process(x: Float): Float {
        val bufOut = buf[idx]
        val y = -x + bufOut
        val next = x + bufOut * feedback
        buf[idx] = if (next.isFinite()) next else 0f
        idx = if (idx + 1 >= buf.size) 0 else idx + 1
        return y
    }
    fun reset() { buf.fill(0f); idx = 0 }
}

private class StereoBiquad {
    private var b0 = 1f
    private var b1 = 0f
    private var b2 = 0f
    private var a1 = 0f
    private var a2 = 0f

    private var x1L = 0f; private var x2L = 0f; private var y1L = 0f; private var y2L = 0f
    private var x1R = 0f; private var x2R = 0f; private var y1R = 0f; private var y2R = 0f

    fun configurePeaking(fs: Float, f0: Float, gainDb: Float, q: Float) {
        if (abs(gainDb) < 0.01f) { setIdentity(); return }
        val a = 10.0.pow(gainDb / 40.0)
        val w0 = 2.0 * PI * f0.coerceIn(20f, fs * 0.45f) / fs
        val alpha = sin(w0) / (2.0 * q.coerceIn(0.2f, 12f))
        val cosW0 = cos(w0)
        normalize(1.0 + alpha * a, -2.0 * cosW0, 1.0 - alpha * a, 1.0 + alpha / a, -2.0 * cosW0, 1.0 - alpha / a)
    }

    fun configureLowShelf(fs: Float, f0: Float, gainDb: Float, q: Float) {
        if (abs(gainDb) < 0.01f) { setIdentity(); return }
        val a = 10.0.pow(gainDb / 40.0)
        val w0 = 2.0 * PI * f0.coerceIn(20f, fs * 0.45f) / fs
        val sinW0 = sin(w0)
        val cosW0 = cos(w0)
        val alpha = sinW0 / (2.0 * q.coerceIn(0.2f, 12f))
        val twoSqrtAAlpha = 2.0 * sqrt(a) * alpha
        normalize(
            a * ((a + 1) - (a - 1) * cosW0 + twoSqrtAAlpha),
            2 * a * ((a - 1) - (a + 1) * cosW0),
            a * ((a + 1) - (a - 1) * cosW0 - twoSqrtAAlpha),
            (a + 1) + (a - 1) * cosW0 + twoSqrtAAlpha,
            -2 * ((a - 1) + (a + 1) * cosW0),
            (a + 1) + (a - 1) * cosW0 - twoSqrtAAlpha
        )
    }

    fun configureHighShelf(fs: Float, f0: Float, gainDb: Float, q: Float) {
        if (abs(gainDb) < 0.01f) { setIdentity(); return }
        val a = 10.0.pow(gainDb / 40.0)
        val w0 = 2.0 * PI * f0.coerceIn(20f, fs * 0.45f) / fs
        val sinW0 = sin(w0)
        val cosW0 = cos(w0)
        val alpha = sinW0 / (2.0 * q.coerceIn(0.2f, 12f))
        val twoSqrtAAlpha = 2.0 * sqrt(a) * alpha
        normalize(
            a * ((a + 1) + (a - 1) * cosW0 + twoSqrtAAlpha),
            -2 * a * ((a - 1) + (a + 1) * cosW0),
            a * ((a + 1) + (a - 1) * cosW0 - twoSqrtAAlpha),
            (a + 1) - (a - 1) * cosW0 + twoSqrtAAlpha,
            2 * ((a - 1) - (a + 1) * cosW0),
            (a + 1) - (a - 1) * cosW0 - twoSqrtAAlpha
        )
    }

    fun configureBandPass(fs: Float, f0: Float, q: Float) {
        val w0 = 2.0 * PI * f0.coerceIn(20f, fs * 0.45f) / fs
        val alpha = sin(w0) / (2.0 * q.coerceIn(0.2f, 12f))
        val cosW0 = cos(w0)
        normalize(alpha, 0.0, -alpha, 1.0 + alpha, -2.0 * cosW0, 1.0 - alpha)
    }

    private fun setIdentity() {
        b0 = 1f; b1 = 0f; b2 = 0f; a1 = 0f; a2 = 0f
    }

    private fun normalize(nb0: Double, nb1: Double, nb2: Double, na0: Double, na1: Double, na2: Double) {
        val inv = 1.0 / na0.coerceAtLeast(1e-9)
        b0 = (nb0 * inv).toFloat()
        b1 = (nb1 * inv).toFloat()
        b2 = (nb2 * inv).toFloat()
        a1 = (na1 * inv).toFloat()
        a2 = (na2 * inv).toFloat()
    }

    fun processLeft(x: Float): Float {
        var y = b0 * x + b1 * x1L + b2 * x2L - a1 * y1L - a2 * y2L
        if (!y.isFinite()) {
            x1L = 0f; x2L = 0f; y1L = 0f; y2L = 0f
            return 0f
        }
        x2L = x1L; x1L = x; y2L = y1L; y1L = y
        return y
    }

    fun processRight(x: Float): Float {
        var y = b0 * x + b1 * x1R + b2 * x2R - a1 * y1R - a2 * y2R
        if (!y.isFinite()) {
            x1R = 0f; x2R = 0f; y1R = 0f; y2R = 0f
            return 0f
        }
        x2R = x1R; x1R = x; y2R = y1R; y1R = y
        return y
    }

    fun reset() {
        x1L = 0f; x2L = 0f; y1L = 0f; y2L = 0f
        x1R = 0f; x2R = 0f; y1R = 0f; y2R = 0f
    }
}
