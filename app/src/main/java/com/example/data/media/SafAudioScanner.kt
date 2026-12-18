package com.example.data.media

import android.content.Context
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.provider.DocumentsContract
import com.example.domain.model.Track
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.abs

/**
 * Lightweight zero-dependency SAF folder tree scanner using DocumentsContract.
 * Picks up unindexed FLAC, ALAC, OPUS, WAV, MP3, M4A, AAC, and OGG files from user-selected folders.
 */
class SafAudioScanner(private val context: Context) {

    suspend fun scanTreeUris(treeUris: List<String>, existingIds: Set<Long>): List<Track> =
        withContext(Dispatchers.IO) {
            val found = mutableListOf<Track>()
            treeUris.forEach { rawTree ->
                runCatching {
                    val treeUri = Uri.parse(rawTree)
                    val rootDocId = DocumentsContract.getTreeDocumentId(treeUri)
                    traverse(treeUri, rootDocId, found, existingIds, depth = 0)
                }
            }
            found
        }

    private fun traverse(
        treeUri: Uri,
        parentDocId: String,
        out: MutableList<Track>,
        existingIds: Set<Long>,
        depth: Int
    ) {
        if (depth > 4) return
        val childrenUri = DocumentsContract.buildChildDocumentsUriUsingTree(treeUri, parentDocId)
        val projection = arrayOf(
            DocumentsContract.Document.COLUMN_DOCUMENT_ID,
            DocumentsContract.Document.COLUMN_DISPLAY_NAME,
            DocumentsContract.Document.COLUMN_MIME_TYPE,
            DocumentsContract.Document.COLUMN_SIZE,
            DocumentsContract.Document.COLUMN_LAST_MODIFIED
        )
        runCatching {
            context.contentResolver.query(childrenUri, projection, null, null, null)?.use { cursor ->
                val idCol = cursor.getColumnIndexOrThrow(DocumentsContract.Document.COLUMN_DOCUMENT_ID)
                val nameCol = cursor.getColumnIndexOrThrow(DocumentsContract.Document.COLUMN_DISPLAY_NAME)
                val mimeCol = cursor.getColumnIndexOrThrow(DocumentsContract.Document.COLUMN_MIME_TYPE)
                val sizeCol = cursor.getColumnIndexOrThrow(DocumentsContract.Document.COLUMN_SIZE)
                val modCol = cursor.getColumnIndexOrThrow(DocumentsContract.Document.COLUMN_LAST_MODIFIED)

                while (cursor.moveToNext()) {
                    val docId = cursor.getString(idCol)
                    val name = cursor.getString(nameCol).orEmpty()
                    val mime = cursor.getString(mimeCol).orEmpty()
                    if (mime == DocumentsContract.Document.MIME_TYPE_DIR) {
                        traverse(treeUri, docId, out, existingIds, depth + 1)
                        continue
                    }
                    val ext = name.substringAfterLast('.', "").lowercase()
                    if (ext !in SUPPORTED_EXT && !mime.startsWith("audio/", ignoreCase = true)) continue

                    val docUri = DocumentsContract.buildDocumentUriUsingTree(treeUri, docId)
                    val syntheticId = 9_000_000_000L + abs(docUri.toString().hashCode().toLong())
                    if (syntheticId in existingIds) continue

                    val sizeBytes = cursor.getLong(sizeCol)
                    val lastModSec = cursor.getLong(modCol) / 1000L
                    val meta = extractLightMeta(docUri, name)

                    out.add(
                        Track(
                            id = syntheticId,
                            contentUri = docUri,
                            title = meta.title,
                            artist = meta.artist,
                            album = meta.album,
                            albumId = syntheticId / 10,
                            albumArtUri = null,
                            genre = meta.genre,
                            folderPath = treeUri.toString(),
                            folderName = parentDocId.substringAfterLast('/').ifBlank { "SAF Folder" },
                            filePath = name,
                            durationMs = meta.durationMs,
                            dateAddedSec = lastModSec,
                            year = meta.year,
                            sizeBytes = sizeBytes,
                            mimeType = mime.ifBlank { "audio/$ext" },
                            bitrateKbps = meta.bitrateKbps,
                            sampleRateHz = meta.sampleRateHz,
                            bitDepth = if (ext in setOf("flac", "wav", "alac")) 24 else 16
                        )
                    )
                }
            }
        }
    }

    private data class LightMeta(
        val title: String,
        val artist: String,
        val album: String,
        val genre: String,
        val durationMs: Long,
        val year: Int,
        val bitrateKbps: Int,
        val sampleRateHz: Int
    )

    private fun extractLightMeta(uri: Uri, fallbackName: String): LightMeta {
        val retriever = MediaMetadataRetriever()
        return try {
            retriever.setDataSource(context, uri)
            val title = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_TITLE)
                ?.takeIf { it.isNotBlank() } ?: fallbackName.substringBeforeLast('.')
            val artist = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ARTIST)
                ?.takeIf { it.isNotBlank() } ?: "Unknown Artist"
            val album = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ALBUM)
                ?.takeIf { it.isNotBlank() } ?: "SAF Library"
            val genre = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_GENRE)
                ?.takeIf { it.isNotBlank() } ?: "Unknown Genre"
            val dur = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)
                ?.toLongOrNull() ?: 0L
            val yr = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_YEAR)
                ?.toIntOrNull() ?: 0
            val br = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_BITRATE)
                ?.toIntOrNull()?.div(1000) ?: 0
            val sr = if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.S) {
                retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_SAMPLERATE)?.toIntOrNull() ?: 0
            } else 0
            LightMeta(title, artist, album, genre, dur, yr, br, sr)
        } catch (_: Exception) {
            LightMeta(fallbackName.substringBeforeLast('.'), "Unknown Artist", "SAF Library", "Unknown Genre", 0L, 0, 0, 0)
        } finally {
            runCatching { retriever.release() }
        }
    }

    companion object {
        private val SUPPORTED_EXT = setOf("mp3", "flac", "wav", "aac", "m4a", "ogg", "opus", "alac")
    }
}
