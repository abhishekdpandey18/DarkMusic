package com.example.ui.util

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.drawable.BitmapDrawable
import android.media.RingtoneManager
import android.net.Uri
import android.provider.Settings
import android.util.LruCache
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import androidx.palette.graphics.Palette
import coil.imageLoader
import coil.request.ImageRequest
import coil.request.SuccessResult
import com.example.domain.model.Track
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.Locale

fun formatDuration(ms: Long): String {
    val totalSeconds = (ms / 1000L).coerceAtLeast(0L)
    val hours = totalSeconds / 3600L
    val minutes = (totalSeconds % 3600L) / 60L
    val seconds = totalSeconds % 60L
    return if (hours > 0) {
        String.format(Locale.US, "%d:%02d:%02d", hours, minutes, seconds)
    } else {
        String.format(Locale.US, "%d:%02d", minutes, seconds)
    }
}

fun formatFileSize(bytes: Long): String {
    if (bytes <= 0L) return "Unknown"
    val mb = bytes / (1024.0 * 1024.0)
    return if (mb >= 1.0) String.format(Locale.US, "%.2f MB", mb)
    else String.format(Locale.US, "%.0f KB", bytes / 1024.0)
}

fun formatSampleRate(hz: Int): String {
    if (hz <= 0) return "—"
    return String.format(Locale.US, "%.1f kHz", hz / 1000.0)
}

@Immutable
data class AlbumPaletteColors(
    val dominant: Color,
    val vibrant: Color,
    val darkMuted: Color
)

object AlbumPaletteCache {
    @Volatile
    private var maxEntries: Int = 32
    private var cache: LruCache<String, AlbumPaletteColors> = LruCache(maxEntries)

    @Synchronized
    fun setMaxEntries(limit: Int) {
        val safe = limit.coerceIn(8, 128)
        if (safe != maxEntries) {
            maxEntries = safe
            cache.resize(safe)
        }
    }

    @Synchronized
    fun get(key: String): AlbumPaletteColors? = cache.get(key)

    @Synchronized
    fun put(key: String, value: AlbumPaletteColors) {
        cache.put(key, value)
    }

    @Synchronized
    fun clear() {
        cache.evictAll()
    }

    @Synchronized
    fun size(): Int = cache.size()

    @Synchronized
    fun maxSize(): Int = maxEntries
}

suspend fun extractAlbumPalette(context: Context, artUri: Uri?): AlbumPaletteColors? {
    if (artUri == null) return null
    val key = artUri.toString()
    AlbumPaletteCache.get(key)?.let { return it }
    return withContext(Dispatchers.IO) {
        try {
            // Reuse the app-level singleton Coil ImageLoader instead of allocating a new one per song
            val request = ImageRequest.Builder(context)
                .data(artUri)
                .size(96, 96)
                .bitmapConfig(Bitmap.Config.RGB_565)
                .allowHardware(false)
                .build()
            val result = context.imageLoader.execute(request)
            val bitmap: Bitmap = (result as? SuccessResult)?.drawable
                ?.let { (it as? BitmapDrawable)?.bitmap }
                ?: return@withContext null
            val palette = Palette.from(bitmap).maximumColorCount(8).generate()
            val dominant = Color(palette.getDominantColor(0xFF1E2B48.toInt()))
            val vibrant = Color(palette.getVibrantColor(palette.getMutedColor(0xFF2E7DFF.toInt())))
            val darkMuted = Color(palette.getDarkMutedColor(0xFF121214.toInt()))
            AlbumPaletteColors(dominant = dominant, vibrant = vibrant, darkMuted = darkMuted)
                .also { AlbumPaletteCache.put(key, it) }
        } catch (_: Throwable) {
            null
        }
    }
}

fun shareAudioTrack(context: Context, track: Track) {
    runCatching {
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = track.mimeType.ifBlank { "audio/*" }
            putExtra(Intent.EXTRA_STREAM, track.contentUri)
            putExtra(Intent.EXTRA_SUBJECT, "${track.title} — ${track.artist}")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(shareIntent, "Share audio"))
    }
}

fun setTrackAsRingtone(context: Context, track: Track): String {
    return if (Settings.System.canWrite(context)) {
        runCatching {
            RingtoneManager.setActualDefaultRingtoneUri(
                context,
                RingtoneManager.TYPE_RINGTONE,
                track.contentUri
            )
            "\"${track.title}\" set as ringtone."
        }.getOrElse {
            "Could not set ringtone on this device."
        }
    } else {
        val intent = Intent(Settings.ACTION_MANAGE_WRITE_SETTINGS).apply {
            data = Uri.parse("package:${context.packageName}")
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { context.startActivity(intent) }
        "Allow \"Modify system settings\" to set ringtone."
    }
}
