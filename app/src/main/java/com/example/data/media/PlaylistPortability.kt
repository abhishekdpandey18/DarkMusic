package com.example.data.media

import android.content.Context
import android.net.Uri
import com.example.domain.model.Track
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

enum class PlaylistFileFormat(val label: String, val extension: String, val mimeType: String) {
    M3U("M3U", "m3u", "audio/x-mpegurl"),
    M3U8("M3U8 (UTF-8)", "m3u8", "application/vnd.apple.mpegurl"),
    PLS("PLS", "pls", "audio/x-scpls"),
    WPL("WPL (XML)", "wpl", "application/vnd.ms-wpl")
}

data class ImportedPlaylistResult(
    val name: String,
    val matchedTrackIds: List<Long>,
    val totalEntries: Int
)

/**
 * Real SAF import/export supporting M3U, M3U8, PLS, and WPL playlists matched against
 * the local library by full path, filename, or title.
 */
object PlaylistPortability {

    suspend fun importPlaylist(
        context: Context,
        uri: Uri,
        displayName: String,
        libraryTracks: List<Track>
    ): Result<ImportedPlaylistResult> = withContext(Dispatchers.IO) {
        runCatching {
            val content = context.contentResolver.openInputStream(uri)?.use { stream ->
                stream.bufferedReader(Charsets.UTF_8).readText()
            } ?: error("Unable to read playlist file.")

            val lowerName = displayName.lowercase()
            val refs = when {
                lowerName.endsWith(".pls") || content.trimStart().startsWith("[playlist]", ignoreCase = true) ->
                    parsePlsReferences(content)
                lowerName.endsWith(".wpl") || content.contains("<smil", ignoreCase = true) ->
                    parseWplReferences(content)
                else ->
                    parseM3uReferences(content)
            }

            val byPath = libraryTracks.associateBy { normalizePath(it.filePath) }
            val byFileName = libraryTracks.groupBy { File(it.filePath).name.lowercase() }
            val byTitle = libraryTracks.groupBy { it.title.trim().lowercase() }

            val matched = mutableListOf<Long>()
            val seen = HashSet<Long>()
            refs.forEach { rawRef ->
                val normRef = normalizePath(rawRef)
                val fileName = normRef.substringAfterLast('/').lowercase()
                val baseNoExt = fileName.substringBeforeLast('.')

                val hit = byPath[normRef]
                    ?: byPath.entries.firstOrNull { normRef.isNotBlank() && it.key.endsWith(normRef) }?.value
                    ?: byFileName[fileName]?.firstOrNull()
                    ?: byTitle[baseNoExt]?.firstOrNull()

                if (hit != null && seen.add(hit.id)) {
                    matched.add(hit.id)
                }
            }

            val cleanName = displayName
                .substringBeforeLast('.')
                .trim()
                .ifBlank { "Imported Playlist" }

            ImportedPlaylistResult(
                name = cleanName,
                matchedTrackIds = matched,
                totalEntries = refs.size
            )
        }
    }

    suspend fun exportPlaylist(
        context: Context,
        uri: Uri,
        playlistName: String,
        tracks: List<Track>,
        format: PlaylistFileFormat
    ): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val payload = when (format) {
                PlaylistFileFormat.M3U, PlaylistFileFormat.M3U8 -> buildM3u(tracks)
                PlaylistFileFormat.PLS -> buildPls(tracks)
                PlaylistFileFormat.WPL -> buildWpl(playlistName, tracks)
            }
            context.contentResolver.openOutputStream(uri)?.use { out ->
                out.write(payload.toByteArray(Charsets.UTF_8))
            } ?: error("Unable to open playlist output destination.")
            "Exported \"${playlistName}\" (${tracks.size} tracks) as .${format.extension}"
        }
    }

    private fun parseM3uReferences(content: String): List<String> =
        content.lineSequence()
            .map { it.trim() }
            .filter { it.isNotEmpty() && !it.startsWith("#") }
            .toList()

    private fun parsePlsReferences(content: String): List<String> {
        val fileRegex = Regex("""^File\d+=(.+)$""", RegexOption.IGNORE_CASE)
        return content.lineSequence()
            .map { it.trim() }
            .mapNotNull { line -> fileRegex.find(line)?.groupValues?.getOrNull(1)?.trim() }
            .toList()
    }

    private fun parseWplReferences(content: String): List<String> {
        val mediaSrcRegex = Regex("""<media[^>]*src="([^"]+)"""", RegexOption.IGNORE_CASE)
        return mediaSrcRegex.findAll(content)
            .map { it.groupValues[1].trim() }
            .filter { it.isNotEmpty() }
            .toList()
    }

    private fun buildM3u(tracks: List<Track>): String = buildString {
        appendLine("#EXTM3U")
        tracks.forEach { t ->
            val sec = (t.durationMs / 1000L).coerceAtLeast(0L)
            appendLine("#EXTINF:$sec,${t.artist} - ${t.title}")
            appendLine(t.filePath.ifBlank { t.contentUri.toString() })
        }
    }

    private fun buildPls(tracks: List<Track>): String = buildString {
        appendLine("[playlist]")
        tracks.forEachIndexed { idx, t ->
            val n = idx + 1
            appendLine("File$n=${t.filePath.ifBlank { t.contentUri.toString() }}")
            appendLine("Title$n=${t.artist} - ${t.title}")
            appendLine("Length$n=${(t.durationMs / 1000L).coerceAtLeast(-1L)}")
        }
        appendLine("NumberOfEntries=${tracks.size}")
        appendLine("Version=2")
    }

    private fun buildWpl(title: String, tracks: List<Track>): String = buildString {
        val safeTitle = escapeXml(title)
        appendLine("""<?wpl version="1.0"?>""")
        appendLine("<smil>")
        appendLine("  <head>")
        appendLine("    <title>$safeTitle</title>")
        appendLine("  </head>")
        appendLine("  <body>")
        appendLine("    <seq>")
        tracks.forEach { t ->
            val src = escapeXml(t.filePath.ifBlank { t.contentUri.toString() })
            appendLine("""      <media src="$src"/>""")
        }
        appendLine("    </seq>")
        appendLine("  </body>")
        appendLine("</smil>")
    }

    private fun escapeXml(input: String): String =
        input.replace("&", "&amp;")
            .replace("<", "&lt;")
            .replace(">", "&gt;")
            .replace("\"", "&quot;")
            .replace("'", "&apos;")

    private fun normalizePath(raw: String): String =
        raw.replace('\\', '/').trim().lowercase()
}
