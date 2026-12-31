package com.example.data.backup

import android.content.Context
import android.net.Uri
import com.example.data.local.CueTrackEntity
import com.example.data.local.CustomEqPresetEntity
import com.example.data.local.DarkPlayerDao
import com.example.data.local.EqAutoRuleEntity
import com.example.data.local.FavoriteEntity
import com.example.data.local.FocusSessionEntity
import com.example.data.local.HiddenFolderEntity
import com.example.data.local.MusicAlarmEntity
import com.example.data.local.PlaySessionEntity
import com.example.data.local.PlaylistEntity
import com.example.data.local.PlaylistTrackEntity
import com.example.data.local.PreferencesRepository
import com.example.data.local.SafFolderEntity
import com.example.data.local.SearchHistoryEntity
import com.example.data.local.SkinSlotEntity
import com.example.data.local.TrackBookmarkEntity
import com.example.data.local.TrackOverrideEntity
import com.example.data.local.TrackRatingEntity
import com.example.data.local.TrackStatsEntity
import com.example.data.local.TrashBinEntity
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

class BackupRestoreManager(
    private val context: Context,
    private val dao: DarkPlayerDao,
    private val preferencesRepository: PreferencesRepository
) {
    companion object {
        const val BACKUP_VERSION = 4
        const val TYPE_FULL = "full"
        const val TYPE_SETTINGS_ONLY = "settings_only"
    }

    suspend fun exportToUri(uri: Uri, settingsOnly: Boolean = false): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val root = buildBackupJson(settingsOnly)
            context.contentResolver.openOutputStream(uri)?.use { out ->
                out.write(root.toString(2).toByteArray(Charsets.UTF_8))
            } ?: error("Unable to open backup destination.")

            if (settingsOnly) {
                val presets = root.optJSONArray("eqPresets")?.length() ?: 0
                val skins = root.optJSONArray("skinSlots")?.length() ?: 0
                "Exported all settings ($presets EQ presets, $skins skin slots, all customization)."
            } else {
                val playlists = root.optJSONArray("playlists")?.length() ?: 0
                val presets = root.optJSONArray("eqPresets")?.length() ?: 0
                val sessions = root.optJSONArray("playSessions")?.length() ?: 0
                "Exported full backup ($playlists playlists, $presets EQ presets, $sessions sessions & all settings)."
            }
        }
    }

    suspend fun createShareableBackupFile(settingsOnly: Boolean = false): Result<File> = withContext(Dispatchers.IO) {
        runCatching {
            val dir = File(context.cacheDir, "backups").apply {
                if (!exists()) mkdirs()
                // Prune older temp share files so cache stays tidy.
                listFiles()?.filter { it.name.endsWith(".json") }?.forEach { it.delete() }
            }
            val stamp = SimpleDateFormat("yyyyMMdd_HHmm", Locale.US).format(Date())
            val prefix = if (settingsOnly) "dark_player_settings" else "dark_player_full_backup"
            val file = File(dir, "${prefix}_${stamp}.json")
            val root = buildBackupJson(settingsOnly)
            file.writeText(root.toString(2), Charsets.UTF_8)
            file
        }
    }

    private suspend fun buildBackupJson(settingsOnly: Boolean): JSONObject = JSONObject().apply {
        put("app", "DARK-PLAYER")
        put("version", BACKUP_VERSION)
        put("backupType", if (settingsOnly) TYPE_SETTINGS_ONLY else TYPE_FULL)
        put("exportedAt", System.currentTimeMillis())

        // Always included: all EQ presets, auto-EQ rules, skin slots & complete preferences
        val eqPresets = dao.getAllCustomEqPresets()
        val presetNameById = eqPresets.associate { it.id to it.name }
        val presetArray = JSONArray()
        eqPresets.forEach { eq ->
            presetArray.put(JSONObject().apply {
                put("name", eq.name)
                put("mode", eq.mode)
                put("bands10Csv", eq.bands10Csv)
                put("bands31Csv", eq.bands31Csv)
                put("parametricJson", eq.parametricJson)
                put("preampDb", eq.preampDb.toDouble())
                put("bassDb", eq.bassDb.toDouble())
                put("trebleDb", eq.trebleDb.toDouble())
                put("stereoWidth", eq.stereoWidth.toDouble())
                put("balance", eq.balance.toDouble())
                put("monoDownmix", eq.monoDownmix)
            })
        }
        put("eqPresets", presetArray)

        val rulesArray = JSONArray()
        dao.getAllEqAutoRules().forEach { r ->
            rulesArray.put(JSONObject().apply {
                put("ruleType", r.ruleType)
                put("matchKey", r.matchKey)
                put("presetId", r.presetId)
                presetNameById[r.presetId]?.let { put("presetName", it) }
            })
        }
        put("eqAutoRules", rulesArray)

        val slotsArray = JSONArray()
        dao.observeSkinSlots().first().forEach { sl ->
            slotsArray.put(JSONObject().apply {
                put("slot", sl.slot)
                put("name", sl.name)
                put("jsonPayload", sl.jsonPayload)
                put("updatedAt", sl.updatedAt)
            })
        }
        put("skinSlots", slotsArray)

        // Complete preferences (theme, colors, icons, layout, horizontal/landscape, lyrics, banner,
        // volume boost, DSP, gestures, headset clicks, smart rules, wrapped, and all 100 Pro options)
        put("preferences", preferencesRepository.exportToJson())

        if (!settingsOnly) {
            val favArray = JSONArray()
            dao.getAllFavorites().forEach { fav ->
                favArray.put(JSONObject().apply {
                    put("trackId", fav.trackId)
                    put("addedAt", fav.addedAt)
                })
            }
            put("favorites", favArray)

            val playlistTracksById = dao.getAllPlaylistTracks().groupBy { it.playlistId }
            val plArray = JSONArray()
            dao.getAllPlaylists().forEach { pl ->
                val tracksJson = JSONArray()
                playlistTracksById[pl.id].orEmpty().sortedBy { it.position }.forEach { pt ->
                    tracksJson.put(pt.trackId)
                }
                plArray.put(JSONObject().apply {
                    put("name", pl.name)
                    put("createdAt", pl.createdAt)
                    put("trackIds", tracksJson)
                })
            }
            put("playlists", plArray)

            val statsArray = JSONArray()
            dao.getAllTrackStats().forEach { s ->
                statsArray.put(JSONObject().apply {
                    put("trackId", s.trackId)
                    put("playCount", s.playCount)
                    put("lastPlayedAt", s.lastPlayedAt)
                })
            }
            put("stats", statsArray)

            val hiddenArray = JSONArray()
            dao.getAllHiddenFolders().forEach { hiddenArray.put(it) }
            put("hiddenFolders", hiddenArray)

            val safArray = JSONArray()
            dao.getAllSafFolders().forEach { sf ->
                safArray.put(JSONObject().apply {
                    put("treeUri", sf.treeUri)
                    put("displayName", sf.displayName)
                    put("addedAt", sf.addedAt)
                })
            }
            put("safFolders", safArray)

            val searchArray = JSONArray()
            dao.getAllSearchHistory().forEach { sh ->
                searchArray.put(JSONObject().apply {
                    put("query", sh.query)
                    put("searchedAt", sh.searchedAt)
                })
            }
            put("searchHistory", searchArray)

            val overridesArray = JSONArray()
            dao.getAllTrackOverrides().forEach { ov ->
                overridesArray.put(JSONObject().apply {
                    put("trackId", ov.trackId)
                    ov.title?.let { put("title", it) }
                    ov.artist?.let { put("artist", it) }
                    ov.album?.let { put("album", it) }
                    ov.genre?.let { put("genre", it) }
                })
            }
            put("trackOverrides", overridesArray)

            val cueArray = JSONArray()
            dao.getAllCueTracks().forEach { c ->
                cueArray.put(JSONObject().apply {
                    put("cueFilePath", c.cueFilePath)
                    put("audioFilePath", c.audioFilePath)
                    put("trackNumber", c.trackNumber)
                    put("title", c.title)
                    put("artist", c.artist)
                    put("album", c.album)
                    put("startMs", c.startMs)
                    put("endMs", c.endMs)
                })
            }
            put("cueTracks", cueArray)

            val bookmarksArray = JSONArray()
            dao.getAllBookmarks().forEach { bm ->
                bookmarksArray.put(JSONObject().apply {
                    put("trackId", bm.trackId)
                    put("positionMs", bm.positionMs)
                    put("note", bm.note)
                    put("createdAt", bm.createdAt)
                })
            }
            put("trackBookmarks", bookmarksArray)

            val ratingsArray = JSONArray()
            dao.getAllRatings().forEach { rt ->
                ratingsArray.put(JSONObject().apply {
                    put("trackId", rt.trackId)
                    put("halfStars", rt.halfStars)
                    put("updatedAt", rt.updatedAt)
                })
            }
            put("trackRatings", ratingsArray)

            val trashArray = JSONArray()
            dao.getAllTrashBin().forEach { tr ->
                trashArray.put(JSONObject().apply {
                    put("trackId", tr.trackId)
                    put("title", tr.title)
                    put("artist", tr.artist)
                    put("filePath", tr.filePath)
                    put("deletedAt", tr.deletedAt)
                })
            }
            put("trashBin", trashArray)

            val focusArray = JSONArray()
            dao.getAllFocusSessions().forEach { fs ->
                focusArray.put(JSONObject().apply {
                    put("workMin", fs.workMin)
                    put("breakMin", fs.breakMin)
                    put("completedAt", fs.completedAt)
                })
            }
            put("focusSessions", focusArray)

            val alarmsArray = JSONArray()
            dao.getAllMusicAlarms().forEach { al ->
                alarmsArray.put(JSONObject().apply {
                    put("hour", al.hour)
                    put("minute", al.minute)
                    put("enabled", al.enabled)
                    put("label", al.label)
                    put("trackId", al.trackId)
                })
            }
            put("musicAlarms", alarmsArray)

            val playSessions = dao.getAllPlaySessions()
            val sessionsArray = JSONArray()
            playSessions.forEach { ps ->
                sessionsArray.put(JSONObject().apply {
                    put("trackId", ps.trackId)
                    put("trackUri", ps.trackUri)
                    put("title", ps.title)
                    put("artist", ps.artist)
                    put("album", ps.album)
                    put("genre", ps.genre)
                    put("format", ps.format)
                    put("bitrateKbps", ps.bitrateKbps)
                    put("folderPath", ps.folderPath)
                    if (!ps.artworkUri.isNullOrBlank()) put("artworkUri", ps.artworkUri)
                    put("startedAtEpochMs", ps.startedAtEpochMs)
                    put("listenedMs", ps.listenedMs)
                    put("trackDurationMs", ps.trackDurationMs)
                    put("playbackSpeed", ps.playbackSpeed.toDouble())
                    put("completedCount", ps.completedCount)
                    put("seekCount", ps.seekCount)
                    put("skipCount", ps.skipCount)
                    put("outputRoute", ps.outputRoute)
                })
            }
            put("playSessions", sessionsArray)
        }
    }

    suspend fun importFromUri(uri: Uri): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val jsonText = context.contentResolver.openInputStream(uri)?.use { input ->
                input.bufferedReader(Charsets.UTF_8).readText()
            } ?: error("Unable to read backup file.")

            val root = JSONObject(jsonText)
            var restoredFavs = 0
            var restoredPlaylists = 0
            var restoredPresets = 0
            var restoredSessions = 0
            var restoredPrefs = false
            val importedPresetIdByName = mutableMapOf<String, Long>()

            root.optJSONArray("favorites")?.let { favArray ->
                for (i in 0 until favArray.length()) {
                    val obj = favArray.getJSONObject(i)
                    dao.insertFavorite(
                        FavoriteEntity(
                            trackId = obj.getLong("trackId"),
                            addedAt = obj.optLong("addedAt", System.currentTimeMillis())
                        )
                    )
                    restoredFavs++
                }
            }

            root.optJSONArray("playlists")?.let { plArray ->
                for (i in 0 until plArray.length()) {
                    val obj = plArray.getJSONObject(i)
                    val newId = dao.insertPlaylist(
                        PlaylistEntity(
                            name = obj.getString("name"),
                            createdAt = obj.optLong("createdAt", System.currentTimeMillis())
                        )
                    )
                    obj.optJSONArray("trackIds")?.let { ids ->
                        for (j in 0 until ids.length()) {
                            dao.insertPlaylistTrack(
                                PlaylistTrackEntity(
                                    playlistId = newId,
                                    trackId = ids.getLong(j),
                                    position = j
                                )
                            )
                        }
                    }
                    restoredPlaylists++
                }
            }

            root.optJSONArray("stats")?.let { statsArray ->
                for (i in 0 until statsArray.length()) {
                    val obj = statsArray.getJSONObject(i)
                    dao.upsertTrackStats(
                        TrackStatsEntity(
                            trackId = obj.getLong("trackId"),
                            playCount = obj.optInt("playCount", 0),
                            lastPlayedAt = obj.optLong("lastPlayedAt", 0L)
                        )
                    )
                }
            }

            root.optJSONArray("hiddenFolders")?.let { hiddenArray ->
                for (i in 0 until hiddenArray.length()) {
                    val path = hiddenArray.optString(i)
                    if (path.isNotBlank()) dao.insertHiddenFolder(HiddenFolderEntity(path))
                }
            }

            root.optJSONArray("safFolders")?.let { arr ->
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    dao.insertSafFolder(
                        SafFolderEntity(
                            treeUri = o.getString("treeUri"),
                            displayName = o.optString("displayName", "Custom Folder"),
                            addedAt = o.optLong("addedAt", System.currentTimeMillis())
                        )
                    )
                }
            }

            root.optJSONArray("eqPresets")?.let { arr ->
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    val name = o.getString("name")
                    val insertedId = dao.insertCustomEqPreset(
                        CustomEqPresetEntity(
                            name = name,
                            mode = o.optString("mode", "GRAPHIC_10"),
                            bands10Csv = o.optString("bands10Csv", ""),
                            bands31Csv = o.optString("bands31Csv", ""),
                            parametricJson = o.optString("parametricJson", ""),
                            preampDb = o.optDouble("preampDb", 0.0).toFloat(),
                            bassDb = o.optDouble("bassDb", 0.0).toFloat(),
                            trebleDb = o.optDouble("trebleDb", 0.0).toFloat(),
                            stereoWidth = o.optDouble("stereoWidth", 0.0).toFloat(),
                            balance = o.optDouble("balance", 0.0).toFloat(),
                            monoDownmix = o.optBoolean("monoDownmix", false)
                        )
                    )
                    importedPresetIdByName[name] = insertedId
                    restoredPresets++
                }
            }

            root.optJSONArray("eqAutoRules")?.let { arr ->
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    val presetName = o.optString("presetName").takeIf { it.isNotBlank() }
                    val resolvedId = (presetName?.let { importedPresetIdByName[it] }) ?: o.optLong("presetId", 0L)
                    if (resolvedId > 0L) {
                        dao.insertEqAutoRule(
                            EqAutoRuleEntity(
                                ruleType = o.getString("ruleType"),
                                matchKey = o.getString("matchKey"),
                                presetId = resolvedId
                            )
                        )
                    }
                }
            }

            root.optJSONArray("skinSlots")?.let { arr ->
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    dao.upsertSkinSlot(
                        SkinSlotEntity(
                            slot = o.getInt("slot").coerceIn(1, 3),
                            name = o.optString("name", "Skin Slot"),
                            jsonPayload = o.optString("jsonPayload", "{}"),
                            updatedAt = o.optLong("updatedAt", System.currentTimeMillis())
                        )
                    )
                }
            }

            root.optJSONArray("searchHistory")?.let { arr ->
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    val q = o.optString("query")
                    if (q.isNotBlank()) {
                        dao.insertSearchHistory(SearchHistoryEntity(q, o.optLong("searchedAt", System.currentTimeMillis())))
                    }
                }
            }

            root.optJSONArray("trackOverrides")?.let { arr ->
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    dao.upsertTrackOverride(
                        TrackOverrideEntity(
                            trackId = o.getLong("trackId"),
                            title = o.optString("title").takeIf { o.has("title") && it.isNotBlank() },
                            artist = o.optString("artist").takeIf { o.has("artist") && it.isNotBlank() },
                            album = o.optString("album").takeIf { o.has("album") && it.isNotBlank() },
                            genre = o.optString("genre").takeIf { o.has("genre") && it.isNotBlank() }
                        )
                    )
                }
            }

            root.optJSONArray("cueTracks")?.let { arr ->
                val batch = ArrayList<CueTrackEntity>(arr.length())
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    batch.add(
                        CueTrackEntity(
                            cueFilePath = o.optString("cueFilePath"),
                            audioFilePath = o.optString("audioFilePath"),
                            trackNumber = o.optInt("trackNumber", 1),
                            title = o.optString("title", "Track"),
                            artist = o.optString("artist", "Unknown Artist"),
                            album = o.optString("album", "Unknown Album"),
                            startMs = o.optLong("startMs", 0L),
                            endMs = o.optLong("endMs", 0L)
                        )
                    )
                }
                if (batch.isNotEmpty()) dao.insertCueTracks(batch)
            }

            root.optJSONArray("trackBookmarks")?.let { arr ->
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    dao.insertBookmark(
                        TrackBookmarkEntity(
                            trackId = o.getLong("trackId"),
                            positionMs = o.optLong("positionMs", 0L),
                            note = o.optString("note", ""),
                            createdAt = o.optLong("createdAt", System.currentTimeMillis())
                        )
                    )
                }
            }

            root.optJSONArray("trackRatings")?.let { arr ->
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    dao.upsertRating(
                        TrackRatingEntity(
                            trackId = o.getLong("trackId"),
                            halfStars = o.optInt("halfStars", 0).coerceIn(1, 10),
                            updatedAt = o.optLong("updatedAt", System.currentTimeMillis())
                        )
                    )
                }
            }

            root.optJSONArray("trashBin")?.let { arr ->
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    dao.insertTrashEntry(
                        TrashBinEntity(
                            trackId = o.getLong("trackId"),
                            title = o.optString("title", ""),
                            artist = o.optString("artist", ""),
                            filePath = o.optString("filePath", ""),
                            deletedAt = o.optLong("deletedAt", System.currentTimeMillis())
                        )
                    )
                }
            }

            root.optJSONArray("focusSessions")?.let { arr ->
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    dao.insertFocusSession(
                        FocusSessionEntity(
                            workMin = o.optInt("workMin", 25),
                            breakMin = o.optInt("breakMin", 5),
                            completedAt = o.optLong("completedAt", System.currentTimeMillis())
                        )
                    )
                }
            }

            root.optJSONArray("musicAlarms")?.let { arr ->
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    dao.upsertMusicAlarm(
                        MusicAlarmEntity(
                            hour = o.optInt("hour", 7).coerceIn(0, 23),
                            minute = o.optInt("minute", 0).coerceIn(0, 59),
                            enabled = o.optBoolean("enabled", true),
                            label = o.optString("label", "Morning Music"),
                            trackId = o.optLong("trackId", 0L)
                        )
                    )
                }
            }

            root.optJSONArray("playSessions")?.let { arr ->
                val batch = ArrayList<PlaySessionEntity>(arr.length())
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    val trackUri = o.optString("trackUri")
                    val listened = o.optLong("listenedMs", 0L)
                    if (trackUri.isBlank() || listened <= 0L) continue
                    batch.add(
                        PlaySessionEntity(
                            trackId = o.optLong("trackId", 0L),
                            trackUri = trackUri,
                            title = o.optString("title", "Unknown"),
                            artist = o.optString("artist", "Unknown Artist"),
                            album = o.optString("album", "Unknown Album"),
                            genre = o.optString("genre", "Unknown"),
                            format = o.optString("format", "AUDIO"),
                            bitrateKbps = o.optInt("bitrateKbps", 0),
                            folderPath = o.optString("folderPath", ""),
                            artworkUri = o.optString("artworkUri").takeIf { it.isNotBlank() },
                            startedAtEpochMs = o.optLong("startedAtEpochMs", System.currentTimeMillis()),
                            listenedMs = listened,
                            trackDurationMs = o.optLong("trackDurationMs", 0L),
                            playbackSpeed = o.optDouble("playbackSpeed", 1.0).toFloat().coerceIn(0.5f, 2.0f),
                            completedCount = o.optInt("completedCount", 0),
                            seekCount = o.optInt("seekCount", 0),
                            skipCount = o.optInt("skipCount", 0),
                            outputRoute = o.optString("outputRoute", "Speaker")
                        )
                    )
                }
                if (batch.isNotEmpty()) {
                    dao.insertPlaySessions(batch)
                    restoredSessions = batch.size
                }
            }

            val prefObj = root.optJSONObject("preferences")
                ?: root.takeIf { it.has("themeMode") || it.has("dsp") || it.has("skin") || it.has("studio") }
            if (prefObj != null) {
                preferencesRepository.importFromJson(prefObj)
                restoredPrefs = true
            }

            val isSettingsOnly = root.optString("backupType") == TYPE_SETTINGS_ONLY ||
                (restoredPlaylists == 0 && restoredFavs == 0 && restoredSessions == 0 && restoredPrefs)

            if (isSettingsOnly) {
                val extras = if (restoredPresets > 0) " & $restoredPresets EQ presets" else ""
                "Restored all app settings$extras."
            } else {
                val sessionSuffix = if (restoredSessions > 0) ", $restoredSessions sessions" else ""
                "Restored $restoredPlaylists playlists, $restoredFavs favorites, $restoredPresets EQ presets$sessionSuffix & all settings."
            }
        }
    }
}
