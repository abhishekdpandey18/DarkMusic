package com.example.data.backup

import android.content.Context
import android.net.Uri
import com.example.data.local.CustomEqPresetEntity
import com.example.data.local.DarkPlayerDao
import com.example.data.local.EqAutoRuleEntity
import com.example.data.local.FavoriteEntity
import com.example.data.local.HiddenFolderEntity
import com.example.data.local.PlaylistEntity
import com.example.data.local.PlaylistTrackEntity
import com.example.data.local.PreferencesRepository
import com.example.data.local.SafFolderEntity
import com.example.data.local.SkinSlotEntity
import com.example.data.local.TrackStatsEntity
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

class BackupRestoreManager(
    private val context: Context,
    private val dao: DarkPlayerDao,
    private val preferencesRepository: PreferencesRepository
) {
    suspend fun exportToUri(uri: Uri): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val root = JSONObject().apply {
                put("version", 2)
                put("exportedAt", System.currentTimeMillis())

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
                    })
                }
                put("safFolders", safArray)

                val presetArray = JSONArray()
                dao.getAllCustomEqPresets().forEach { eq ->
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

                put("preferences", preferencesRepository.exportToJson())
            }

            context.contentResolver.openOutputStream(uri)?.use { out ->
                out.write(root.toString(2).toByteArray(Charsets.UTF_8))
            } ?: error("Unable to open backup destination.")

            "Exported full backup (library, ${dao.getAllCustomEqPresets().size} EQ presets & skin settings)."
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
                    dao.insertSafFolder(SafFolderEntity(o.getString("treeUri"), o.optString("displayName", "Custom Folder")))
                }
            }

            root.optJSONArray("eqPresets")?.let { arr ->
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    dao.insertCustomEqPreset(
                        CustomEqPresetEntity(
                            name = o.getString("name"),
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
                    restoredPresets++
                }
            }

            root.optJSONArray("eqAutoRules")?.let { arr ->
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    dao.insertEqAutoRule(
                        EqAutoRuleEntity(
                            ruleType = o.getString("ruleType"),
                            matchKey = o.getString("matchKey"),
                            presetId = o.getLong("presetId")
                        )
                    )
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

            root.optJSONObject("preferences")?.let { prefObj ->
                preferencesRepository.importFromJson(prefObj)
            }

            "Restored $restoredPlaylists playlists, $restoredFavs favorites, $restoredPresets EQ presets & skin settings."
        }
    }
}
