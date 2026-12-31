package com.example.domain.model

import androidx.compose.runtime.Immutable
import org.json.JSONObject

/** Category tabs for the 100-option Pro Customization catalog. */
enum class ProOptionGroup(val id: String, val label: String) {
    PLAYBACK("playback", "Playback"),
    AUDIO("audio", "Audio"),
    VISUALS("visuals", "Visuals"),
    CONTROLS("controls", "Controls"),
    LIBRARY("library", "Library"),
    SEARCH("search", "Search"),
    LYRICS("lyrics", "Lyrics"),
    GESTURES("gestures", "Gestures"),
    NOTIFICATIONS("notify", "Notify"),
    SYSTEM("system", "System")
}

@Immutable
sealed interface ProOptionControl {
    data class Toggle(val defaultValue: Boolean) : ProOptionControl
    data class Slider(
        val defaultValue: Float,
        val min: Float,
        val max: Float,
        val step: Float = 1f,
        val unit: String = "",
        val decimals: Int = 0
    ) : ProOptionControl
    data class Choice(
        val defaultValue: String,
        val options: List<String>
    ) : ProOptionControl
}

@Immutable
data class ProOptionDef(
    val id: String,
    val number: Int,
    val group: ProOptionGroup,
    val title: String,
    val keywords: String,
    val control: ProOptionControl
)

/**
 * Compact persisted container holding overrides for all 100 Pro Customization options.
 * Only modified values are stored in JSON, keeping DataStore lightweight and fast.
 */
@Immutable
data class ProCustomizations(
    val toggles: Map<String, Boolean> = emptyMap(),
    val numbers: Map<String, Float> = emptyMap(),
    val choices: Map<String, String> = emptyMap()
) {
    fun getBool(id: String): Boolean {
        toggles[id]?.let { return it }
        val def = PRO_OPTIONS_BY_ID[id]?.control as? ProOptionControl.Toggle
        return def?.defaultValue ?: false
    }

    fun getFloat(id: String): Float {
        numbers[id]?.let { return it }
        val def = PRO_OPTIONS_BY_ID[id]?.control as? ProOptionControl.Slider
        return def?.defaultValue ?: 0f
    }

    fun getInt(id: String): Int = getFloat(id).toInt()

    fun getChoice(id: String): String {
        choices[id]?.let { return it }
        val def = PRO_OPTIONS_BY_ID[id]?.control as? ProOptionControl.Choice
        return def?.defaultValue ?: ""
    }

    fun withToggle(id: String, value: Boolean): ProCustomizations {
        val def = (PRO_OPTIONS_BY_ID[id]?.control as? ProOptionControl.Toggle)?.defaultValue
        val next = toggles.toMutableMap()
        if (def != null && value == def) next.remove(id) else next[id] = value
        return copy(toggles = next)
    }

    fun withNumber(id: String, value: Float): ProCustomizations {
        val slider = PRO_OPTIONS_BY_ID[id]?.control as? ProOptionControl.Slider
        val clamped = if (slider != null) value.coerceIn(slider.min, slider.max) else value
        val next = numbers.toMutableMap()
        if (slider != null && kotlin.math.abs(clamped - slider.defaultValue) < 0.001f) {
            next.remove(id)
        } else {
            next[id] = clamped
        }
        return copy(numbers = next)
    }

    fun withChoice(id: String, value: String): ProCustomizations {
        val def = (PRO_OPTIONS_BY_ID[id]?.control as? ProOptionControl.Choice)?.defaultValue
        val next = choices.toMutableMap()
        if (def != null && value == def) next.remove(id) else next[id] = value
        return copy(choices = next)
    }

    fun resetGroup(group: ProOptionGroup): ProCustomizations {
        val ids = PRO_CUSTOMIZATION_CATALOG.asSequence().filter { it.group == group }.map { it.id }.toSet()
        return copy(
            toggles = toggles.filterKeys { it !in ids },
            numbers = numbers.filterKeys { it !in ids },
            choices = choices.filterKeys { it !in ids }
        )
    }

    fun modifiedCount(group: ProOptionGroup? = null): Int {
        if (group == null) return toggles.size + numbers.size + choices.size
        val ids = PRO_CUSTOMIZATION_CATALOG.asSequence().filter { it.group == group }.map { it.id }.toSet()
        return toggles.keys.count { it in ids } + numbers.keys.count { it in ids } + choices.keys.count { it in ids }
    }

    fun toJsonObject(): JSONObject = JSONObject().apply {
        if (toggles.isNotEmpty()) put("t", JSONObject().apply { toggles.forEach { (k, v) -> put(k, v) } })
        if (numbers.isNotEmpty()) put("n", JSONObject().apply { numbers.forEach { (k, v) -> put(k, v.toDouble()) } })
        if (choices.isNotEmpty()) put("c", JSONObject().apply { choices.forEach { (k, v) -> put(k, v) } })
    }

    companion object {
        fun fromJsonObject(obj: JSONObject?): ProCustomizations {
            if (obj == null) return ProCustomizations()
            val t = obj.optJSONObject("t")?.let { o ->
                buildMap { o.keys().forEach { k -> put(k, o.optBoolean(k)) } }
            } ?: emptyMap()
            val n = obj.optJSONObject("n")?.let { o ->
                buildMap { o.keys().forEach { k -> put(k, o.optDouble(k).toFloat()) } }
            } ?: emptyMap()
            val c = obj.optJSONObject("c")?.let { o ->
                buildMap { o.keys().forEach { k -> put(k, o.optString(k)) } }
            } ?: emptyMap()
            return ProCustomizations(toggles = t, numbers = n, choices = c)
        }
    }
}

