package com.example.audio

import androidx.media3.common.C
import androidx.media3.common.audio.AudioProcessor.AudioFormat
import androidx.media3.common.util.UnstableApi
import com.example.domain.model.DitherMode
import com.example.domain.model.DspConfig
import com.example.domain.model.EqMode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.log10
import kotlin.math.max
import kotlin.math.roundToInt
import kotlin.math.sin

@UnstableApi
class PowerampDspVerificationTest {

    private val sampleRate = 48_000
    private val stereo = 2

    private fun pcm16Format() = AudioFormat(sampleRate, stereo, C.ENCODING_PCM_16BIT)
    private fun pcm24Format() = AudioFormat(sampleRate, stereo, C.ENCODING_PCM_24BIT)
    private fun pcmFloatFormat() = AudioFormat(sampleRate, stereo, C.ENCODING_PCM_FLOAT)

    private fun makeStereoSinePcm16(
        frames: Int,
        freqHz: Double,
        ampL: Double = 0.8,
        ampR: Double = 0.8
    ): ByteBuffer {
        val buf = ByteBuffer.allocateDirect(frames * 4).order(ByteOrder.LITTLE_ENDIAN)
        for (i in 0 until frames) {
            val s = sin(2.0 * PI * freqHz * i / sampleRate)
            val l = (s * ampL * 32767.0).roundToInt().coerceIn(-32768, 32767).toShort()
            val r = (s * ampR * 32767.0).roundToInt().coerceIn(-32768, 32767).toShort()
            buf.putShort(l)
            buf.putShort(r)
        }
        buf.flip()
        return buf
    }

    private fun makeStereoSinePcm24(frames: Int, freqHz: Double, amp: Double = 0.7): ByteBuffer {
        val buf = ByteBuffer.allocateDirect(frames * 6).order(ByteOrder.LITTLE_ENDIAN)
        val scale = 8_388_607.0
        for (i in 0 until frames) {
            val v = (sin(2.0 * PI * freqHz * i / sampleRate) * amp * scale).roundToInt()
                .coerceIn(-8_388_608, 8_388_607)
            repeat(2) {
                buf.put((v and 0xFF).toByte())
                buf.put(((v shr 8) and 0xFF).toByte())
                buf.put(((v shr 16) and 0xFF).toByte())
            }
        }
        buf.flip()
        return buf
    }

    private fun makeStereoSineFloat(frames: Int, freqHz: Double, amp: Double = 0.8): ByteBuffer {
        val buf = ByteBuffer.allocateDirect(frames * 8).order(ByteOrder.LITTLE_ENDIAN)
        for (i in 0 until frames) {
            val s = (sin(2.0 * PI * freqHz * i / sampleRate) * amp).toFloat()
            buf.putFloat(s)
            buf.putFloat(s)
        }
        buf.flip()
        return buf
    }

    private fun readPcm16Samples(buf: ByteBuffer): ShortArray {
        val count = buf.remaining() / 2
        val out = ShortArray(count)
        for (i in 0 until count) {
            out[i] = buf.short
        }
        return out
    }

    private fun readPcm24Sample(buf: ByteBuffer): Double {
        val b0 = buf.get().toInt() and 0xFF
        val b1 = buf.get().toInt() and 0xFF
        val b2 = buf.get().toInt()
        val signed = (b2 shl 16) or (b1 shl 8) or b0
        return signed / 8_388_608.0
    }

