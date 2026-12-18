package com.example.audio

import android.content.Context
import android.media.MediaCodec
import android.media.MediaExtractor
import android.media.MediaFormat
import android.net.Uri
import android.util.LruCache
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import java.nio.ByteOrder
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.sqrt

/**
 * Decodes real peak waveform envelopes asynchronously with bounded LRU caching,
 * cooperative coroutine cancellation, and strict corruption/permission safety.
 */
class WaveformDecoder(private val context: Context) {

    @Volatile
    private var maxEntries: Int = 24
    private val cache: LruCache<Long, FloatArray> = LruCache(maxEntries)

    @Synchronized
    fun setMaxEntries(limit: Int) {
        val safe = limit.coerceIn(6, 96)
        if (safe != maxEntries) {
            maxEntries = safe
            cache.resize(safe)
        }
    }

    @Synchronized
    fun clearCache() {
        cache.evictAll()
    }

    @Synchronized
    fun cacheCount(): Int = cache.size()

    @Synchronized
    fun maxCacheEntries(): Int = maxEntries

    suspend fun getOrDecodeWaveform(trackId: Long, uri: Uri, bars: Int = 64): FloatArray {
        synchronized(this) { cache.get(trackId) }?.let { return it }
        return withContext(Dispatchers.IO) {
            val decoded = decodePeaks(uri, bars)
            if (decoded != null && decoded.isNotEmpty()) {
                synchronized(this@WaveformDecoder) { cache.put(trackId, decoded) }
                decoded
            } else {
                FloatArray(0)
            }
        }
    }

    private suspend fun decodePeaks(uri: Uri, bars: Int): FloatArray? {
        val extractor = MediaExtractor()
        var codec: MediaCodec? = null
        return try {
            extractor.setDataSource(context, uri, null)
            var audioTrackIdx = -1
            var format: MediaFormat? = null
            for (i in 0 until extractor.trackCount) {
                val f = extractor.getTrackFormat(i)
                val mime = f.getString(MediaFormat.KEY_MIME).orEmpty()
                if (mime.startsWith("audio/")) {
                    audioTrackIdx = i
                    format = f
                    break
                }
            }
            if (audioTrackIdx < 0 || format == null) return null

            val durationUs = if (format.containsKey(MediaFormat.KEY_DURATION)) {
                format.getLong(MediaFormat.KEY_DURATION)
            } else 0L
            if (durationUs <= 0L) return null

            val mime = format.getString(MediaFormat.KEY_MIME) ?: return null
            extractor.selectTrack(audioTrackIdx)
            codec = MediaCodec.createDecoderByType(mime)
            codec.configure(format, null, null, 0)
            codec.start()

            val peaks = FloatArray(bars)
            val info = MediaCodec.BufferInfo()
            val stepUs = durationUs / bars.coerceAtLeast(1)

            for (b in 0 until bars) {
                currentCoroutineContext().ensureActive()
                val targetUs = (b * stepUs).coerceAtLeast(0L)
                extractor.seekTo(targetUs, MediaExtractor.SEEK_TO_CLOSEST_SYNC)
                codec.flush()

                var rmsSum = 0.0
                var rmsSamples = 0
                var attempts = 0
                while (attempts < 4 && rmsSamples < 4096) {
                    attempts++
                    val inIdx = codec.dequeueInputBuffer(8_000)
                    if (inIdx >= 0) {
                        val inBuf = codec.getInputBuffer(inIdx) ?: break
                        val size = extractor.readSampleData(inBuf, 0)
                        if (size < 0) break
                        codec.queueInputBuffer(inIdx, 0, size, extractor.sampleTime, 0)
                        extractor.advance()
                    }
                    val outIdx = codec.dequeueOutputBuffer(info, 8_000)
                    if (outIdx >= 0) {
                        val outBuf = codec.getOutputBuffer(outIdx)
                        if (outBuf != null && info.size >= 2) {
                            outBuf.order(ByteOrder.LITTLE_ENDIAN)
                            val count = info.size / 2
                            val step = max(1, count / 128)
                            var i = 0
                            while (i < count) {
                                val s = abs(outBuf.getShort(info.offset + i * 2).toFloat() / 32768f)
                                rmsSum += (s * s).toDouble()
                                rmsSamples++
                                i += step
                            }
                        }
                        codec.releaseOutputBuffer(outIdx, false)
                    }
                }
                peaks[b] = if (rmsSamples > 0) sqrt(rmsSum / rmsSamples).toFloat() else 0.08f
            }

            val maxPeak = peaks.maxOrNull()?.coerceAtLeast(0.05f) ?: 1f
            FloatArray(bars) { idx -> (peaks[idx] / maxPeak).coerceIn(0.08f, 1f) }
        } catch (_: Throwable) {
            null
        } finally {
            runCatching { codec?.stop() }
            runCatching { codec?.release() }
            runCatching { extractor.release() }
        }
    }
}