/** Exactly 100 clean, practical One UI customization options (10 groups × 10 options). */
val PRO_CUSTOMIZATION_CATALOG: List<ProOptionDef> = listOf(
    // 1. Playback (1–10)
    ProOptionDef("pb_auto_resume", 1, ProOptionGroup.PLAYBACK, "Auto-resume on launch", "playback resume start", ProOptionControl.Toggle(false)),
    ProOptionDef("pb_save_position", 2, ProOptionGroup.PLAYBACK, "Remember track position", "bookmark resume podcast", ProOptionControl.Toggle(true)),
    ProOptionDef("pb_gapless_album", 3, ProOptionGroup.PLAYBACK, "Gapless album transition", "seamless continuous", ProOptionControl.Toggle(true)),
    ProOptionDef("pb_skip_intro_sec", 4, ProOptionGroup.PLAYBACK, "Skip intro", "trim silence start", ProOptionControl.Slider(0f, 0f, 30f, 1f, "s")),
    ProOptionDef("pb_skip_outro_sec", 5, ProOptionGroup.PLAYBACK, "Skip outro", "trim silence end", ProOptionControl.Slider(0f, 0f, 30f, 1f, "s")),
    ProOptionDef("pb_play_next_top", 6, ProOptionGroup.PLAYBACK, "Insert Play Next at top", "queue order", ProOptionControl.Toggle(true)),
    ProOptionDef("pb_confirm_clear_q", 7, ProOptionGroup.PLAYBACK, "Confirm queue clear", "queue dialog safety", ProOptionControl.Toggle(true)),
    ProOptionDef("pb_stop_after_track", 8, ProOptionGroup.PLAYBACK, "Stop after current track", "single play sleep", ProOptionControl.Toggle(false)),
    ProOptionDef("pb_rewind_on_focus", 9, ProOptionGroup.PLAYBACK, "Rewind after call", "audio focus back", ProOptionControl.Slider(2f, 0f, 10f, 1f, "s")),
    ProOptionDef("pb_repeat_album_mode", 10, ProOptionGroup.PLAYBACK, "Repeat scope", "track album queue", ProOptionControl.Choice("Queue", listOf("Queue", "Album", "Folder"))),

    // 2. Audio (11–20)
    ProOptionDef("au_sub_bass_db", 11, ProOptionGroup.AUDIO, "Sub-bass boost", "low end punch eq", ProOptionControl.Slider(0f, 0f, 12f, 0.5f, " dB", 1)),
    ProOptionDef("au_vocal_clarity_db", 12, ProOptionGroup.AUDIO, "Vocal clarity", "midrange presence voice", ProOptionControl.Slider(0f, -6f, 9f, 0.5f, " dB", 1)),
    ProOptionDef("au_room_ambience", 13, ProOptionGroup.AUDIO, "Room ambience", "reverb space air", ProOptionControl.Slider(0f, 0f, 100f, 5f, "%")),
    ProOptionDef("au_swap_lr", 14, ProOptionGroup.AUDIO, "Swap left & right", "stereo channels invert", ProOptionControl.Toggle(false)),
    ProOptionDef("au_stereo_expand", 15, ProOptionGroup.AUDIO, "Stereo width", "spatial stage widen", ProOptionControl.Slider(100f, 0f, 200f, 5f, "%")),
    ProOptionDef("au_limiter_ceiling", 16, ProOptionGroup.AUDIO, "Limiter ceiling", "clip protection peak db", ProOptionControl.Slider(-1f, -6f, 0f, 0.5f, " dB", 1)),
    ProOptionDef("au_fade_bt_switch", 17, ProOptionGroup.AUDIO, "Output switch fade", "bluetooth headphone ramp", ProOptionControl.Slider(250f, 0f, 1000f, 50f, " ms")),
    ProOptionDef("au_volume_curve", 18, ProOptionGroup.AUDIO, "Volume curve", "linear logarithmic fine", ProOptionControl.Choice("Smooth", listOf("Linear", "Smooth", "Log"))),
    ProOptionDef("au_dc_offset_filter", 19, ProOptionGroup.AUDIO, "DC offset filter", "clean pop click", ProOptionControl.Toggle(true)),
    ProOptionDef("au_headroom_db", 20, ProOptionGroup.AUDIO, "DSP headroom", "distortion prevention", ProOptionControl.Slider(2f, 0f, 12f, 1f, " dB")),

    // 3. Visuals (21–30)
    ProOptionDef("vis_art_border_dp", 21, ProOptionGroup.VISUALS, "Cover art border", "outline frame thickness", ProOptionControl.Slider(0f, 0f, 4f, 0.5f, " dp", 1)),
    ProOptionDef("vis_art_reflection", 22, ProOptionGroup.VISUALS, "Cover reflection", "gloss mirror opacity", ProOptionControl.Slider(0f, 0f, 60f, 5f, "%")),
    ProOptionDef("vis_spindle_glow", 23, ProOptionGroup.VISUALS, "Vinyl spindle glow", "center ring accent", ProOptionControl.Toggle(true)),
    ProOptionDef("vis_wave_mirror", 24, ProOptionGroup.VISUALS, "Mirror waveform", "symmetric audio bars", ProOptionControl.Toggle(false)),
    ProOptionDef("vis_wave_radius", 25, ProOptionGroup.VISUALS, "Waveform bar roundness", "pill sharp edges", ProOptionControl.Slider(4f, 0f, 12f, 1f, " dp")),
    ProOptionDef("vis_bg_zoom_pct", 26, ProOptionGroup.VISUALS, "Backdrop zoom", "wallpaper scale", ProOptionControl.Slider(100f, 100f, 140f, 2f, "%")),
    ProOptionDef("vis_bg_breathing", 27, ProOptionGroup.VISUALS, "Subtle backdrop motion", "ambient breathing", ProOptionControl.Toggle(false)),
    ProOptionDef("vis_controls_opacity", 28, ProOptionGroup.VISUALS, "Controls opacity", "player bar alpha", ProOptionControl.Slider(100f, 60f, 100f, 5f, "%")),
    ProOptionDef("vis_badge_style", 29, ProOptionGroup.VISUALS, "Quality badge style", "flac pill outline text", ProOptionControl.Choice("Soft", listOf("Soft", "Outline", "Solid"))),
    ProOptionDef("vis_oled_dim_pct", 30, ProOptionGroup.VISUALS, "Night OLED dim", "brightness filter dark", ProOptionControl.Slider(0f, 0f, 50f, 5f, "%")),

    // 4. Controls (31–40)
    ProOptionDef("ctl_skip_icon_size", 31, ProOptionGroup.CONTROLS, "Skip button size", "prev next icon dp", ProOptionControl.Slider(28f, 22f, 38f, 2f, " dp")),
    ProOptionDef("ctl_spacing_scale", 32, ProOptionGroup.CONTROLS, "Control spacing", "button gap padding", ProOptionControl.Slider(100f, 75f, 130f, 5f, "%")),
    ProOptionDef("ctl_shuffle_glow", 33, ProOptionGroup.CONTROLS, "Active shuffle glow", "accent highlight", ProOptionControl.Toggle(true)),
    ProOptionDef("ctl_repeat_badge", 34, ProOptionGroup.CONTROLS, "Repeat-one badge", "indicator number", ProOptionControl.Toggle(true)),
    ProOptionDef("ctl_heart_burst", 35, ProOptionGroup.CONTROLS, "Favorite pop animation", "like heart bounce", ProOptionControl.Toggle(true)),
    ProOptionDef("ctl_buffer_indicator", 36, ProOptionGroup.CONTROLS, "Show buffer track", "seekbar preload", ProOptionControl.Toggle(true)),
    ProOptionDef("ctl_scrub_tooltip", 37, ProOptionGroup.CONTROLS, "Scrubber tooltip", "time bubble drag", ProOptionControl.Choice("Bubble", listOf("Off", "Bubble", "Inline"))),
    ProOptionDef("ctl_scrub_snap_sec", 38, ProOptionGroup.CONTROLS, "Scrub snap step", "seek increment seconds", ProOptionControl.Slider(1f, 1f, 15f, 1f, "s")),
    ProOptionDef("ctl_header_align", 39, ProOptionGroup.CONTROLS, "Header title align", "left center", ProOptionControl.Choice("Start", listOf("Start", "Center"))),
    ProOptionDef("ctl_action_density", 40, ProOptionGroup.CONTROLS, "Action row density", "compact cozy spacing", ProOptionControl.Choice("Normal", listOf("Compact", "Normal", "Airy"))),

    // 5. Library (41–50)
    ProOptionDef("lib_show_ext", 41, ProOptionGroup.LIBRARY, "Show file extension", "mp3 flac wav badge", ProOptionControl.Toggle(false)),
    ProOptionDef("lib_show_duration", 42, ProOptionGroup.LIBRARY, "Show track duration", "length time row", ProOptionControl.Toggle(true)),
    ProOptionDef("lib_show_year", 43, ProOptionGroup.LIBRARY, "Show release year", "album metadata", ProOptionControl.Toggle(false)),
    ProOptionDef("lib_show_play_count", 44, ProOptionGroup.LIBRARY, "Show play count", "plays badge row", ProOptionControl.Toggle(false)),
    ProOptionDef("lib_divider_opacity", 45, ProOptionGroup.LIBRARY, "Row divider opacity", "separator line alpha", ProOptionControl.Slider(45f, 0f, 100f, 5f, "%")),
    ProOptionDef("lib_row_radius", 46, ProOptionGroup.LIBRARY, "Row corner radius", "card roundness list", ProOptionControl.Slider(16f, 0f, 24f, 2f, " dp")),
    ProOptionDef("lib_preload_count", 47, ProOptionGroup.LIBRARY, "Art preload buffer", "cache smooth scroll", ProOptionControl.Slider(12f, 4f, 32f, 4f, "")),
    ProOptionDef("lib_hide_empty_folders", 48, ProOptionGroup.LIBRARY, "Hide empty folders", "clean directory tree", ProOptionControl.Toggle(true)),
    ProOptionDef("lib_merge_compilations", 49, ProOptionGroup.LIBRARY, "Group compilations", "various artists albums", ProOptionControl.Toggle(true)),
    ProOptionDef("lib_auto_scroll_active", 50, ProOptionGroup.LIBRARY, "Auto-scroll to playing", "jump active track", ProOptionControl.Toggle(false)),

    // 6. Search (51–60)
    ProOptionDef("srch_instant_filter", 51, ProOptionGroup.SEARCH, "Instant search filtering", "live results typing", ProOptionControl.Toggle(true)),
    ProOptionDef("srch_match_album_artist", 52, ProOptionGroup.SEARCH, "Match album artist", "query scope", ProOptionControl.Toggle(true)),
    ProOptionDef("srch_match_composer", 53, ProOptionGroup.SEARCH, "Match composer", "classical query", ProOptionControl.Toggle(true)),
    ProOptionDef("srch_match_path", 54, ProOptionGroup.SEARCH, "Match folder path", "filename search", ProOptionControl.Toggle(false)),
    ProOptionDef("srch_history_limit", 55, ProOptionGroup.SEARCH, "History limit", "saved recent queries", ProOptionControl.Slider(10f, 3f, 25f, 1f, "")),
    ProOptionDef("srch_highlight_terms", 56, ProOptionGroup.SEARCH, "Highlight match text", "accent keyword bold", ProOptionControl.Toggle(true)),
    ProOptionDef("srch_show_recent", 57, ProOptionGroup.SEARCH, "Show recent searches", "chips empty query", ProOptionControl.Toggle(true)),
    ProOptionDef("srch_show_suggestions", 58, ProOptionGroup.SEARCH, "Show quick suggestions", "smart tags", ProOptionControl.Toggle(true)),
    ProOptionDef("srch_fuzzy_level", 59, ProOptionGroup.SEARCH, "Typo tolerance", "fuzzy match smart", ProOptionControl.Choice("Balanced", listOf("Exact", "Balanced", "Loose"))),
    ProOptionDef("srch_auto_clear_exit", 60, ProOptionGroup.SEARCH, "Clear query on exit", "fresh search open", ProOptionControl.Toggle(false)),

    // 7. Lyrics (61–70)
    ProOptionDef("lyr_scroll_smooth", 61, ProOptionGroup.LYRICS, "Scroll smoothness", "auto center speed", ProOptionControl.Choice("Smooth", listOf("Snap", "Smooth", "Gliding"))),
    ProOptionDef("lyr_tap_to_seek", 62, ProOptionGroup.LYRICS, "Tap line to seek", "synced jump time", ProOptionControl.Toggle(true)),
    ProOptionDef("lyr_long_press_copy", 63, ProOptionGroup.LYRICS, "Long-press copy line", "clipboard quote", ProOptionControl.Toggle(true)),
    ProOptionDef("lyr_dim_past_pct", 64, ProOptionGroup.LYRICS, "Dim past lines", "fade sung lyrics", ProOptionControl.Slider(42f, 10f, 90f, 2f, "%")),
    ProOptionDef("lyr_blur_upcoming", 65, ProOptionGroup.LYRICS, "Blur upcoming lines", "depth focus lyrics", ProOptionControl.Toggle(false)),
    ProOptionDef("lyr_show_timestamps", 66, ProOptionGroup.LYRICS, "Show timestamps", "lrc time margin", ProOptionControl.Toggle(false)),
    ProOptionDef("lyr_bold_active", 67, ProOptionGroup.LYRICS, "Bold active line", "emphasis karaoke", ProOptionControl.Toggle(true)),
    ProOptionDef("lyr_shadow_glow", 68, ProOptionGroup.LYRICS, "Active glow strength", "neon text halo", ProOptionControl.Slider(40f, 0f, 100f, 5f, "%")),
    ProOptionDef("lyr_hide_instrumental", 69, ProOptionGroup.LYRICS, "Skip blank breaks", "hide empty markers", ProOptionControl.Toggle(false)),
    ProOptionDef("lyr_keep_offset_per_song", 70, ProOptionGroup.LYRICS, "Per-song sync memory", "save offset track", ProOptionControl.Toggle(true)),

    // 8. Gestures (71–80)
    ProOptionDef("gst_edge_back_dp", 71, ProOptionGroup.GESTURES, "Edge swipe threshold", "sensitivity back dp", ProOptionControl.Slider(48f, 24f, 96f, 4f, " dp")),
    ProOptionDef("gst_two_finger_tap", 72, ProOptionGroup.GESTURES, "Two-finger play/pause", "quick tap toggle", ProOptionControl.Toggle(false)),
    ProOptionDef("gst_swipe_down_speed", 73, ProOptionGroup.GESTURES, "Dismiss drag sensitivity", "close player gesture", ProOptionControl.Slider(100f, 60f, 150f, 5f, "%")),
    ProOptionDef("gst_long_press_art", 74, ProOptionGroup.GESTURES, "Long-press cover action", "hold artwork menu", ProOptionControl.Choice("Details", listOf("None", "Details", "Lyrics", "Share"))),
    ProOptionDef("gst_double_tap_mini", 75, ProOptionGroup.GESTURES, "Double-tap mini player", "quick action bar", ProOptionControl.Choice("Favorite", listOf("None", "Favorite", "Next", "Boost"))),
    ProOptionDef("gst_vol_swap_land", 76, ProOptionGroup.GESTURES, "Flip volume keys in landscape", "horizontal buttons", ProOptionControl.Toggle(false)),
    ProOptionDef("gst_headset_window_ms", 77, ProOptionGroup.GESTURES, "Headset click window", "double triple delay", ProOptionControl.Slider(320f, 180f, 550f, 10f, " ms")),
    ProOptionDef("gst_pinch_sensitivity", 78, ProOptionGroup.GESTURES, "Pinch grid sensitivity", "zoom columns albums", ProOptionControl.Slider(100f, 50f, 150f, 5f, "%")),
    ProOptionDef("gst_fling_damping", 79, ProOptionGroup.GESTURES, "Scroll fling damping", "friction inertia", ProOptionControl.Slider(100f, 60f, 140f, 5f, "%")),
    ProOptionDef("gst_haptic_strength", 80, ProOptionGroup.GESTURES, "Haptic tick strength", "vibration intensity", ProOptionControl.Slider(70f, 0f, 100f, 5f, "%")),

    // 9. Notifications (81–90)
    ProOptionDef("ntf_art_color", 81, ProOptionGroup.NOTIFICATIONS, "Tint with album art", "dynamic palette notif", ProOptionControl.Toggle(true)),
    ProOptionDef("ntf_remaining_time", 82, ProOptionGroup.NOTIFICATIONS, "Show remaining time", "countdown timer", ProOptionControl.Toggle(false)),
    ProOptionDef("ntf_queue_count", 83, ProOptionGroup.NOTIFICATIONS, "Show queue index", "track x of y", ProOptionControl.Toggle(true)),
    ProOptionDef("ntf_quality_tag", 84, ProOptionGroup.NOTIFICATIONS, "Show quality badge", "flac hires label", ProOptionControl.Toggle(true)),
    ProOptionDef("ntf_close_button", 85, ProOptionGroup.NOTIFICATIONS, "Show close button", "dismiss X action", ProOptionControl.Toggle(true)),
    ProOptionDef("ntf_high_priority", 86, ProOptionGroup.NOTIFICATIONS, "Pin to top of shade", "keep media visible", ProOptionControl.Toggle(true)),
    ProOptionDef("ntf_lock_blur_pct", 87, ProOptionGroup.NOTIFICATIONS, "Lockscreen art blur", "privacy frosted", ProOptionControl.Slider(35f, 0f, 100f, 5f, "%")),
    ProOptionDef("ntf_lock_dim_pct", 88, ProOptionGroup.NOTIFICATIONS, "Lockscreen dimness", "scrim contrast", ProOptionControl.Slider(45f, 0f, 85f, 5f, "%")),
    ProOptionDef("ntf_status_icon", 89, ProOptionGroup.NOTIFICATIONS, "Status bar icon style", "wave disc note", ProOptionControl.Choice("Wave", listOf("Wave", "Note", "Disc"))),
    ProOptionDef("ntf_swipe_stops", 90, ProOptionGroup.NOTIFICATIONS, "Swipe dismiss stops audio", "kill playback clear", ProOptionControl.Toggle(false)),

    // 10. System & Privacy (91–100)
    ProOptionDef("sys_low_batt_anim_off", 91, ProOptionGroup.SYSTEM, "Reduce motion on low battery", "power saver smooth", ProOptionControl.Toggle(true)),
    ProOptionDef("sys_thermal_blur_off", 92, ProOptionGroup.SYSTEM, "Pause blur when warm", "cool gpu battery", ProOptionControl.Toggle(true)),
    ProOptionDef("sys_pause_overheat", 93, ProOptionGroup.SYSTEM, "Safe temperature guard", "limit dsp boost heat", ProOptionControl.Toggle(true)),
    ProOptionDef("sys_cache_auto_days", 94, ProOptionGroup.SYSTEM, "Auto-clean cache", "interval days storage", ProOptionControl.Slider(14f, 3f, 60f, 1f, " d")),
    ProOptionDef("sys_incognito_mode", 95, ProOptionGroup.SYSTEM, "Private listening mode", "pause history stats", ProOptionControl.Toggle(false)),
    ProOptionDef("sys_hide_lock_stats", 96, ProOptionGroup.SYSTEM, "Hide titles on lockscreen", "privacy mask", ProOptionControl.Toggle(false)),
    ProOptionDef("sys_redact_logs", 97, ProOptionGroup.SYSTEM, "Redact paths in logs", "diagnostics privacy", ProOptionControl.Toggle(true)),
    ProOptionDef("sys_backup_art", 98, ProOptionGroup.SYSTEM, "Include art in backup", "export cover json", ProOptionControl.Toggle(false)),
    ProOptionDef("sys_backup_keep", 99, ProOptionGroup.SYSTEM, "Backup retention count", "auto snapshots", ProOptionControl.Slider(5f, 1f, 15f, 1f, "")),
    ProOptionDef("sys_confirm_reset", 100, ProOptionGroup.SYSTEM, "Confirm factory reset", "double prompt guard", ProOptionControl.Toggle(true))
)

val PRO_OPTIONS_BY_ID: Map<String, ProOptionDef> = PRO_CUSTOMIZATION_CATALOG.associateBy { it.id }