    @Test
    fun pureDirectBypassIsBitExact() {
        val dsp = PowerampDspAudioProcessor()
        dsp.updateConfig(
            DspConfig(
                enabled = true,
                pureDirectBypass = true,
                eqMode = EqMode.GRAPHIC_10,
                bands10Db = List(10) { 12f },
                bassDb = 12f,
                trebleDb = 12f,
                preampDb = 12f,
                stereoWidth = 1f,
                ditherMode = DitherMode.TRIANGULAR
            )
        )
        dsp.configure(pcm16Format())
        dsp.flush()

        val input = makeStereoSinePcm16(frames = 2048, freqHz = 1000.0, ampL = 0.9, ampR = 0.6)
        val expected = ShortArray(input.remaining() / 2)
        val dup = input.duplicate().order(ByteOrder.LITTLE_ENDIAN)
        for (i in expected.indices) expected[i] = dup.short

        dsp.queueInput(input)
        val output = dsp.output
        val actual = readPcm16Samples(output)

        assertEquals("Output length must match input exactly", expected.size, actual.size)
        for (i in expected.indices) {
            assertEquals("Sample $i must be bit-identical in Pure Direct Bypass", expected[i], actual[i])
        }
        assertTrue(dsp.getTelemetry().pureDirectActive)
    }

    @Test
    fun defaultFlatResponseIsTransparent() {
        val dsp = PowerampDspAudioProcessor()
        val cfg = DspConfig(
            enabled = true,
            pureDirectBypass = false,
            ditherMode = DitherMode.OFF
        )
        assertFalse("Pure Direct must default to false", cfg.pureDirectBypass)
        assertTrue("Auto headroom must default to true", cfg.autoHeadroomEnabled)
        assertEquals("Default dither must be TRIANGULAR (TPDF)", DitherMode.TRIANGULAR, DspConfig().ditherMode)

        dsp.updateConfig(cfg)
        dsp.configure(pcm16Format())
        dsp.flush()

        val frames = 4096
        val inBuf = makeStereoSinePcm16(frames = frames, freqHz = 1000.0, ampL = 0.5, ampR = 0.5)
        dsp.queueInput(inBuf)
        val out = readPcm16Samples(dsp.output)

        // Compare steady-state RMS (skip first 512 frames for lookahead latency flush)
        var inSq = 0.0
        var outSq = 0.0
        val startFrame = 512
        val countFrames = frames - startFrame
        for (f in startFrame until frames) {
            val expected = 0.5 * sin(2.0 * PI * 1000.0 * f / sampleRate)
            inSq += expected * expected
            val actual = out[f * 2] / 32768.0
            outSq += actual * actual
        }
        val inRms = kotlin.math.sqrt(inSq / countFrames)
        val outRms = kotlin.math.sqrt(outSq / countFrames)
        val deltaDb = 20.0 * log10((outRms / inRms).coerceAtLeast(1e-9))

        assertTrue("Flat response must stay within ±0.05 dB (was $deltaDb dB)", abs(deltaDb) <= 0.05)
        assertEquals(0L, dsp.getTelemetry().nanGuardCount)
    }

    @Test
    fun extremePlus12DbBassIsLimitedWithoutClipping() {
        val dsp = PowerampDspAudioProcessor()
        dsp.updateConfig(
            DspConfig(
                enabled = true,
                pureDirectBypass = false,
                autoHeadroomEnabled = true,
                limiterEnabled = true,
                eqMode = EqMode.GRAPHIC_10,
                bands10Db = listOf(12f, 12f, 6f, 0f, 0f, 0f, 0f, 0f, 0f, 0f),
                bassDb = 12f,
                preampDb = 6f,
                ditherMode = DitherMode.OFF
            )
        )
        dsp.configure(pcm16Format())
        dsp.flush()

        val frames = 16_384
        val outPeak = run {
            var peak = 0.0
            val blockFrames = 1024
            var pos = 0
            while (pos < frames) {
                val buf = ByteBuffer.allocateDirect(blockFrames * 4).order(ByteOrder.LITTLE_ENDIAN)
                for (i in 0 until blockFrames) {
                    val s = (sin(2.0 * PI * 50.0 * (pos + i) / sampleRate) * 0.99 * 32767.0)
                        .roundToInt().toShort()
                    buf.putShort(s)
                    buf.putShort(s)
                }
                buf.flip()
                dsp.queueInput(buf)
                val out = readPcm16Samples(dsp.output)
                for (sample in out) {
                    peak = max(peak, abs(sample.toDouble()) / 32768.0)
                }
                pos += blockFrames
            }
            peak
        }

        // Ceiling is -0.3 dBFS (0.96605); allow tiny 1-LSB rounding tolerance
        assertTrue(
            "Peak output ($outPeak) must never clip above -0.3 dBFS ceiling (0.968)",
            outPeak <= 0.968
        )
        val telemetry = dsp.getTelemetry()
        assertTrue(
            "Auto headroom must engage negative dB (was ${telemetry.autoHeadroomDb})",
            telemetry.autoHeadroomDb < 0f
        )
        assertEquals("Zero NaN guards expected", 0L, telemetry.nanGuardCount)
    }

