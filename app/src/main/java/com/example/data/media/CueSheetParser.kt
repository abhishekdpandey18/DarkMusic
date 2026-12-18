package com.example.data.media

import android.content.Context
import android.net.Uri
import com.example.data.local.CueTrackEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Parses standard .cue sheet files (standalone or embedded CUESHEET tag text)
 * into Room CueTrackEntity entries with exact millisecond offsets (75 fps CD frames).
 */
object CueSheetParser {

    private data class RawCueTrack(
        val trackNumber: Int,
        var title: String = "",
        var performer: String = "",
        var startMs: Long = 0L,
        var audioFile: String = ""
    )

    fun parseText(cuePathOrUri: String, rawText: String): List<CueTrackEntity> {
        var albumTitle = ""
        var albumPerformer = ""
        var currentFile = ""
        val tracks = mutableListOf<RawCueTrack>()
        var currentTrack: RawCueTrack? = null

        val quotedRegex = Regex("\"([^\"]+)\"")
        val trackRegex = Regex("""^\s*TRACK\s+(\d+)\s+AUDIO""", RegexOption.IGNORE_CASE)
        val indexRegex = Regex("""^\s*INDEX\s+01\s+(\d+):(\d+):(\d+)""", RegexOption.IGNORE_CASE)

        rawText.lineSequence().forEach { rawLine ->
            val line = rawLine.trim()
            if (line.isEmpty()) return@forEach

            when {
                line.startsWith("FILE ", ignoreCase = true) -> {
                    currentFile = quotedRegex.find(line)?.groupValues?.getOrNull(1)
                        ?: line.removePrefix("FILE").trim().substringBeforeLast(' ').trim()
                }
                trackRegex.matches(line) -> {
                    val m = trackRegex.find(line) ?: return@forEach
                    currentTrack?.let { tracks.add(it) }
                    val num = m.groupValues[1].toIntOrNull() ?: (tracks.size + 1)
                    currentTrack = RawCueTrack(
                        trackNumber = num,
                        performer = albumPerformer,
                        audioFile = currentFile
                    )
                }
                line.startsWith("TITLE ", ignoreCase = true) -> {
                    val value = quotedRegex.find(line)?.groupValues?.getOrNull(1)
                        ?: line.substringAfter(' ').trim().trim('"')
                    if (currentTrack == null) albumTitle = value else currentTrack?.title = value
                }
                line.startsWith("PERFORMER ", ignoreCase = true) -> {
                    val value = quotedRegex.find(line)?.groupValues?.getOrNull(1)
                        ?: line.substringAfter(' ').trim().trim('"')
                    if (currentTrack == null) albumPerformer = value else currentTrack?.performer = value
                }
                indexRegex.matches(line) -> {
                    val m = indexRegex.find(line) ?: return@forEach
                    val minutes = m.groupValues[1].toLongOrNull() ?: 0L
                    val seconds = m.groupValues[2].toLongOrNull() ?: 0L
                    val frames = m.groupValues[3].toLongOrNull() ?: 0L
                    val ms = (minutes * 60_000L) + (seconds * 1_000L) + ((frames * 1000L) / 75L)
                    currentTrack?.startMs = ms
                }
            }
        }
        currentTrack?.let { tracks.add(it) }

        if (tracks.isEmpty()) return emptyList()

        return tracks.mapIndexed { idx, t ->
            val nextStart = tracks.getOrNull(idx + 1)
                ?.takeIf { it.audioFile == t.audioFile && it.startMs > t.startMs }
                ?.startMs ?: -1L
            CueTrackEntity(
                cueFilePath = cuePathOrUri,
                audioFilePath = t.audioFile,
                trackNumber = t.trackNumber,
                title = t.title.ifBlank { "Track ${t.trackNumber}" },
                artist = t.performer.ifBlank { albumPerformer.ifBlank { "Unknown Artist" } },
                album = albumTitle.ifBlank { "CUE Album" },
                startMs = t.startMs,
                endMs = nextStart
            )
        }
    }

    suspend fun parseFromUri(context: Context, uri: Uri): Result<List<CueTrackEntity>> =
        withContext(Dispatchers.IO) {
            runCatching {
                val text = context.contentResolver.openInputStream(uri)?.use { stream ->
                    stream.bufferedReader(Charsets.UTF_8).readText()
                } ?: error("Unable to open CUE sheet.")
                val parsed = parseText(uri.toString(), text)
                if (parsed.isEmpty()) error("No AUDIO tracks found in CUE sheet.")
                parsed
            }
        }
}
