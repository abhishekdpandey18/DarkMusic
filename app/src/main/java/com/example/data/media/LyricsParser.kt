package com.example.data.media

import android.content.Context
import android.media.MediaMetadataRetriever
import com.example.domain.model.LyricLine
import com.example.domain.model.Track
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

class LyricsParser(private val context: Context) {

    suspend fun loadLyricsForTrack(track: Track): List<LyricLine> = withContext(Dispatchers.IO) {
        // 1. Look for sidecar .lrc file in same folder
        if (track.filePath.isNotBlank()) {
            val audioFile = File(track.filePath)
            val lrcFile = File(audioFile.parentFile, audioFile.nameWithoutExtension + ".lrc")
            if (lrcFile.exists() && lrcFile.canRead()) {
                val parsed = runCatching { parseLrc(lrcFile.readText()) }.getOrNull()
                if (!parsed.isNullOrEmpty()) return@withContext parsed
            }
        }

        // 2. Fallback: embedded lyrics tag (ID3/MP4/Vorbis) via best-effort header scan
        val embedded = readEmbeddedLyrics(track)
        if (!embedded.isNullOrBlank()) {
            val lrcAttempt = parseLrc(embedded)
            if (lrcAttempt.isNotEmpty()) return@withContext lrcAttempt
            return@withContext embedded.lines()
                .map { it.trim() }
                .filter { it.isNotBlank() }
                .mapIndexed { idx, line -> LyricLine(timeMs = idx * -1L - 1L, text = line) }
        }

        emptyList()
    }

    private fun readEmbeddedLyrics(track: Track): String? {
        if (track.filePath.isNotBlank()) {
            val file = File(track.filePath)
            if (file.exists() && file.canRead() && file.length() > 0) {
                try {
                    val maxScan = minOf(file.length(), 262144L).toInt()
                    val buf = ByteArray(maxScan)
                    file.inputStream().use { it.read(buf) }
                    val raw = String(buf, Charsets.ISO_8859_1)
                    // Look for common ID3 USLT or Vorbis LYRICS= blocks
                    val usltIndex = raw.indexOf("USLT")
                    if (usltIndex >= 0 && usltIndex + 16 < raw.length) {
                        val segment = raw.substring(usltIndex + 10, minOf(raw.length, usltIndex + 4096))
                        val cleaned = segment.substringAfter('\u0000')
                            .takeWhile { it != '\u0000' }
                            .trim()
                        if (cleaned.length > 20) return cleaned
                    }
                    val vorbisRegex = Regex("(?i)LYRICS=([^\\u0000]{20,4000})")
                    vorbisRegex.find(raw)?.groupValues?.getOrNull(1)?.let { return it }
                } catch (_: Exception) {
                    // Ignore unreadable headers
                }
            }
        }
        // Check metadata retriever fallback
        val retriever = MediaMetadataRetriever()
        return try {
            retriever.setDataSource(context, track.contentUri)
            null
        } catch (_: Exception) {
            null
        } finally {
            runCatching { retriever.release() }
        }
    }

    companion object {
        private val TIMESTAMP_REGEX = Regex("\\[(\\d{1,2}):(\\d{2})(?:[.:](\\d{1,3}))?]")

        fun parseLrc(content: String): List<LyricLine> {
            val lines = mutableListOf<LyricLine>()
            content.lineSequence().forEach { rawLine ->
                val matches = TIMESTAMP_REGEX.findAll(rawLine).toList()
                if (matches.isNotEmpty()) {
                    val text = rawLine.replace(TIMESTAMP_REGEX, "").trim()
                    if (text.isNotBlank()) {
                        matches.forEach { m ->
                            val min = m.groupValues[1].toLongOrNull() ?: 0L
                            val sec = m.groupValues[2].toLongOrNull() ?: 0L
                            val fracRaw = m.groupValues.getOrNull(3).orEmpty()
                            val millis = when (fracRaw.length) {
                                1 -> (fracRaw.toLongOrNull() ?: 0L) * 100L
                                2 -> (fracRaw.toLongOrNull() ?: 0L) * 10L
                                3 -> fracRaw.toLongOrNull() ?: 0L
                                else -> 0L
                            }
                            lines.add(LyricLine(timeMs = min * 60_000L + sec * 1_000L + millis, text = text))
                        }
                    }
                }
            }
            return lines.sortedBy { it.timeMs }
        }
    }
}