    @Test
    fun rapidSliderSweepAndFlushProduceZeroNaN() {
        val dsp = PowerampDspAudioProcessor()
        dsp.configure(pcmFloatFormat())
        dsp.flush()

        val gains = listOf(-12f, 0f, 12f, -15f, 15f, 6f, -6f)
        for (i in 0 until 20) {
            val g = gains[i % gains.size]
            dsp.updateConfig(
                DspConfig(
                    enabled = true,
                    eqMode = EqMode.GRAPHIC_10,
                    bands10Db = List(10) { idx -> if (idx % 2 == 0) g else -g },
                    bassDb = g,
                    trebleDb = -g,
                    stereoWidth = if (i % 3 == 0) 0.9f else -0.5f,
                    crossfeedAmount = if (i % 2 == 0) 0.6f else 0f,
                    tubeWarmth = if (i % 4 == 0) 0.5f else 0f,
                    nightCompressorEnabled = i % 2 == 1,
                    loudnessContourEnabled = i % 3 == 1
                )
            )
            val input = makeStereoSineFloat(frames = 512, freqHz = 220.0 + i * 150.0, amp = 0.85)
            dsp.queueInput(input)
            val out = dsp.output
            while (out.hasRemaining()) {
                val sample = out.float
                assertTrue("Sample must be finite during sweep #$i (got $sample)", sample.isFinite())
            }
            if (i % 5 == 0) dsp.flush()
        }

        assertEquals("Zero NaN/Inf resets should occur", 0L, dsp.getTelemetry().nanGuardCount)
    }

    @Test
    fun stereoChannelsAreCompletelyIsolated() {
        val dsp = PowerampDspAudioProcessor()
        dsp.updateConfig(
            DspConfig(
                enabled = true,
                pureDirectBypass = false,
                eqMode = EqMode.GRAPHIC_10,
                bands10Db = listOf(6f, 4f, 0f, -3f, 2f, 4f, 0f, 0f, 3f, 5f),
                crossfeedAmount = 0f,
                stereoWidth = 0f,
                ditherMode = DitherMode.OFF
            )
        )
        dsp.configure(pcmFloatFormat())
        dsp.flush()

        val frames = 4096
        val buf = ByteBuffer.allocateDirect(frames * 8).order(ByteOrder.LITTLE_ENDIAN)
        for (i in 0 until frames) {
            val l = (sin(2.0 * PI * 1000.0 * i / sampleRate) * 0.7).toFloat()
            buf.putFloat(l)
            buf.putFloat(0f) // Completely silent right channel
        }
        buf.flip()
        dsp.queueInput(buf)
        val out = dsp.output

        var maxLeft = 0.0
        var maxRight = 0.0
        while (out.hasRemaining()) {
            val l = abs(out.float.toDouble())
            val r = abs(out.float.toDouble())
            maxLeft = max(maxLeft, l)
            maxRight = max(maxRight, r)
        }
        assertTrue("Left channel must carry strong signal (was $maxLeft)", maxLeft > 0.1)
        assertTrue("Right channel must stay silent (< -100 dB, was $maxRight)", maxRight < 1e-5)
    }

