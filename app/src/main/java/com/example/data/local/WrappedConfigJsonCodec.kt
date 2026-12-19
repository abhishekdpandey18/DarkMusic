package com.example.data.local

import com.example.domain.model.PlayCountThreshold
import com.example.domain.model.SpeedTimeMode
import com.example.domain.model.WrappedBackdropSource
import com.example.domain.model.WrappedConfig
import com.example.domain.model.WrappedExportFormat
import com.example.domain.model.WrappedExportRatio
import com.example.domain.model.WrappedFontStyle
import com.example.domain.model.WrappedSlideType
import com.example.domain.model.WrappedThemeOption
import org.json.JSONArray
import org.json.JSONObject

object WrappedConfigJsonCodec {

    fun encode(c: WrappedConfig): JSONObject = JSONObject().apply {
        put("trackingEnabled", c.trackingEnabled)
        put("incognitoActive", c.incognitoActive)
        put("playThreshold", c.playThreshold.name)
        put("speedTimeMode", c.speedTimeMode.name)
        put("includeHiddenFolders", c.includeHiddenFolders)
        put("includeShortClips", c.includeShortClips)
        put("excludedArtists", JSONArray(c.excludedArtists.toList()))
        put("excludedFolders", JSONArray(c.excludedFolders.toList()))
        put("theme", c.theme.name)
        put("backdropSource", c.backdropSource.name)
        put("slideOrder", c.slideOrder.joinToString(",") { it.name })
        put("hiddenSlides", c.hiddenSlides.joinToString(",") { it.name })
        put("autoAdvanceSec", c.autoAdvanceSec)
        put("enableParticles", c.enableParticles)
        put("fontStyle", c.fontStyle.name)
        put("privacyBlurCounts", c.privacyBlurCounts)
        put("privacyMaskPaths", c.privacyMaskPaths)
        put("privacyInitialsOnly", c.privacyInitialsOnly)
        put("exportRatio", c.exportRatio.name)
        put("exportFormat", c.exportFormat.name)
        put("exportWatermark", c.exportWatermark)
        put("exportCornerRadiusDp", c.exportCornerRadiusDp.toDouble())
    }

    fun decode(raw: String?): WrappedConfig {
        if (raw.isNullOrBlank()) return WrappedConfig()
        val o = runCatching { JSONObject(raw) }.getOrNull() ?: return WrappedConfig()
        return decode(o)
    }

    fun decode(o: JSONObject): WrappedConfig {
        val exclArtists = mutableSetOf<String>()
        o.optJSONArray("excludedArtists")?.let { arr ->
            for (i in 0 until arr.length()) arr.optString(i).takeIf { it.isNotBlank() }?.let(exclArtists::add)
        }
        val exclFolders = mutableSetOf<String>()
        o.optJSONArray("excludedFolders")?.let { arr ->
            for (i in 0 until arr.length()) arr.optString(i).takeIf { it.isNotBlank() }?.let(exclFolders::add)
        }
        val hiddenSlides = o.optString("hiddenSlides")
            .split(",")
            .mapNotNull { t -> WrappedSlideType.entries.firstOrNull { it.name == t.trim() } }
            .toSet()

        return WrappedConfig(
            trackingEnabled = o.optBoolean("trackingEnabled", true),
            incognitoActive = o.optBoolean("incognitoActive", false),
            playThreshold = enumOrDefault(o.optString("playThreshold"), PlayCountThreshold.SEC_30),
            speedTimeMode = enumOrDefault(o.optString("speedTimeMode"), SpeedTimeMode.WALL_CLOCK),
            includeHiddenFolders = o.optBoolean("includeHiddenFolders", false),
            includeShortClips = o.optBoolean("includeShortClips", false),
            excludedArtists = exclArtists,
            excludedFolders = exclFolders,
            theme = enumOrDefault(o.optString("theme"), WrappedThemeOption.INHERIT_APP),
            backdropSource = enumOrDefault(o.optString("backdropSource"), WrappedBackdropSource.APP_THEME),
            slideOrder = WrappedSlideType.parseOrder(o.optString("slideOrder")),
            hiddenSlides = hiddenSlides,
            autoAdvanceSec = o.optInt("autoAdvanceSec", 6).let { if (it in listOf(0, 4, 6, 8)) it else 6 },
            enableParticles = o.optBoolean("enableParticles", true),
            fontStyle = enumOrDefault(o.optString("fontStyle"), WrappedFontStyle.MODERN),
            privacyBlurCounts = o.optBoolean("privacyBlurCounts", false),
            privacyMaskPaths = o.optBoolean("privacyMaskPaths", true),
            privacyInitialsOnly = o.optBoolean("privacyInitialsOnly", false),
            exportRatio = enumOrDefault(o.optString("exportRatio"), WrappedExportRatio.STORY_9_16),
            exportFormat = enumOrDefault(o.optString("exportFormat"), WrappedExportFormat.PNG),
            exportWatermark = o.optBoolean("exportWatermark", true),
            exportCornerRadiusDp = o.optDouble("exportCornerRadiusDp", 28.0).toFloat().coerceIn(0f, 48f)
        )
    }

    private inline fun <reified T : Enum<T>> enumOrDefault(name: String?, fallback: T): T =
        enumValues<T>().firstOrNull { it.name == name } ?: fallback
}
