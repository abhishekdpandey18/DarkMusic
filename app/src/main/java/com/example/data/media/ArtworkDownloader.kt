package com.example.data.media

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import com.example.data.local.DarkPlayerDao
import com.example.data.local.FetchedArtworkEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

data class DownloadedArtworkResult(
    val localPath: String,
    val sourceApi: String
)

/**
 * Opt-in album art fetcher backed by public iTunes Search API and MusicBrainz / Cover Art Archive.
 * Zero API keys required. Strictly respects the Wi-Fi-only preference and caches locally in filesDir.
 */
object ArtworkDownloader {

    private const val ART_DIR = "fetched_art"
    private const val USER_AGENT = "DARK-PLAYER/1.0 (https://example.com)"

    fun isNetworkAllowed(context: Context, wifiOnly: Boolean): Boolean {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
            ?: return false
        val network = cm.activeNetwork ?: return false
        val caps = cm.getNetworkCapabilities(network) ?: return false
        if (!caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)) return false
        return if (wifiOnly) {
            caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) ||
                caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET)
        } else true
    }

    suspend fun fetchMissingArtworkForAlbum(
        context: Context,
        dao: DarkPlayerDao,
        artist: String,
        album: String,
        wifiOnly: Boolean
    ): DownloadedArtworkResult? = withContext(Dispatchers.IO) {
        val cleanAlbum = album.trim()
        val cleanArtist = artist.trim()
        if (cleanAlbum.isBlank() || cleanAlbum.equals("Unknown Album", ignoreCase = true)) {
            return@withContext null
        }

        val cacheKey = "${cleanArtist.lowercase()}|${cleanAlbum.lowercase()}"
        dao.getFetchedArtwork(cacheKey)?.let { cached ->
            if (File(cached.localPath).exists()) {
                return@withContext DownloadedArtworkResult(cached.localPath, cached.sourceApi)
            }
        }

        if (!isNetworkAllowed(context, wifiOnly)) return@withContext null

        val query = listOf(cleanArtist.takeIf { !it.equals("Unknown Artist", true) }, cleanAlbum)
            .filterNotNull()
            .joinToString(" ")
        val encoded = runCatching { URLEncoder.encode(query, "UTF-8") }.getOrNull() ?: return@withContext null

        // 1) Try iTunes Search API first (fast, reliable 600x600 JPEG)
        val itunesUrl = findItunesArtworkUrl(encoded)
        if (itunesUrl != null) {
            val saved = downloadImageToCache(context, cacheKey, itunesUrl)
            if (saved != null) {
                dao.upsertFetchedArtwork(
                    FetchedArtworkEntity(
                        cacheKey = cacheKey,
                        queryTitle = "$cleanArtist - $cleanAlbum",
                        localPath = saved,
                        sourceApi = "iTunes Search"
                    )
                )
                return@withContext DownloadedArtworkResult(saved, "iTunes Search")
            }
        }

        // 2) Fallback to MusicBrainz + Cover Art Archive
        val caaUrl = findCoverArtArchiveUrl(encoded)
        if (caaUrl != null) {
            val saved = downloadImageToCache(context, cacheKey, caaUrl)
            if (saved != null) {
                dao.upsertFetchedArtwork(
                    FetchedArtworkEntity(
                        cacheKey = cacheKey,
                        queryTitle = "$cleanArtist - $cleanAlbum",
                        localPath = saved,
                        sourceApi = "Cover Art Archive"
                    )
                )
                return@withContext DownloadedArtworkResult(saved, "Cover Art Archive")
            }
        }

        null
    }

    suspend fun clearAllCachedArtwork(context: Context, dao: DarkPlayerDao) = withContext(Dispatchers.IO) {
        runCatching {
            File(context.filesDir, ART_DIR).deleteRecursively()
        }
        dao.clearFetchedArtwork()
    }

    private fun findItunesArtworkUrl(encodedQuery: String): String? = runCatching {
        val text = httpGetString("https://itunes.apple.com/search?term=$encodedQuery&entity=album&limit=1")
            ?: return@runCatching null
        val json = JSONObject(text)
        val results = json.optJSONArray("results") ?: return@runCatching null
        if (results.length() == 0) return@runCatching null
        val rawUrl = results.getJSONObject(0).optString("artworkUrl100")
        rawUrl.takeIf { it.isNotBlank() }?.replace("100x100bb", "600x600bb")
            ?.replace("100x100", "600x600")
    }.getOrNull()

    private fun findCoverArtArchiveUrl(encodedQuery: String): String? = runCatching {
        val text = httpGetString("https://musicbrainz.org/ws/2/release/?query=$encodedQuery&fmt=json&limit=1")
            ?: return@runCatching null
        val json = JSONObject(text)
        val releases = json.optJSONArray("releases") ?: return@runCatching null
        if (releases.length() == 0) return@runCatching null
        val mbid = releases.getJSONObject(0).optString("id")
        mbid.takeIf { it.isNotBlank() }?.let { "https://coverartarchive.org/release/$it/front-500" }
    }.getOrNull()

    private fun httpGetString(urlString: String): String? {
        var conn: HttpURLConnection? = null
        return runCatching {
            conn = (URL(urlString).openConnection() as HttpURLConnection).apply {
                connectTimeout = 6_000
                readTimeout = 6_000
                requestMethod = "GET"
                instanceFollowRedirects = true
                setRequestProperty("User-Agent", USER_AGENT)
                setRequestProperty("Accept", "application/json")
            }
            if (conn!!.responseCode !in 200..299) return@runCatching null
            conn!!.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
        }.getOrNull().also { conn?.disconnect() }
    }

    private fun downloadImageToCache(context: Context, cacheKey: String, imageUrl: String): String? {
        var conn: HttpURLConnection? = null
        return runCatching {
            conn = (URL(imageUrl).openConnection() as HttpURLConnection).apply {
                connectTimeout = 7_000
                readTimeout = 8_000
                requestMethod = "GET"
                instanceFollowRedirects = true
                setRequestProperty("User-Agent", USER_AGENT)
            }
            if (conn!!.responseCode !in 200..299) return@runCatching null
            val dir = File(context.filesDir, ART_DIR).apply { if (!exists()) mkdirs() }
            val safeName = "art_${cacheKey.hashCode().toUInt()}.jpg"
            val target = File(dir, safeName)
            conn!!.inputStream.use { input ->
                target.outputStream().use { output -> input.copyTo(output) }
            }
            if (target.length() < 512L) {
                target.delete()
                null
            } else target.absolutePath
        }.getOrNull().also { conn?.disconnect() }
    }
}