    @Test
    fun replayGainPeakCapPreventsClipping() {
        val dsp = PowerampDspAudioProcessor()
        dsp.updateConfig(
            DspConfig(
                enabled = true,
                pureDirectBypass = false,
                autoHeadroomEnabled = false,
                limiterEnabled = false,
                ditherMode = DitherMode.OFF
            )
        )
        dsp.setReplayGain(db = 6.0f, peakLinear = 0.9f)
        dsp.configure(pcmFloatFormat())
        dsp.flush()

        val input = makeStereoSineFloat(frames = 4096, freqHz = 440.0, amp = 0.9)
        dsp.queueInput(input)
        val out = dsp.output

        var peak = 0.0
        while (out.hasRemaining()) {
            peak = max(peak, abs(out.float.toDouble()))
        }
        // ReplayGain cap ceiling is -0.5 dBFS (0.94406)
        assertTrue(
            "Peak-capped ReplayGain output ($peak) must not exceed -0.5 dBFS (0.945)",
            peak <= 0.945
        )
    }

    @Test
    fun multiFormatPcm24AndFloatSupported() {
        val dsp = PowerampDspAudioProcessor()
        dsp.updateConfig(DspConfig(enabled = true, pureDirectBypass = false))

        // PCM 24-bit
        val out24Fmt = dsp.configure(pcm24Format())
        assertEquals(C.ENCODING_PCM_24BIT, out24Fmt.encoding)
        dsp.flush()
        dsp.queueInput(makeStereoSinePcm24(frames = 1024, freqHz = 880.0, amp = 0.7))
        val out24 = dsp.output
        assertEquals(1024 * 6, out24.remaining())
        var peak24 = 0.0
        while (out24.hasRemaining()) {
            val s = readPcm24Sample(out24)
            assertTrue(s.isFinite())
            peak24 = max(peak24, abs(s))
        }
        assertTrue("24-bit output must remain non-silent and unclipped ($peak24)", peak24 in 0.2..1.0)

        // PCM Float
        val outFloatFmt = dsp.configure(pcmFloatFormat())
        assertEquals(C.ENCODING_PCM_FLOAT, outFloatFmt.encoding)
        dsp.flush()
        dsp.queueInput(makeStereoSineFloat(frames = 1024, freqHz = 880.0, amp = 0.7))
        val outF = dsp.output
        assertEquals(1024 * 8, outF.remaining())
        var peakF = 0.0
        while (outF.hasRemaining()) {
            val s = outF.float.toDouble()
            assertTrue(s.isFinite())
            peakF = max(peakF, abs(s))
        }
        assertTrue("Float output must remain non-silent and unclipped ($peakF)", peakF in 0.2..1.0)
    }

    @Test
    fun lowEndCpuBudgetTiming() {
        val dsp = PowerampDspAudioProcessor()
        dsp.updateConfig(
            DspConfig(
                enabled = true,
                pureDirectBypass = false,
                eqMode = EqMode.GRAPHIC_10,
                bands10Db = listOf(4f, 3f, 1f, -1f, 0f, 1f, 2f, 2f, 3f, 4f),
                bassDb = 3f,
                trebleDb = 2f,
                limiterEnabled = true,
                ditherMode = DitherMode.TRIANGULAR
            )
        )
        dsp.configure(pcm16Format())
        dsp.flush()

        val blockFrames = 1024
        val blocks = 100
        // Pre-build reusable input bytes
        val template = makeStereoSinePcm16(blockFrames, 440.0, 0.7, 0.7)
        val raw = ByteArray(template.remaining())
        template.get(raw)
        val reusableIn = ByteBuffer.allocateDirect(raw.size).order(ByteOrder.LITTLE_ENDIAN)

        // Warmup
        reusableIn.put(raw).flip()
        dsp.queueInput(reusableIn)

        val realTimeBudgetMs = (blockFrames * blocks * 1000.0) / sampleRate // ~2133 ms
        val startNs = System.nanoTime()
        repeat(blocks) {
            reusableIn.clear()
            reusableIn.put(raw)
            reusableIn.flip()
            dsp.queueInput(reusableIn)
        }
        val elapsedMs = (System.nanoTime() - startNs) / 1_000_000.0

        assertTrue(
            "100 stereo blocks must finish well under real-time budget (${elapsedMs}ms vs ${realTimeBudgetMs}ms)",
            elapsedMs < realTimeBudgetMs * 0.5
        )
    }
}
