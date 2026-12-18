package com.example.data.media

import android.content.ContentUris
import android.content.Context
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import com.example.domain.model.Track
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

class MediaStoreScanner(private val context: Context) {

    suspend fun scanAudioTracks(): List<Track> = withContext(Dispatchers.IO) {
        val tracks = mutableListOf<Track>()
        val genreMap = loadGenreMap()

        val collection: Uri = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            MediaStore.Audio.Media.getContentUri(MediaStore.VOLUME_EXTERNAL)
        } else {
            MediaStore.Audio.Media.EXTERNAL_CONTENT_URI
        }

        val projection = buildList {
            add(MediaStore.Audio.Media._ID)
            add(MediaStore.Audio.Media.TITLE)
            add(MediaStore.Audio.Media.ARTIST)
            add(MediaStore.Audio.Media.ALBUM)
            add(MediaStore.Audio.Media.ALBUM_ID)
            add(MediaStore.Audio.Media.DURATION)
            add(MediaStore.Audio.Media.DATE_ADDED)
            add(MediaStore.Audio.Media.DATE_MODIFIED)
            add(MediaStore.Audio.Media.YEAR)
            add(MediaStore.Audio.Media.SIZE)
            add(MediaStore.Audio.Media.MIME_TYPE)
            @Suppress("DEPRECATION")
            add(MediaStore.Audio.Media.DATA)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                add(MediaStore.Audio.Media.GENRE)
            }
        }.toTypedArray()

        val selection = "${MediaStore.Audio.Media.IS_MUSIC} != 0 OR ${MediaStore.Audio.Media.MIME_TYPE} LIKE ?"
        val selectionArgs = arrayOf("audio/%")
        val sortOrder = "${MediaStore.Audio.Media.DATE_ADDED} DESC"

        val albumArtBaseUri = Uri.parse("content://media/external/audio/albumart")

        try {
            context.contentResolver.query(
                collection,
                projection,
                selection,
                selectionArgs,
                sortOrder
            )?.use { cursor ->
                val idCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media._ID)
                val titleCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.TITLE)
                val artistCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ARTIST)
                val albumCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM)
                val albumIdCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM_ID)
                val durationCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DURATION)
                val dateAddedCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DATE_ADDED)
                val dateModCol = cursor.getColumnIndex(MediaStore.Audio.Media.DATE_MODIFIED)
                val yearCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.YEAR)
                val sizeCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.SIZE)
                val mimeCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.MIME_TYPE)
                @Suppress("DEPRECATION")
                val dataCol = cursor.getColumnIndex(MediaStore.Audio.Media.DATA)
                val genreCol = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                    cursor.getColumnIndex(MediaStore.Audio.Media.GENRE)
                } else -1

                while (cursor.moveToNext()) {
                    val id = cursor.getLong(idCol)
                    val durationMs = cursor.getLong(durationCol)
                    val sizeBytes = cursor.getLong(sizeCol)
                    if (durationMs <= 0L && sizeBytes <= 0L) continue

                    val filePath = if (dataCol >= 0) cursor.getString(dataCol).orEmpty() else ""
                    val mimeType = cursor.getString(mimeCol).orEmpty()
                    val ext = filePath.substringAfterLast('.', "").lowercase()
                    val isSupported = ext in SUPPORTED_EXT ||
                        mimeType.startsWith("audio/", ignoreCase = true)
                    if (!isSupported) continue

                    val contentUri = ContentUris.withAppendedId(collection, id)
                    val rawTitle = cursor.getString(titleCol)?.takeIf { it.isNotBlank() }
                        ?: File(filePath).nameWithoutExtension.ifBlank { "Unknown Track" }
                    val rawArtist = cursor.getString(artistCol)
                        ?.takeIf { it.isNotBlank() && it != "<unknown>" }
                        ?: "Unknown Artist"
                    val rawAlbum = cursor.getString(albumCol)
                        ?.takeIf { it.isNotBlank() && it != "<unknown>" }
                        ?: "Unknown Album"
                    val albumId = cursor.getLong(albumIdCol)
                    val albumArtUri = if (albumId > 0L) {
                        ContentUris.withAppendedId(albumArtBaseUri, albumId)
                    } else null

                    val parentFile = if (filePath.isNotBlank()) File(filePath).parentFile else null
                    val folderPath = parentFile?.absolutePath ?: "/Internal Storage"
                    val folderName = parentFile?.name?.takeIf { it.isNotBlank() } ?: "Music"

                    val directGenre = if (genreCol >= 0) cursor.getString(genreCol) else null
                    val genre = directGenre?.takeIf { it.isNotBlank() }
                        ?: genreMap[id]?.takeIf { it.isNotBlank() }
                        ?: "Unknown Genre"

                    tracks.add(
                        Track(
                            id = id,
                            contentUri = contentUri,
                            title = rawTitle,
                            artist = rawArtist,
                            album = rawAlbum,
                            albumId = albumId,
                            albumArtUri = albumArtUri,
                            genre = genre,
                            folderPath = folderPath,
                            folderName = folderName,
                            filePath = filePath,
                            durationMs = durationMs,
                            dateAddedSec = cursor.getLong(dateAddedCol),
                            dateModifiedSec = if (dateModCol >= 0) cursor.getLong(dateModCol) else cursor.getLong(dateAddedCol),
                            year = cursor.getInt(yearCol),
                            sizeBytes = sizeBytes,
                            mimeType = mimeType
                        )
                    )
                }
            }
        } catch (_: SecurityException) {
            return@withContext emptyList()
        } catch (_: Exception) {
            return@withContext emptyList()
        }

        tracks
    }

    suspend fun enrichTechnicalDetails(track: Track): Track = withContext(Dispatchers.IO) {
        val retriever = MediaMetadataRetriever()
        var bitrateKbps = track.bitrateKbps
        var sampleRateHz = track.sampleRateHz
        var replayGainDb = track.replayGainDb
        try {
            retriever.setDataSource(context, track.contentUri)
            bitrateKbps = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_BITRATE)
                ?.toIntOrNull()?.div(1000) ?: 0
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                sampleRateHz = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_SAMPLERATE)
                    ?.toIntOrNull() ?: 0
            }
            // Best-effort ReplayGain parsing for supported files
            if (track.filePath.isNotBlank()) {
                replayGainDb = ReplayGainReader.readTrackGainDb(File(track.filePath))
            }
        } catch (_: Exception) {
            // Keep defaults when metadata is unavailable
        } finally {
            runCatching { retriever.release() }
        }
        track.copy(
            bitrateKbps = bitrateKbps,
            sampleRateHz = sampleRateHz,
            replayGainDb = replayGainDb
        )
    }

    private fun loadGenreMap(): Map<Long, String> {
        val result = mutableMapOf<Long, String>()
        try {
            val genresUri = MediaStore.Audio.Genres.EXTERNAL_CONTENT_URI
            context.contentResolver.query(
                genresUri,
                arrayOf(MediaStore.Audio.Genres._ID, MediaStore.Audio.Genres.NAME),
                null,
                null,
                null
            )?.use { cursor ->
                val idCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Genres._ID)
                val nameCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Genres.NAME)
                while (cursor.moveToNext()) {
                    val genreId = cursor.getLong(idCol)
                    val genreName = cursor.getString(nameCol)?.takeIf { it.isNotBlank() } ?: continue
                    val membersUri = MediaStore.Audio.Genres.Members.getContentUri("external", genreId)
                    context.contentResolver.query(
                        membersUri,
                        arrayOf(MediaStore.Audio.Genres.Members.AUDIO_ID),
                        null,
                        null,
                        null
                    )?.use { mc ->
                        val audioIdCol = mc.getColumnIndexOrThrow(MediaStore.Audio.Genres.Members.AUDIO_ID)
                        while (mc.moveToNext()) {
                            result[mc.getLong(audioIdCol)] = genreName
                        }
                    }
                }
            }
        } catch (_: Exception) {
            // Ignore genre lookup issues on scoped Android versions
        }
        return result
    }

    companion object {
        private val SUPPORTED_EXT = setOf("mp3", "flac", "wav", "aac", "m4a", "ogg", "opus", "alac")
    }
}

object ReplayGainReader {
    private val RG_REGEX = Regex(
        "(?i)replaygain_track_gain\\s*[:=\\u0000]+\\s*([+-]?\\d+(?:\\.\\d+)?)\\s*dB"
    )

    fun readTrackGainDb(file: File): Float {
        if (!file.exists() || !file.canRead()) return 0f
        return try {
            val bytes = ByteArray(minOf(file.length(), 65536L).toInt())
            file.inputStream().use { input ->
                val read = input.read(bytes)
                if (read <= 0) return 0f
                val snippet = String(bytes, 0, read, Charsets.ISO_8859_1)
                val match = RG_REGEX.find(snippet)
                match?.groupValues?.getOrNull(1)?.toFloatOrNull()?.coerceIn(-15f, 15f) ?: 0f
            }
        } catch (_: Exception) {
            0f
        }
    }
}
