package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.domain.model.AccentOption
import com.example.domain.model.AlbumArtStyle
import com.example.domain.model.AppFontFamily
import com.example.domain.model.AppPreferences
import com.example.domain.model.ArtTransitionStyle
import com.example.domain.model.ArtistPhotoResolution
import com.example.domain.model.BackBehaviorOption
import com.example.domain.model.BgCropMode
import com.example.domain.model.BgImageScope
import com.example.domain.model.DeviceRamTier
import com.example.domain.model.DitherMode
import com.example.domain.model.DspConfig
import com.example.domain.model.EqMode
import com.example.domain.model.FastScrollStyle
import com.example.domain.model.GestureAction
import com.example.domain.model.GestureMap
import com.example.domain.model.HeaderCollapseMode
import com.example.domain.model.HeadsetClickAction
import com.example.domain.model.IconStyleOption
import com.example.domain.model.KeepScreenOnMode
import com.example.domain.model.LibraryTab
import com.example.domain.model.ListDensityOption
import com.example.domain.model.LyricsAlignment
import com.example.domain.model.MaterialYouSource
import com.example.domain.model.MiniPlayerStyle
import com.example.domain.model.MiniProgressPosition
import com.example.domain.model.NavLayoutMode
import com.example.domain.model.NotificationStyleOption
import com.example.domain.model.NowPlayingActionButton
import com.example.domain.model.NowPlayingBgStyle
import com.example.domain.model.NowPlayingLayoutPreset
import com.example.domain.model.PlayButtonShape
import com.example.domain.model.ReplayGainMode
import com.example.domain.model.ResamplerQuality
import com.example.domain.model.ReverbPreset
import com.example.domain.model.SearchBarPlacement
import com.example.domain.model.SeekbarStyle
import com.example.domain.model.SeekbarThumbStyle
import com.example.domain.model.SkinConfig
import com.example.domain.model.StartupScreenOption
import com.example.domain.model.SubtitleFormatOption
import com.example.domain.model.SurfaceElevationStyle
import com.example.domain.model.SystemBarTintMode
import com.example.domain.model.TextColorMode
import com.example.domain.model.ThemeModeOption
import com.example.domain.model.ThumbnailShape
import com.example.domain.model.TitleMarqueeMode
import com.example.domain.model.TrackSortOption
import com.example.domain.model.TrackTapQueueRule
import com.example.domain.model.VinylRpm
import com.example.domain.model.VisualizerMode
import com.example.domain.model.WidgetLayoutOption
import com.example.domain.model.WidgetThemeOption
import com.example.domain.model.AmbientSoundType
import com.example.domain.model.CrossfadeCurve
import com.example.domain.model.SettingsHistoryEntry
import com.example.domain.model.SmartPlaylistRule
import com.example.domain.model.StudioConfig
import com.example.domain.model.VocalProcessMode
import com.example.domain.model.WrappedConfig
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import org.json.JSONObject

private val Context.darkPlayerDataStore: DataStore<Preferences> by preferencesDataStore(name = "dark_player_prefs")

class PreferencesRepository(private val context: Context) {

    private object Keys {
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val ACCENT_OPTION = stringPreferencesKey("accent_option")
        val NP_BG_STYLE = stringPreferencesKey("np_bg_style")
        val TAB_ORDER = stringPreferencesKey("tab_order")
        val HIDDEN_TABS = stringPreferencesKey("hidden_tabs")
        val TRACK_SORT = stringPreferencesKey("track_sort")
        val TRACK_SORT_ASC = booleanPreferencesKey("track_sort_asc")

        // DSP
        val DSP_ENABLED = booleanPreferencesKey("dsp_enabled")
        val DSP_EQ_MODE = stringPreferencesKey("dsp_eq_mode")
        val DSP_PRESET_NAME = stringPreferencesKey("dsp_preset_name")
        val DSP_BANDS_10 = stringPreferencesKey("dsp_bands_10")
        val DSP_BANDS_31 = stringPreferencesKey("dsp_bands_31")
        val DSP_PARAMETRIC = stringPreferencesKey("dsp_parametric")
        val DSP_PREAMP = floatPreferencesKey("dsp_preamp")
        val DSP_BASS = floatPreferencesKey("dsp_bass")
        val DSP_TREBLE = floatPreferencesKey("dsp_treble")
        val DSP_STEREO_WIDTH = floatPreferencesKey("dsp_stereo_width")
        val DSP_BALANCE = floatPreferencesKey("dsp_balance")
        val DSP_MONO = booleanPreferencesKey("dsp_mono")
        val DSP_LIMITER = booleanPreferencesKey("dsp_limiter")
        val DSP_DVC = booleanPreferencesKey("dsp_dvc")
        val DSP_RG_MODE = stringPreferencesKey("dsp_rg_mode")
        val DSP_RG_PREAMP = floatPreferencesKey("dsp_rg_preamp")
        val DSP_SPEED = floatPreferencesKey("dsp_speed")
        val DSP_CROSSFADE = intPreferencesKey("dsp_crossfade")
        val DSP_GAPLESS = booleanPreferencesKey("dsp_gapless")
        val DSP_FADE_MS = intPreferencesKey("dsp_fade_ms")
        val DSP_BUFFER_MS = intPreferencesKey("dsp_buffer_ms")
        val DSP_LR_EQ = booleanPreferencesKey("dsp_lr_eq")
        val DSP_BANDS_10_L = stringPreferencesKey("dsp_bands_10_l")
        val DSP_BANDS_10_R = stringPreferencesKey("dsp_bands_10_r")
        val DSP_BASS_FREQ = floatPreferencesKey("dsp_bass_freq")
        val DSP_BASS_Q = floatPreferencesKey("dsp_bass_q")
        val DSP_TREBLE_FREQ = floatPreferencesKey("dsp_treble_freq")
        val DSP_TREBLE_Q = floatPreferencesKey("dsp_treble_q")
        val DSP_SMOOTH_TONE = booleanPreferencesKey("dsp_smooth_tone")
        val DSP_REVERB_PRESET = stringPreferencesKey("dsp_reverb_preset")
        val DSP_REVERB_WET = floatPreferencesKey("dsp_reverb_wet")
        val DSP_PITCH = floatPreferencesKey("dsp_pitch")
        val DSP_VOL_STEPS = intPreferencesKey("dsp_vol_steps")
        val DSP_FLOAT_PRECISION = booleanPreferencesKey("dsp_float_precision")
        val DSP_RESAMPLER = stringPreferencesKey("dsp_resampler")
        val DSP_DITHER = stringPreferencesKey("dsp_dither")
        val DSP_XFADE_PAUSE_MS = intPreferencesKey("dsp_xfade_pause_ms")
        val DSP_XFADE_SEEK_MS = intPreferencesKey("dsp_xfade_seek_ms")
        val SKIP_SILENCE = booleanPreferencesKey("skip_silence")
        val SMART_VOLUME = booleanPreferencesKey("smart_volume")

        // Skin & Layout
        val SKIN_CORNER_RADIUS = floatPreferencesKey("skin_corner_radius")
        val SKIN_DENSITY = floatPreferencesKey("skin_density")
        val SKIN_FONT_SCALE = floatPreferencesKey("skin_font_scale")
        val SKIN_CUSTOM_HEX = stringPreferencesKey("skin_custom_hex")
        val SKIN_BG_URI = stringPreferencesKey("skin_bg_uri")
        val SKIN_BG_SCOPE = stringPreferencesKey("skin_bg_scope")
        val SKIN_BG_BLUR = floatPreferencesKey("skin_bg_blur")
        val SKIN_BG_OPACITY = floatPreferencesKey("skin_bg_opacity")
        val SKIN_BG_SATURATION = floatPreferencesKey("skin_bg_saturation")
        val SKIN_BG_DIMNESS = floatPreferencesKey("skin_bg_dimness")
        val SKIN_BG_CROP = stringPreferencesKey("skin_bg_crop")
        val SKIN_BLENDED_MODE = booleanPreferencesKey("skin_blended_mode")
        val SKIN_MATERIAL_YOU_SRC = stringPreferencesKey("skin_material_you_src")
        val SKIN_ACTIVE_SLOT = intPreferencesKey("skin_active_slot")
        val SKIN_TEXT_COLOR_MODE = stringPreferencesKey("skin_text_color_mode")
        val SKIN_TEXT_PRIMARY_HEX = stringPreferencesKey("skin_text_primary_hex")
        val SKIN_TEXT_SECONDARY_HEX = stringPreferencesKey("skin_text_secondary_hex")
        val SKIN_NP_SCRIM_OPACITY = floatPreferencesKey("skin_np_scrim_opacity")
        val SKIN_HIGH_CONTRAST_BOOST = booleanPreferencesKey("skin_high_contrast_boost")
        val SKIN_ART_STYLE = stringPreferencesKey("skin_art_style")
        val SKIN_ART_TRANSITION = stringPreferencesKey("skin_art_transition")
        val SKIN_PRO_BUTTONS = booleanPreferencesKey("skin_pro_buttons")
        val SKIN_SEEKBAR_STYLE = stringPreferencesKey("skin_seekbar_style")
        val SKIN_SEEKBAR_THICKNESS = floatPreferencesKey("skin_seekbar_thickness")
        val SKIN_SEEKBAR_RADIUS = floatPreferencesKey("skin_seekbar_radius")
        val SKIN_ICON_STYLE = stringPreferencesKey("skin_icon_style")
        val SKIN_GRID_COLS = intPreferencesKey("skin_grid_cols")
        val SKIN_LIST_DENSITY = stringPreferencesKey("skin_list_density")
        val SKIN_SHOW_FORMAT = booleanPreferencesKey("skin_show_format")
        val SKIN_SHOW_BITRATE = booleanPreferencesKey("skin_show_bitrate")
        val SKIN_SHOW_DURATION = booleanPreferencesKey("skin_show_duration")
        val SKIN_SHOW_YEAR = booleanPreferencesKey("skin_show_year")
        val SKIN_SHOW_PATH = booleanPreferencesKey("skin_show_path")
        val SKIN_SHOW_SIGNAL_PATH = booleanPreferencesKey("skin_show_signal_path")
        val SKIN_NP_BTN_ORDER = stringPreferencesKey("skin_np_btn_order")
        val SKIN_NP_BTN_VISIBLE = stringPreferencesKey("skin_np_btn_visible")
        val SKIN_VISUALIZER_MODE = stringPreferencesKey("skin_visualizer_mode")
        val SKIN_VIZ_OPACITY = floatPreferencesKey("skin_viz_opacity")
        val SKIN_VIZ_FADE = floatPreferencesKey("skin_viz_fade")
        val SKIN_FOLDER_HIERARCHY = booleanPreferencesKey("skin_folder_hierarchy")
        val SKIN_LOCK_CARD = booleanPreferencesKey("skin_lock_card")
        val SKIN_LOCK_BLUR = booleanPreferencesKey("skin_lock_blur")
        val SKIN_VOL_KEY_SKIP = booleanPreferencesKey("skin_vol_key_skip")
        val SKIN_NOTIF_STYLE = stringPreferencesKey("skin_notif_style")
        val SKIN_NOTIF_FAV = booleanPreferencesKey("skin_notif_fav")
        val SKIN_NOTIF_SEEK = booleanPreferencesKey("skin_notif_seek")
        val SKIN_LYRICS_FONT_SP = floatPreferencesKey("skin_lyrics_font_sp")
        val SKIN_LYRICS_ALIGN = stringPreferencesKey("skin_lyrics_align")
        val SKIN_LYRICS_OFFSET = intPreferencesKey("skin_lyrics_offset")
        val WIDGET_THEME = stringPreferencesKey("widget_theme")
        val WIDGET_LAYOUT = stringPreferencesKey("widget_layout")
        val WIDGET_ALPHA = floatPreferencesKey("widget_alpha")
        val WIDGET_RADIUS = floatPreferencesKey("widget_radius")
        val WIDGET_ACCENT_HEX = stringPreferencesKey("widget_accent_hex")
        val ART_AUTO_DOWNLOAD = booleanPreferencesKey("art_auto_download")
        val ART_WIFI_ONLY = booleanPreferencesKey("art_wifi_only")
        val DSP_PLAY_PAUSE_FADE_MS = intPreferencesKey("dsp_play_pause_fade_ms")
        // Extended 100-feature keys
        val SKIN_EXT_JSON = stringPreferencesKey("skin_ext_json")

        // Gestures & Automation
        val G_ART_LEFT = stringPreferencesKey("g_art_left")
        val G_ART_RIGHT = stringPreferencesKey("g_art_right")
        val G_ART_UP = stringPreferencesKey("g_art_up")
        val G_ART_DOWN = stringPreferencesKey("g_art_down")
        val G_ART_DTAP = stringPreferencesKey("g_art_dtap")
        val G_ART_LONG = stringPreferencesKey("g_art_long")
        val G_MINI_LEFT = stringPreferencesKey("g_mini_left")
        val G_MINI_RIGHT = stringPreferencesKey("g_mini_right")
        val G_MINI_UP = stringPreferencesKey("g_mini_up")
        val G_MINI_DOWN = stringPreferencesKey("g_mini_down")
        val G_MINI_DTAP = stringPreferencesKey("g_mini_dtap")
        val G_MINI_LONG = stringPreferencesKey("g_mini_long")

        val IGNORE_SHORT_CLIPS = booleanPreferencesKey("ignore_short_clips")
        val SHORT_CLIP_THRESHOLD = intPreferencesKey("short_clip_threshold")
        val AUTO_PAUSE_DISCONNECT = booleanPreferencesKey("auto_pause_disconnect")
        val AUTO_RESUME_RECONNECT = booleanPreferencesKey("auto_resume_reconnect")
        val SHAKE_TO_SKIP = booleanPreferencesKey("shake_to_skip")
        val SHAKE_SENSITIVITY = floatPreferencesKey("shake_sensitivity")
        val HS_SINGLE = stringPreferencesKey("hs_single")
        val HS_DOUBLE = stringPreferencesKey("hs_double")
        val HS_TRIPLE = stringPreferencesKey("hs_triple")
        val DRIVING_MODE = booleanPreferencesKey("driving_mode")
        val RAM_TIER = stringPreferencesKey("ram_tier")
        val RAM_SETUP_DONE = booleanPreferencesKey("ram_setup_done")
        val LIGHTWEIGHT_MODE = booleanPreferencesKey("lightweight_mode")
        val WRAPPED_CONFIG_JSON = stringPreferencesKey("wrapped_config_json")
        val DSP_EXT_JSON = stringPreferencesKey("dsp_ext_json")
        val STUDIO_EXT_JSON = stringPreferencesKey("studio_ext_json")
        val SMART_RULES_JSON = stringPreferencesKey("smart_rules_json")
        val SETTINGS_HISTORY_JSON = stringPreferencesKey("settings_history_json")
    }

    val preferences: Flow<AppPreferences> = context.darkPlayerDataStore.data.map { p ->
        val dsp = DspConfig(
            enabled = p[Keys.DSP_ENABLED] ?: false,
            eqMode = p[Keys.DSP_EQ_MODE]?.enumOrNull<EqMode>() ?: EqMode.GRAPHIC_10,
            activePresetName = p[Keys.DSP_PRESET_NAME] ?: "Flat",
            bands10Db = DspJsonCodec.decodeFloatList(p[Keys.DSP_BANDS_10], 10),
            bands31Db = DspJsonCodec.decodeFloatList(p[Keys.DSP_BANDS_31], 31),
            independentLrEq = p[Keys.DSP_LR_EQ] ?: false,
            bands10LeftDb = DspJsonCodec.decodeFloatList(p[Keys.DSP_BANDS_10_L], 10),
            bands10RightDb = DspJsonCodec.decodeFloatList(p[Keys.DSP_BANDS_10_R], 10),
            parametricBands = DspJsonCodec.decodeParametricBands(p[Keys.DSP_PARAMETRIC]),
            preampDb = p[Keys.DSP_PREAMP] ?: 0f,
            bassDb = p[Keys.DSP_BASS] ?: 0f,
            bassFreqHz = p[Keys.DSP_BASS_FREQ] ?: 80f,
            bassQ = p[Keys.DSP_BASS_Q] ?: 0.7f,
            trebleDb = p[Keys.DSP_TREBLE] ?: 0f,
            trebleFreqHz = p[Keys.DSP_TREBLE_FREQ] ?: 10000f,
            trebleQ = p[Keys.DSP_TREBLE_Q] ?: 0.7f,
            smoothToneGains = p[Keys.DSP_SMOOTH_TONE] ?: true,
            stereoWidth = p[Keys.DSP_STEREO_WIDTH] ?: 0f,
            balance = p[Keys.DSP_BALANCE] ?: 0f,
            monoDownmix = p[Keys.DSP_MONO] ?: false,
            limiterEnabled = p[Keys.DSP_LIMITER] ?: true,
            dvcHeadroomEnabled = p[Keys.DSP_DVC] ?: false,
            reverbPreset = p[Keys.DSP_REVERB_PRESET]?.enumOrNull<ReverbPreset>() ?: ReverbPreset.OFF,
            reverbWet = p[Keys.DSP_REVERB_WET] ?: 0.25f,
            replayGainMode = p[Keys.DSP_RG_MODE]?.enumOrNull<ReplayGainMode>() ?: ReplayGainMode.OFF,
            replayGainPreampDb = p[Keys.DSP_RG_PREAMP] ?: 0f,
            playbackSpeed = p[Keys.DSP_SPEED] ?: 1.0f,
            pitchSemitones = p[Keys.DSP_PITCH] ?: 0f,
            volumeSteps = (p[Keys.DSP_VOL_STEPS] ?: 30).let { if (it in listOf(30, 50, 100)) it else 30 },
            floatPrecisionDsp = p[Keys.DSP_FLOAT_PRECISION] ?: true,
            resamplerQuality = p[Keys.DSP_RESAMPLER]?.enumOrNull<ResamplerQuality>() ?: ResamplerQuality.HIGH_PRECISION,
            ditherMode = p[Keys.DSP_DITHER]?.enumOrNull<DitherMode>() ?: DitherMode.TRIANGULAR,
            crossfadeSeconds = p[Keys.DSP_CROSSFADE] ?: 0,
            gaplessEnabled = p[Keys.DSP_GAPLESS] ?: true,
            fadeInOutMs = p[Keys.DSP_FADE_MS] ?: 220,
            crossfadePauseResumeMs = p[Keys.DSP_XFADE_PAUSE_MS] ?: 220,
            crossfadeSeekMs = p[Keys.DSP_XFADE_SEEK_MS] ?: 90,
            bufferSizeMs = p[Keys.DSP_BUFFER_MS] ?: 500,
            playPauseFadeMs = p[Keys.DSP_PLAY_PAUSE_FADE_MS] ?: 220
        ).let { base ->
            val ext = p[Keys.DSP_EXT_JSON]?.let { raw -> runCatching { JSONObject(raw) }.getOrNull() }
            if (ext != null) applyExtendedDspJson(base, ext) else base
        }

        val hiddenTabs = p[Keys.HIDDEN_TABS]
            ?.let { raw ->
                if (raw.isBlank()) emptySet()
                else raw.split(",").mapNotNull { t -> LibraryTab.entries.firstOrNull { it.name == t.trim() } }.toSet()
            } ?: LibraryTab.DEFAULT_HIDDEN

        val skin = SkinConfig(
            cornerRadiusDp = p[Keys.SKIN_CORNER_RADIUS] ?: 24f,
            densityScale = p[Keys.SKIN_DENSITY] ?: 1.0f,
            fontScale = p[Keys.SKIN_FONT_SCALE] ?: 1.0f,
            customAccentHex = p[Keys.SKIN_CUSTOM_HEX] ?: "",
            customBgUri = p[Keys.SKIN_BG_URI] ?: "",
            customBgScope = p[Keys.SKIN_BG_SCOPE]?.enumOrNull<BgImageScope>() ?: BgImageScope.NOW_PLAYING_ONLY,
            bgBlurDp = p[Keys.SKIN_BG_BLUR] ?: 12f,
            bgOpacity = p[Keys.SKIN_BG_OPACITY] ?: 0.72f,
            bgSaturation = p[Keys.SKIN_BG_SATURATION] ?: 1.0f,
            bgDimness = p[Keys.SKIN_BG_DIMNESS] ?: 0.45f,
            bgCropMode = p[Keys.SKIN_BG_CROP]?.enumOrNull<BgCropMode>() ?: BgCropMode.FILL,
            blendedSkinMode = p[Keys.SKIN_BLENDED_MODE] ?: false,
            materialYouSource = p[Keys.SKIN_MATERIAL_YOU_SRC]?.enumOrNull<MaterialYouSource>() ?: MaterialYouSource.ALBUM_ART,
            activeSkinSlot = p[Keys.SKIN_ACTIVE_SLOT] ?: 0,
            textColorMode = p[Keys.SKIN_TEXT_COLOR_MODE]?.enumOrNull<TextColorMode>() ?: TextColorMode.AUTO,
            customPrimaryTextHex = p[Keys.SKIN_TEXT_PRIMARY_HEX] ?: "",
            customSecondaryTextHex = p[Keys.SKIN_TEXT_SECONDARY_HEX] ?: "",
            npScrimOpacity = p[Keys.SKIN_NP_SCRIM_OPACITY] ?: 0.48f,
            highContrastTextBoost = p[Keys.SKIN_HIGH_CONTRAST_BOOST] ?: false,
            albumArtStyle = p[Keys.SKIN_ART_STYLE]?.enumOrNull<AlbumArtStyle>() ?: AlbumArtStyle.ROUNDED_SQUARE,
            artTransitionStyle = p[Keys.SKIN_ART_TRANSITION]?.enumOrNull<ArtTransitionStyle>() ?: ArtTransitionStyle.CROSSFADE,
            proButtonsLayout = p[Keys.SKIN_PRO_BUTTONS] ?: false,
            seekbarStyle = p[Keys.SKIN_SEEKBAR_STYLE]?.enumOrNull<SeekbarStyle>() ?: SeekbarStyle.THIN_LINE,
            seekbarThicknessDp = p[Keys.SKIN_SEEKBAR_THICKNESS] ?: 6f,
            seekbarCornerRadiusDp = p[Keys.SKIN_SEEKBAR_RADIUS] ?: 8f,
            iconStyle = p[Keys.SKIN_ICON_STYLE]?.enumOrNull<IconStyleOption>() ?: IconStyleOption.CLASSIC_ONE_UI,
            gridColumns = (p[Keys.SKIN_GRID_COLS] ?: 2).coerceIn(2, 4),
            listDensity = p[Keys.SKIN_LIST_DENSITY]?.enumOrNull<ListDensityOption>() ?: ListDensityOption.NORMAL,
            showFormatBadge = p[Keys.SKIN_SHOW_FORMAT] ?: true,
            showBitrateInList = p[Keys.SKIN_SHOW_BITRATE] ?: false,
            showDurationInList = p[Keys.SKIN_SHOW_DURATION] ?: true,
            showYearInList = p[Keys.SKIN_SHOW_YEAR] ?: false,
            showPathInList = p[Keys.SKIN_SHOW_PATH] ?: false,
            showSignalPathBadge = p[Keys.SKIN_SHOW_SIGNAL_PATH] ?: true,
            npButtonOrder = NowPlayingActionButton.parseOrder(p[Keys.SKIN_NP_BTN_ORDER]),
            npVisibleButtons = NowPlayingActionButton.parseVisible(p[Keys.SKIN_NP_BTN_VISIBLE]),
            visualizerMode = p[Keys.SKIN_VISUALIZER_MODE]?.enumOrNull<VisualizerMode>() ?: VisualizerMode.OFF,
            visualizerOpacity = p[Keys.SKIN_VIZ_OPACITY] ?: 0.55f,
            visualizerFade = p[Keys.SKIN_VIZ_FADE] ?: 0.85f,
            hiddenTabs = hiddenTabs,
            folderHierarchyMode = p[Keys.SKIN_FOLDER_HIERARCHY] ?: false,
            lockScreenCardEnabled = p[Keys.SKIN_LOCK_CARD] ?: false,
            lockScreenBlur = p[Keys.SKIN_LOCK_BLUR] ?: true,
            volumeKeyLongPressSkip = p[Keys.SKIN_VOL_KEY_SKIP] ?: false,
            notificationStyle = p[Keys.SKIN_NOTIF_STYLE]?.enumOrNull<NotificationStyleOption>() ?: NotificationStyleOption.RICH_SEEKBAR,
            notifShowFavorite = p[Keys.SKIN_NOTIF_FAV] ?: true,
            notifShowSeekbar = p[Keys.SKIN_NOTIF_SEEK] ?: true,
            lyricsFontSizeSp = p[Keys.SKIN_LYRICS_FONT_SP] ?: 19f,
            lyricsAlignment = p[Keys.SKIN_LYRICS_ALIGN]?.enumOrNull<LyricsAlignment>() ?: LyricsAlignment.CENTER,
            lyricsOffsetMs = p[Keys.SKIN_LYRICS_OFFSET] ?: 0,
            widgetTheme = p[Keys.WIDGET_THEME]?.enumOrNull<WidgetThemeOption>() ?: WidgetThemeOption.DARK,
            widgetLayout = p[Keys.WIDGET_LAYOUT]?.enumOrNull<WidgetLayoutOption>() ?: WidgetLayoutOption.WIDE_CARD,
            widgetAlpha = p[Keys.WIDGET_ALPHA] ?: 0.96f,
            widgetCornerRadiusDp = p[Keys.WIDGET_RADIUS] ?: 24f,
            widgetAccentHex = p[Keys.WIDGET_ACCENT_HEX] ?: "",
            autoDownloadArtwork = p[Keys.ART_AUTO_DOWNLOAD] ?: false,
            artworkWifiOnly = p[Keys.ART_WIFI_ONLY] ?: true
        ).let { base ->
            val ext = p[Keys.SKIN_EXT_JSON]?.let { raw -> runCatching { JSONObject(raw) }.getOrNull() }
            if (ext != null) applyExtendedSkinJson(base, ext) else base
        }

        val gestures = GestureMap(
            artSwipeLeft = p[Keys.G_ART_LEFT]?.enumOrNull<GestureAction>() ?: GestureAction.NEXT_TRACK,
            artSwipeRight = p[Keys.G_ART_RIGHT]?.enumOrNull<GestureAction>() ?: GestureAction.PREV_TRACK,
            artSwipeUp = p[Keys.G_ART_UP]?.enumOrNull<GestureAction>() ?: GestureAction.OPEN_QUEUE,
            artSwipeDown = p[Keys.G_ART_DOWN]?.enumOrNull<GestureAction>() ?: GestureAction.COLLAPSE_PLAYER,
            artDoubleTap = p[Keys.G_ART_DTAP]?.enumOrNull<GestureAction>() ?: GestureAction.TOGGLE_LYRICS,
            artLongPress = p[Keys.G_ART_LONG]?.enumOrNull<GestureAction>() ?: GestureAction.TOGGLE_FAVORITE,
            miniSwipeLeft = p[Keys.G_MINI_LEFT]?.enumOrNull<GestureAction>() ?: GestureAction.NEXT_TRACK,
            miniSwipeRight = p[Keys.G_MINI_RIGHT]?.enumOrNull<GestureAction>() ?: GestureAction.PREV_TRACK,
            miniSwipeUp = p[Keys.G_MINI_UP]?.enumOrNull<GestureAction>() ?: GestureAction.EXPAND_PLAYER,
            miniSwipeDown = p[Keys.G_MINI_DOWN]?.enumOrNull<GestureAction>() ?: GestureAction.PLAY_PAUSE,
            miniDoubleTap = p[Keys.G_MINI_DTAP]?.enumOrNull<GestureAction>() ?: GestureAction.PLAY_PAUSE,
            miniLongPress = p[Keys.G_MINI_LONG]?.enumOrNull<GestureAction>() ?: GestureAction.OPEN_QUEUE
        )

        AppPreferences(
            themeMode = p[Keys.THEME_MODE]?.enumOrNull<ThemeModeOption>() ?: ThemeModeOption.CHARCOAL,
            accentOption = p[Keys.ACCENT_OPTION]?.enumOrNull<AccentOption>() ?: AccentOption.VIBRANT_BLUE,
            nowPlayingBgStyle = p[Keys.NP_BG_STYLE]?.enumOrNull<NowPlayingBgStyle>() ?: NowPlayingBgStyle.BLURRED_ART,
            tabOrder = LibraryTab.fromStorageString(p[Keys.TAB_ORDER]),
            trackSortOption = p[Keys.TRACK_SORT]?.enumOrNull<TrackSortOption>() ?: TrackSortOption.DATE_ADDED,
            trackSortAscending = p[Keys.TRACK_SORT_ASC] ?: false,
            dsp = dsp,
            skipSilence = p[Keys.SKIP_SILENCE] ?: false,
            smartVolume = p[Keys.SMART_VOLUME] ?: false,
            skin = skin,
            gestures = gestures,
            ignoreShortClipsEnabled = p[Keys.IGNORE_SHORT_CLIPS] ?: false,
            shortClipThresholdSeconds = p[Keys.SHORT_CLIP_THRESHOLD] ?: 30,
            autoPauseOnDisconnect = p[Keys.AUTO_PAUSE_DISCONNECT] ?: true,
            autoResumeOnReconnect = p[Keys.AUTO_RESUME_RECONNECT] ?: false,
            shakeToSkipEnabled = p[Keys.SHAKE_TO_SKIP] ?: false,
            shakeSensitivity = p[Keys.SHAKE_SENSITIVITY] ?: 2.4f,
            headsetSingleClick = p[Keys.HS_SINGLE]?.enumOrNull<HeadsetClickAction>() ?: HeadsetClickAction.PLAY_PAUSE,
            headsetDoubleClick = p[Keys.HS_DOUBLE]?.enumOrNull<HeadsetClickAction>() ?: HeadsetClickAction.NEXT_TRACK,
            headsetTripleClick = p[Keys.HS_TRIPLE]?.enumOrNull<HeadsetClickAction>() ?: HeadsetClickAction.PREV_TRACK,
            drivingModeEnabled = p[Keys.DRIVING_MODE] ?: false,
            ramTier = p[Keys.RAM_TIER]?.enumOrNull<DeviceRamTier>() ?: DeviceRamTier.MID_4_6_GB,
            hasCompletedRamSetup = p[Keys.RAM_SETUP_DONE] ?: false,
            lightweightMode = p[Keys.LIGHTWEIGHT_MODE] ?: false,
            wrapped = WrappedConfigJsonCodec.decode(p[Keys.WRAPPED_CONFIG_JSON]),
            studio = StudioConfigJsonCodec.decode(p[Keys.STUDIO_EXT_JSON])
        )
    }

    val smartRules: Flow<List<SmartPlaylistRule>> = context.darkPlayerDataStore.data.map { p ->
        StudioConfigJsonCodec.decodeRules(p[Keys.SMART_RULES_JSON])
    }

    val settingsHistory: Flow<List<SettingsHistoryEntry>> = context.darkPlayerDataStore.data.map { p ->
        StudioConfigJsonCodec.decodeHistory(p[Keys.SETTINGS_HISTORY_JSON])
    }

    suspend fun updateDsp(transform: (DspConfig) -> DspConfig) {
        val current = preferences.first().dsp
        val next = transform(current)
        saveDsp(next)
    }

    suspend fun saveDsp(d: DspConfig) {
        context.darkPlayerDataStore.edit {
            it[Keys.DSP_ENABLED] = d.enabled
            it[Keys.DSP_EQ_MODE] = d.eqMode.name
            it[Keys.DSP_PRESET_NAME] = d.activePresetName
            it[Keys.DSP_BANDS_10] = DspJsonCodec.encodeFloatList(d.bands10Db)
            it[Keys.DSP_BANDS_31] = DspJsonCodec.encodeFloatList(d.bands31Db)
            it[Keys.DSP_PARAMETRIC] = DspJsonCodec.encodeParametricBands(d.parametricBands)
            it[Keys.DSP_PREAMP] = d.preampDb
            it[Keys.DSP_BASS] = d.bassDb
            it[Keys.DSP_TREBLE] = d.trebleDb
            it[Keys.DSP_STEREO_WIDTH] = d.stereoWidth
            it[Keys.DSP_BALANCE] = d.balance
            it[Keys.DSP_MONO] = d.monoDownmix
            it[Keys.DSP_LIMITER] = d.limiterEnabled
            it[Keys.DSP_DVC] = d.dvcHeadroomEnabled
            it[Keys.DSP_RG_MODE] = d.replayGainMode.name
            it[Keys.DSP_RG_PREAMP] = d.replayGainPreampDb
            it[Keys.DSP_SPEED] = d.playbackSpeed.coerceIn(0.5f, 2.0f)
            it[Keys.DSP_CROSSFADE] = d.crossfadeSeconds.coerceIn(0, 10)
            it[Keys.DSP_GAPLESS] = d.gaplessEnabled
            it[Keys.DSP_FADE_MS] = d.fadeInOutMs.coerceIn(0, 1000)
            it[Keys.DSP_BUFFER_MS] = d.bufferSizeMs.coerceIn(150, 2000)
            it[Keys.DSP_LR_EQ] = d.independentLrEq
            it[Keys.DSP_BANDS_10_L] = DspJsonCodec.encodeFloatList(d.bands10LeftDb)
            it[Keys.DSP_BANDS_10_R] = DspJsonCodec.encodeFloatList(d.bands10RightDb)
            it[Keys.DSP_BASS_FREQ] = d.bassFreqHz.coerceIn(30f, 250f)
            it[Keys.DSP_BASS_Q] = d.bassQ.coerceIn(0.3f, 4f)
            it[Keys.DSP_TREBLE_FREQ] = d.trebleFreqHz.coerceIn(3000f, 18000f)
            it[Keys.DSP_TREBLE_Q] = d.trebleQ.coerceIn(0.3f, 4f)
            it[Keys.DSP_SMOOTH_TONE] = d.smoothToneGains
            it[Keys.DSP_REVERB_PRESET] = d.reverbPreset.name
            it[Keys.DSP_REVERB_WET] = d.reverbWet.coerceIn(0f, 0.8f)
            it[Keys.DSP_PITCH] = d.pitchSemitones.coerceIn(-12f, 12f)
            it[Keys.DSP_VOL_STEPS] = d.volumeSteps.let { v -> if (v in listOf(30, 50, 100)) v else 30 }
            it[Keys.DSP_FLOAT_PRECISION] = d.floatPrecisionDsp
            it[Keys.DSP_RESAMPLER] = d.resamplerQuality.name
            it[Keys.DSP_DITHER] = d.ditherMode.name
            it[Keys.DSP_XFADE_PAUSE_MS] = d.crossfadePauseResumeMs.coerceIn(0, 1500)
            it[Keys.DSP_XFADE_SEEK_MS] = d.crossfadeSeekMs.coerceIn(0, 500)
            it[Keys.DSP_PLAY_PAUSE_FADE_MS] = d.playPauseFadeMs.coerceIn(0, 1500)
            it[Keys.DSP_EXT_JSON] = encodeExtendedDspJson(d).toString()
        }
    }

    suspend fun updateSkin(transform: (SkinConfig) -> SkinConfig) {
        val current = preferences.first().skin
        val next = transform(current)
        saveSkin(next)
    }

    suspend fun saveSkin(s: SkinConfig) {
        context.darkPlayerDataStore.edit {
            it[Keys.SKIN_CORNER_RADIUS] = s.cornerRadiusDp.coerceIn(4f, 30f)
            it[Keys.SKIN_DENSITY] = s.densityScale.coerceIn(0.8f, 1.25f)
            it[Keys.SKIN_FONT_SCALE] = s.fontScale.coerceIn(0.85f, 1.25f)
            it[Keys.SKIN_CUSTOM_HEX] = s.customAccentHex
            it[Keys.SKIN_BG_URI] = s.customBgUri
            it[Keys.SKIN_BG_SCOPE] = s.customBgScope.name
            it[Keys.SKIN_BG_BLUR] = s.bgBlurDp.coerceIn(0f, 48f)
            it[Keys.SKIN_BG_OPACITY] = s.bgOpacity.coerceIn(0.05f, 1f)
            it[Keys.SKIN_BG_SATURATION] = s.bgSaturation.coerceIn(0f, 2f)
            it[Keys.SKIN_BG_DIMNESS] = s.bgDimness.coerceIn(0f, 0.9f)
            it[Keys.SKIN_BG_CROP] = s.bgCropMode.name
            it[Keys.SKIN_BLENDED_MODE] = s.blendedSkinMode
            it[Keys.SKIN_MATERIAL_YOU_SRC] = s.materialYouSource.name
            it[Keys.SKIN_ACTIVE_SLOT] = s.activeSkinSlot
            it[Keys.SKIN_TEXT_COLOR_MODE] = s.textColorMode.name
            it[Keys.SKIN_TEXT_PRIMARY_HEX] = s.customPrimaryTextHex
            it[Keys.SKIN_TEXT_SECONDARY_HEX] = s.customSecondaryTextHex
            it[Keys.SKIN_NP_SCRIM_OPACITY] = s.npScrimOpacity.coerceIn(0f, 0.85f)
            it[Keys.SKIN_HIGH_CONTRAST_BOOST] = s.highContrastTextBoost
            it[Keys.SKIN_ART_STYLE] = s.albumArtStyle.name
            it[Keys.SKIN_ART_TRANSITION] = s.artTransitionStyle.name
            it[Keys.SKIN_PRO_BUTTONS] = s.proButtonsLayout
            it[Keys.SKIN_SEEKBAR_STYLE] = s.seekbarStyle.name
            it[Keys.SKIN_SEEKBAR_THICKNESS] = s.seekbarThicknessDp.coerceIn(2f, 20f)
            it[Keys.SKIN_SEEKBAR_RADIUS] = s.seekbarCornerRadiusDp.coerceIn(0f, 16f)
            it[Keys.SKIN_ICON_STYLE] = s.iconStyle.name
            it[Keys.SKIN_GRID_COLS] = s.gridColumns.coerceIn(2, 4)
            it[Keys.SKIN_LIST_DENSITY] = s.listDensity.name
            it[Keys.SKIN_SHOW_FORMAT] = s.showFormatBadge
            it[Keys.SKIN_SHOW_BITRATE] = s.showBitrateInList
            it[Keys.SKIN_SHOW_DURATION] = s.showDurationInList
            it[Keys.SKIN_SHOW_YEAR] = s.showYearInList
            it[Keys.SKIN_SHOW_PATH] = s.showPathInList
            it[Keys.SKIN_SHOW_SIGNAL_PATH] = s.showSignalPathBadge
            it[Keys.SKIN_NP_BTN_ORDER] = s.npButtonOrder.joinToString(",") { b -> b.name }
            it[Keys.SKIN_NP_BTN_VISIBLE] = s.npVisibleButtons.joinToString(",") { b -> b.name }
            it[Keys.SKIN_VISUALIZER_MODE] = s.visualizerMode.name
            it[Keys.SKIN_VIZ_OPACITY] = s.visualizerOpacity.coerceIn(0.1f, 1f)
            it[Keys.SKIN_VIZ_FADE] = s.visualizerFade.coerceIn(0.2f, 0.98f)
            it[Keys.HIDDEN_TABS] = s.hiddenTabs.joinToString(",") { t -> t.name }
            it[Keys.SKIN_FOLDER_HIERARCHY] = s.folderHierarchyMode
            it[Keys.SKIN_LOCK_CARD] = s.lockScreenCardEnabled
            it[Keys.SKIN_LOCK_BLUR] = s.lockScreenBlur
            it[Keys.SKIN_VOL_KEY_SKIP] = s.volumeKeyLongPressSkip
            it[Keys.SKIN_NOTIF_STYLE] = s.notificationStyle.name
            it[Keys.SKIN_NOTIF_FAV] = s.notifShowFavorite
            it[Keys.SKIN_NOTIF_SEEK] = s.notifShowSeekbar
            it[Keys.SKIN_LYRICS_FONT_SP] = s.lyricsFontSizeSp.coerceIn(13f, 28f)
            it[Keys.SKIN_LYRICS_ALIGN] = s.lyricsAlignment.name
            it[Keys.SKIN_LYRICS_OFFSET] = s.lyricsOffsetMs.coerceIn(-10_000, 10_000)
            it[Keys.WIDGET_THEME] = s.widgetTheme.name
            it[Keys.WIDGET_LAYOUT] = s.widgetLayout.name
            it[Keys.WIDGET_ALPHA] = s.widgetAlpha.coerceIn(0.2f, 1.0f)
            it[Keys.WIDGET_RADIUS] = s.widgetCornerRadiusDp.coerceIn(0f, 32f)
            it[Keys.WIDGET_ACCENT_HEX] = s.widgetAccentHex
            it[Keys.ART_AUTO_DOWNLOAD] = s.autoDownloadArtwork
            it[Keys.ART_WIFI_ONLY] = s.artworkWifiOnly
            it[Keys.SKIN_EXT_JSON] = encodeExtendedSkinJson(s).toString()
        }
    }

    suspend fun updateGestures(transform: (GestureMap) -> GestureMap) {
        val current = preferences.first().gestures
        saveGestures(transform(current))
    }

    suspend fun saveGestures(g: GestureMap) {
        context.darkPlayerDataStore.edit {
            it[Keys.G_ART_LEFT] = g.artSwipeLeft.name
            it[Keys.G_ART_RIGHT] = g.artSwipeRight.name
            it[Keys.G_ART_UP] = g.artSwipeUp.name
            it[Keys.G_ART_DOWN] = g.artSwipeDown.name
            it[Keys.G_ART_DTAP] = g.artDoubleTap.name
            it[Keys.G_ART_LONG] = g.artLongPress.name
            it[Keys.G_MINI_LEFT] = g.miniSwipeLeft.name
            it[Keys.G_MINI_RIGHT] = g.miniSwipeRight.name
            it[Keys.G_MINI_UP] = g.miniSwipeUp.name
            it[Keys.G_MINI_DOWN] = g.miniSwipeDown.name
            it[Keys.G_MINI_DTAP] = g.miniDoubleTap.name
            it[Keys.G_MINI_LONG] = g.miniLongPress.name
        }
    }

    suspend fun setThemeMode(mode: ThemeModeOption) {
        context.darkPlayerDataStore.edit { it[Keys.THEME_MODE] = mode.name }
    }

    suspend fun setAccentOption(accent: AccentOption) {
        context.darkPlayerDataStore.edit { it[Keys.ACCENT_OPTION] = accent.name }
    }

    suspend fun setNowPlayingBgStyle(style: NowPlayingBgStyle) {
        context.darkPlayerDataStore.edit { it[Keys.NP_BG_STYLE] = style.name }
    }

    suspend fun setTabOrder(tabs: List<LibraryTab>) {
        context.darkPlayerDataStore.edit { it[Keys.TAB_ORDER] = tabs.joinToString(",") { t -> t.name } }
    }

    suspend fun setTrackSort(option: TrackSortOption, ascending: Boolean) {
        context.darkPlayerDataStore.edit {
            it[Keys.TRACK_SORT] = option.name
            it[Keys.TRACK_SORT_ASC] = ascending
        }
    }

    suspend fun setSkipSilence(enabled: Boolean) {
        context.darkPlayerDataStore.edit { it[Keys.SKIP_SILENCE] = enabled }
    }

    suspend fun setSmartVolume(enabled: Boolean) {
        context.darkPlayerDataStore.edit { it[Keys.SMART_VOLUME] = enabled }
    }

    suspend fun setIgnoreShortClips(enabled: Boolean, thresholdSeconds: Int? = null) {
        context.darkPlayerDataStore.edit {
            it[Keys.IGNORE_SHORT_CLIPS] = enabled
            if (thresholdSeconds != null) it[Keys.SHORT_CLIP_THRESHOLD] = thresholdSeconds
        }
    }

    suspend fun setAutoPauseOnDisconnect(enabled: Boolean) {
        context.darkPlayerDataStore.edit { it[Keys.AUTO_PAUSE_DISCONNECT] = enabled }
    }

    suspend fun setAutoResumeOnReconnect(enabled: Boolean) {
        context.darkPlayerDataStore.edit { it[Keys.AUTO_RESUME_RECONNECT] = enabled }
    }

    suspend fun setShakeToSkip(enabled: Boolean, sensitivity: Float? = null) {
        context.darkPlayerDataStore.edit {
            it[Keys.SHAKE_TO_SKIP] = enabled
            if (sensitivity != null) it[Keys.SHAKE_SENSITIVITY] = sensitivity.coerceIn(1.5f, 4.0f)
        }
    }

    suspend fun setHeadsetActions(
        single: HeadsetClickAction,
        double: HeadsetClickAction,
        triple: HeadsetClickAction
    ) {
        context.darkPlayerDataStore.edit {
            it[Keys.HS_SINGLE] = single.name
            it[Keys.HS_DOUBLE] = double.name
            it[Keys.HS_TRIPLE] = triple.name
        }
    }

    suspend fun setDrivingMode(enabled: Boolean) {
        context.darkPlayerDataStore.edit { it[Keys.DRIVING_MODE] = enabled }
    }

    suspend fun setRamProfile(tier: DeviceRamTier, markSetupComplete: Boolean = true, lightweightOverride: Boolean? = null) {
        context.darkPlayerDataStore.edit {
            it[Keys.RAM_TIER] = tier.name
            if (markSetupComplete) it[Keys.RAM_SETUP_DONE] = true
            it[Keys.LIGHTWEIGHT_MODE] = lightweightOverride ?: tier.defaultLightweight
        }
    }

    suspend fun setLightweightMode(enabled: Boolean) {
        context.darkPlayerDataStore.edit { it[Keys.LIGHTWEIGHT_MODE] = enabled }
    }

    suspend fun updateWrapped(transform: (WrappedConfig) -> WrappedConfig) {
        val current = preferences.first().wrapped
        saveWrapped(transform(current))
    }

    suspend fun saveWrapped(config: WrappedConfig) {
        context.darkPlayerDataStore.edit {
            it[Keys.WRAPPED_CONFIG_JSON] = WrappedConfigJsonCodec.encode(config).toString()
        }
    }

    suspend fun updateStudio(transform: (StudioConfig) -> StudioConfig) {
        val current = preferences.first().studio
        saveStudio(transform(current))
    }

    suspend fun saveStudio(config: StudioConfig) {
        context.darkPlayerDataStore.edit {
            it[Keys.STUDIO_EXT_JSON] = StudioConfigJsonCodec.encode(config).toString()
        }
    }

    suspend fun saveSmartRules(rules: List<SmartPlaylistRule>) {
        context.darkPlayerDataStore.edit {
            it[Keys.SMART_RULES_JSON] = StudioConfigJsonCodec.encodeRules(rules)
        }
    }

    suspend fun pushSettingsHistory(summary: String) {
        val snapshot = exportToJson().toString()
        val existing = settingsHistory.first()
        val next = (existing + SettingsHistoryEntry(System.currentTimeMillis(), summary, snapshot)).takeLast(12)
        context.darkPlayerDataStore.edit {
            it[Keys.SETTINGS_HISTORY_JSON] = StudioConfigJsonCodec.encodeHistory(next)
        }
    }

    suspend fun undoLastSettingChange(): String? {
        val existing = settingsHistory.first()
        val last = existing.lastOrNull() ?: return null
        runCatching { importFromJson(JSONObject(last.previousJson)) }
        context.darkPlayerDataStore.edit {
            it[Keys.SETTINGS_HISTORY_JSON] = StudioConfigJsonCodec.encodeHistory(existing.dropLast(1))
        }
        return last.summary
    }

    /** Serializes all preferences into JSON for full portable backup. */
    suspend fun exportToJson(): JSONObject {
        val prefs = preferences.first()
        return JSONObject().apply {
            put("themeMode", prefs.themeMode.name)
            put("accentOption", prefs.accentOption.name)
            put("npBgStyle", prefs.nowPlayingBgStyle.name)
            put("tabOrder", prefs.tabOrder.joinToString(",") { it.name })
            put("trackSortOption", prefs.trackSortOption.name)
            put("trackSortAscending", prefs.trackSortAscending)
            put("skipSilence", prefs.skipSilence)
            put("smartVolume", prefs.smartVolume)
            put("ignoreShortClips", prefs.ignoreShortClipsEnabled)
            put("shortClipThreshold", prefs.shortClipThresholdSeconds)
            put("autoPause", prefs.autoPauseOnDisconnect)
            put("autoResume", prefs.autoResumeOnReconnect)
            put("shakeToSkip", prefs.shakeToSkipEnabled)
            put("shakeSensitivity", prefs.shakeSensitivity.toDouble())
            put("headsetSingleClick", prefs.headsetSingleClick.name)
            put("headsetDoubleClick", prefs.headsetDoubleClick.name)
            put("headsetTripleClick", prefs.headsetTripleClick.name)
            put("drivingMode", prefs.drivingModeEnabled)
            put("ramTier", prefs.ramTier.name)
            put("ramSetupDone", prefs.hasCompletedRamSetup)
            put("lightweightMode", prefs.lightweightMode)
            put("gestures", JSONObject().apply {
                val g = prefs.gestures
                put("artSwipeLeft", g.artSwipeLeft.name)
                put("artSwipeRight", g.artSwipeRight.name)
                put("artSwipeUp", g.artSwipeUp.name)
                put("artSwipeDown", g.artSwipeDown.name)
                put("artDoubleTap", g.artDoubleTap.name)
                put("artLongPress", g.artLongPress.name)
                put("miniSwipeLeft", g.miniSwipeLeft.name)
                put("miniSwipeRight", g.miniSwipeRight.name)
                put("miniSwipeUp", g.miniSwipeUp.name)
                put("miniSwipeDown", g.miniSwipeDown.name)
                put("miniDoubleTap", g.miniDoubleTap.name)
                put("miniLongPress", g.miniLongPress.name)
            })
            put("smartRules", StudioConfigJsonCodec.encodeRules(smartRules.first()))

            put("dsp", JSONObject().apply {
                val d = prefs.dsp
                put("enabled", d.enabled)
                put("eqMode", d.eqMode.name)
                put("presetName", d.activePresetName)
                put("bands10", DspJsonCodec.encodeFloatList(d.bands10Db))
                put("bands31", DspJsonCodec.encodeFloatList(d.bands31Db))
                put("parametric", DspJsonCodec.encodeParametricBands(d.parametricBands))
                put("preamp", d.preampDb.toDouble())
                put("bass", d.bassDb.toDouble())
                put("treble", d.trebleDb.toDouble())
                put("width", d.stereoWidth.toDouble())
                put("balance", d.balance.toDouble())
                put("mono", d.monoDownmix)
                put("limiter", d.limiterEnabled)
                put("dvc", d.dvcHeadroomEnabled)
                put("rgMode", d.replayGainMode.name)
                put("rgPreamp", d.replayGainPreampDb.toDouble())
                put("speed", d.playbackSpeed.toDouble())
                put("crossfade", d.crossfadeSeconds)
                put("gapless", d.gaplessEnabled)
                put("fadeMs", d.fadeInOutMs)
                put("bufferMs", d.bufferSizeMs)
                put("lrEq", d.independentLrEq)
                put("bands10L", DspJsonCodec.encodeFloatList(d.bands10LeftDb))
                put("bands10R", DspJsonCodec.encodeFloatList(d.bands10RightDb))
                put("bassFreq", d.bassFreqHz.toDouble())
                put("bassQ", d.bassQ.toDouble())
                put("trebleFreq", d.trebleFreqHz.toDouble())
                put("trebleQ", d.trebleQ.toDouble())
                put("smoothTone", d.smoothToneGains)
                put("reverbPreset", d.reverbPreset.name)
                put("reverbWet", d.reverbWet.toDouble())
                put("pitch", d.pitchSemitones.toDouble())
                put("volSteps", d.volumeSteps)
                put("floatPrecision", d.floatPrecisionDsp)
                put("resampler", d.resamplerQuality.name)
                put("dither", d.ditherMode.name)
                put("xfadePauseMs", d.crossfadePauseResumeMs)
                put("xfadeSeekMs", d.crossfadeSeekMs)
                put("playPauseFadeMs", d.playPauseFadeMs)
                put("ext", encodeExtendedDspJson(d))
            })

            put("skin", skinToJson(prefs.skin))
            put("wrapped", WrappedConfigJsonCodec.encode(prefs.wrapped))
            put("studio", StudioConfigJsonCodec.encode(prefs.studio))
        }
    }

    fun skinToJson(s: SkinConfig): JSONObject = JSONObject().apply {
        put("cornerRadius", s.cornerRadiusDp.toDouble())
        put("density", s.densityScale.toDouble())
        put("fontScale", s.fontScale.toDouble())
        put("customHex", s.customAccentHex)
        put("bgUri", s.customBgUri)
        put("bgScope", s.customBgScope.name)
        put("bgBlur", s.bgBlurDp.toDouble())
        put("bgOpacity", s.bgOpacity.toDouble())
        put("bgSaturation", s.bgSaturation.toDouble())
        put("bgDimness", s.bgDimness.toDouble())
        put("bgCrop", s.bgCropMode.name)
        put("blendedMode", s.blendedSkinMode)
        put("materialYouSrc", s.materialYouSource.name)
        put("activeSkinSlot", s.activeSkinSlot)
        put("textColorMode", s.textColorMode.name)
        put("textPrimaryHex", s.customPrimaryTextHex)
        put("textSecondaryHex", s.customSecondaryTextHex)
        put("npScrimOpacity", s.npScrimOpacity.toDouble())
        put("highContrastBoost", s.highContrastTextBoost)
        put("artStyle", s.albumArtStyle.name)
        put("artTransition", s.artTransitionStyle.name)
        put("proButtons", s.proButtonsLayout)
        put("seekbarStyle", s.seekbarStyle.name)
        put("seekbarThick", s.seekbarThicknessDp.toDouble())
        put("seekbarRadius", s.seekbarCornerRadiusDp.toDouble())
        put("iconStyle", s.iconStyle.name)
        put("gridCols", s.gridColumns)
        put("listDensity", s.listDensity.name)
        put("showFormat", s.showFormatBadge)
        put("showBitrate", s.showBitrateInList)
        put("showDuration", s.showDurationInList)
        put("showYear", s.showYearInList)
        put("showPath", s.showPathInList)
        put("showSignalPath", s.showSignalPathBadge)
        put("npBtnOrder", s.npButtonOrder.joinToString(",") { it.name })
        put("npBtnVisible", s.npVisibleButtons.joinToString(",") { it.name })
        put("visualizerMode", s.visualizerMode.name)
        put("vizOpacity", s.visualizerOpacity.toDouble())
        put("vizFade", s.visualizerFade.toDouble())
        put("hiddenTabs", s.hiddenTabs.joinToString(",") { it.name })
        put("folderHierarchy", s.folderHierarchyMode)
        put("lockCard", s.lockScreenCardEnabled)
        put("lockBlur", s.lockScreenBlur)
        put("volKeySkip", s.volumeKeyLongPressSkip)
        put("notifStyle", s.notificationStyle.name)
        put("notifFav", s.notifShowFavorite)
        put("notifSeek", s.notifShowSeekbar)
        put("lyricsFontSp", s.lyricsFontSizeSp.toDouble())
        put("lyricsAlign", s.lyricsAlignment.name)
        put("lyricsOffset", s.lyricsOffsetMs)
        put("widgetTheme", s.widgetTheme.name)
        put("widgetLayout", s.widgetLayout.name)
        put("widgetAlpha", s.widgetAlpha.toDouble())
        put("widgetRadius", s.widgetCornerRadiusDp.toDouble())
        put("widgetAccentHex", s.widgetAccentHex)
        put("autoArt", s.autoDownloadArtwork)
        put("artWifiOnly", s.artworkWifiOnly)
        put("ext", encodeExtendedSkinJson(s))
    }

    fun skinFromJson(s: JSONObject): SkinConfig {
        val hidden = s.optString("hiddenTabs").split(",")
            .mapNotNull { t -> LibraryTab.entries.firstOrNull { it.name == t.trim() } }.toSet()
        return SkinConfig(
            cornerRadiusDp = s.optDouble("cornerRadius", 24.0).toFloat(),
            densityScale = s.optDouble("density", 1.0).toFloat(),
            fontScale = s.optDouble("fontScale", 1.0).toFloat(),
            customAccentHex = s.optString("customHex", ""),
            customBgUri = s.optString("bgUri", ""),
            customBgScope = s.optString("bgScope").enumOrNull<BgImageScope>() ?: BgImageScope.NOW_PLAYING_ONLY,
            bgBlurDp = s.optDouble("bgBlur", 12.0).toFloat(),
            bgOpacity = s.optDouble("bgOpacity", 0.72).toFloat(),
            bgSaturation = s.optDouble("bgSaturation", 1.0).toFloat(),
            bgDimness = s.optDouble("bgDimness", 0.45).toFloat(),
            bgCropMode = s.optString("bgCrop").enumOrNull<BgCropMode>() ?: BgCropMode.FILL,
            blendedSkinMode = s.optBoolean("blendedMode", false),
            materialYouSource = s.optString("materialYouSrc").enumOrNull<MaterialYouSource>() ?: MaterialYouSource.ALBUM_ART,
            activeSkinSlot = s.optInt("activeSkinSlot", 0),
            textColorMode = s.optString("textColorMode").enumOrNull<TextColorMode>() ?: TextColorMode.AUTO,
            customPrimaryTextHex = s.optString("textPrimaryHex", ""),
            customSecondaryTextHex = s.optString("textSecondaryHex", ""),
            npScrimOpacity = s.optDouble("npScrimOpacity", 0.48).toFloat(),
            highContrastTextBoost = s.optBoolean("highContrastBoost", false),
            albumArtStyle = s.optString("artStyle").enumOrNull<AlbumArtStyle>() ?: AlbumArtStyle.ROUNDED_SQUARE,
            artTransitionStyle = s.optString("artTransition").enumOrNull<ArtTransitionStyle>() ?: ArtTransitionStyle.CROSSFADE,
            proButtonsLayout = s.optBoolean("proButtons", false),
            seekbarStyle = s.optString("seekbarStyle").enumOrNull<SeekbarStyle>() ?: SeekbarStyle.THIN_LINE,
            seekbarThicknessDp = s.optDouble("seekbarThick", 6.0).toFloat(),
            seekbarCornerRadiusDp = s.optDouble("seekbarRadius", 8.0).toFloat(),
            iconStyle = s.optString("iconStyle").enumOrNull<IconStyleOption>() ?: IconStyleOption.CLASSIC_ONE_UI,
            gridColumns = s.optInt("gridCols", 2),
            listDensity = s.optString("listDensity").enumOrNull<ListDensityOption>() ?: ListDensityOption.NORMAL,
            showFormatBadge = s.optBoolean("showFormat", true),
            showBitrateInList = s.optBoolean("showBitrate", false),
            showDurationInList = s.optBoolean("showDuration", true),
            showYearInList = s.optBoolean("showYear", false),
            showPathInList = s.optBoolean("showPath", false),
            showSignalPathBadge = s.optBoolean("showSignalPath", true),
            npButtonOrder = NowPlayingActionButton.parseOrder(s.optString("npBtnOrder")),
            npVisibleButtons = NowPlayingActionButton.parseVisible(s.optString("npBtnVisible")),
            visualizerMode = s.optString("visualizerMode").enumOrNull<VisualizerMode>() ?: VisualizerMode.OFF,
            visualizerOpacity = s.optDouble("vizOpacity", 0.55).toFloat(),
            visualizerFade = s.optDouble("vizFade", 0.85).toFloat(),
            hiddenTabs = hidden,
            folderHierarchyMode = s.optBoolean("folderHierarchy", false),
            lockScreenCardEnabled = s.optBoolean("lockCard", false),
            lockScreenBlur = s.optBoolean("lockBlur", true),
            volumeKeyLongPressSkip = s.optBoolean("volKeySkip", false),
            notificationStyle = s.optString("notifStyle").enumOrNull<NotificationStyleOption>() ?: NotificationStyleOption.RICH_SEEKBAR,
            notifShowFavorite = s.optBoolean("notifFav", true),
            notifShowSeekbar = s.optBoolean("notifSeek", true),
            lyricsFontSizeSp = s.optDouble("lyricsFontSp", 19.0).toFloat(),
            lyricsAlignment = s.optString("lyricsAlign").enumOrNull<LyricsAlignment>() ?: LyricsAlignment.CENTER,
            lyricsOffsetMs = s.optInt("lyricsOffset", 0),
            widgetTheme = s.optString("widgetTheme").enumOrNull<WidgetThemeOption>() ?: WidgetThemeOption.DARK,
            widgetLayout = s.optString("widgetLayout").enumOrNull<WidgetLayoutOption>() ?: WidgetLayoutOption.WIDE_CARD,
            widgetAlpha = s.optDouble("widgetAlpha", 0.96).toFloat(),
            widgetCornerRadiusDp = s.optDouble("widgetRadius", 24.0).toFloat(),
            widgetAccentHex = s.optString("widgetAccentHex", ""),
            autoDownloadArtwork = s.optBoolean("autoArt", false),
            artworkWifiOnly = s.optBoolean("artWifiOnly", true)
        ).let { base ->
            s.optJSONObject("ext")?.let { applyExtendedSkinJson(base, it) } ?: base
        }
    }

    suspend fun importFromJson(obj: JSONObject) {
        obj.optString("themeMode").enumOrNull<ThemeModeOption>()?.let { setThemeMode(it) }
        obj.optString("accentOption").enumOrNull<AccentOption>()?.let { setAccentOption(it) }
        obj.optString("npBgStyle").enumOrNull<NowPlayingBgStyle>()?.let { setNowPlayingBgStyle(it) }
        obj.optString("tabOrder").takeIf { it.isNotBlank() }?.let { setTabOrder(LibraryTab.fromStorageString(it)) }
        obj.optString("trackSortOption").enumOrNull<TrackSortOption>()?.let { sortOpt ->
            setTrackSort(sortOpt, obj.optBoolean("trackSortAscending", false))
        }
        if (obj.has("skipSilence")) setSkipSilence(obj.optBoolean("skipSilence"))
        if (obj.has("smartVolume")) setSmartVolume(obj.optBoolean("smartVolume"))
        if (obj.has("ignoreShortClips")) setIgnoreShortClips(obj.optBoolean("ignoreShortClips"), obj.optInt("shortClipThreshold", 30))
        if (obj.has("autoPause")) setAutoPauseOnDisconnect(obj.optBoolean("autoPause", true))
        if (obj.has("autoResume")) setAutoResumeOnReconnect(obj.optBoolean("autoResume", false))
        if (obj.has("shakeToSkip")) setShakeToSkip(obj.optBoolean("shakeToSkip", false), obj.optDouble("shakeSensitivity", 2.4).toFloat())
        if (obj.has("headsetSingleClick") || obj.has("headsetDoubleClick") || obj.has("headsetTripleClick")) {
            val cur = preferences.first()
            setHeadsetActions(
                single = obj.optString("headsetSingleClick").enumOrNull<HeadsetClickAction>() ?: cur.headsetSingleClick,
                double = obj.optString("headsetDoubleClick").enumOrNull<HeadsetClickAction>() ?: cur.headsetDoubleClick,
                triple = obj.optString("headsetTripleClick").enumOrNull<HeadsetClickAction>() ?: cur.headsetTripleClick
            )
        }
        if (obj.has("drivingMode")) setDrivingMode(obj.optBoolean("drivingMode", false))
        obj.optString("ramTier").enumOrNull<DeviceRamTier>()?.let { tier ->
            setRamProfile(
                tier = tier,
                markSetupComplete = obj.optBoolean("ramSetupDone", true),
                lightweightOverride = if (obj.has("lightweightMode")) obj.optBoolean("lightweightMode") else null
            )
        }
        obj.optJSONObject("gestures")?.let { g ->
            val d = GestureMap()
            saveGestures(
                GestureMap(
                    artSwipeLeft = g.optString("artSwipeLeft").enumOrNull<GestureAction>() ?: d.artSwipeLeft,
                    artSwipeRight = g.optString("artSwipeRight").enumOrNull<GestureAction>() ?: d.artSwipeRight,
                    artSwipeUp = g.optString("artSwipeUp").enumOrNull<GestureAction>() ?: d.artSwipeUp,
                    artSwipeDown = g.optString("artSwipeDown").enumOrNull<GestureAction>() ?: d.artSwipeDown,
                    artDoubleTap = g.optString("artDoubleTap").enumOrNull<GestureAction>() ?: d.artDoubleTap,
                    artLongPress = g.optString("artLongPress").enumOrNull<GestureAction>() ?: d.artLongPress,
                    miniSwipeLeft = g.optString("miniSwipeLeft").enumOrNull<GestureAction>() ?: d.miniSwipeLeft,
                    miniSwipeRight = g.optString("miniSwipeRight").enumOrNull<GestureAction>() ?: d.miniSwipeRight,
                    miniSwipeUp = g.optString("miniSwipeUp").enumOrNull<GestureAction>() ?: d.miniSwipeUp,
                    miniSwipeDown = g.optString("miniSwipeDown").enumOrNull<GestureAction>() ?: d.miniSwipeDown,
                    miniDoubleTap = g.optString("miniDoubleTap").enumOrNull<GestureAction>() ?: d.miniDoubleTap,
                    miniLongPress = g.optString("miniLongPress").enumOrNull<GestureAction>() ?: d.miniLongPress
                )
            )
        }
        if (obj.has("smartRules")) {
            saveSmartRules(StudioConfigJsonCodec.decodeRules(obj.optString("smartRules")))
        }

        obj.optJSONObject("dsp")?.let { d ->
            saveDsp(
                DspConfig(
                    enabled = d.optBoolean("enabled", false),
                    eqMode = d.optString("eqMode").enumOrNull<EqMode>() ?: EqMode.GRAPHIC_10,
                    activePresetName = d.optString("presetName", "Flat"),
                    bands10Db = DspJsonCodec.decodeFloatList(d.optString("bands10"), 10),
                    bands31Db = DspJsonCodec.decodeFloatList(d.optString("bands31"), 31),
                    parametricBands = DspJsonCodec.decodeParametricBands(d.optString("parametric")),
                    preampDb = d.optDouble("preamp", 0.0).toFloat(),
                    bassDb = d.optDouble("bass", 0.0).toFloat(),
                    trebleDb = d.optDouble("treble", 0.0).toFloat(),
                    stereoWidth = d.optDouble("width", 0.0).toFloat(),
                    balance = d.optDouble("balance", 0.0).toFloat(),
                    monoDownmix = d.optBoolean("mono", false),
                    limiterEnabled = d.optBoolean("limiter", true),
                    dvcHeadroomEnabled = d.optBoolean("dvc", false),
                    replayGainMode = d.optString("rgMode").enumOrNull<ReplayGainMode>() ?: ReplayGainMode.OFF,
                    replayGainPreampDb = d.optDouble("rgPreamp", 0.0).toFloat(),
                    playbackSpeed = d.optDouble("speed", 1.0).toFloat(),
                    crossfadeSeconds = d.optInt("crossfade", 0),
                    gaplessEnabled = d.optBoolean("gapless", true),
                    fadeInOutMs = d.optInt("fadeMs", 220),
                    bufferSizeMs = d.optInt("bufferMs", 500),
                    independentLrEq = d.optBoolean("lrEq", false),
                    bands10LeftDb = DspJsonCodec.decodeFloatList(d.optString("bands10L"), 10),
                    bands10RightDb = DspJsonCodec.decodeFloatList(d.optString("bands10R"), 10),
                    bassFreqHz = d.optDouble("bassFreq", 80.0).toFloat(),
                    bassQ = d.optDouble("bassQ", 0.7).toFloat(),
                    trebleFreqHz = d.optDouble("trebleFreq", 10000.0).toFloat(),
                    trebleQ = d.optDouble("trebleQ", 0.7).toFloat(),
                    smoothToneGains = d.optBoolean("smoothTone", true),
                    reverbPreset = d.optString("reverbPreset").enumOrNull<ReverbPreset>() ?: ReverbPreset.OFF,
                    reverbWet = d.optDouble("reverbWet", 0.25).toFloat(),
                    pitchSemitones = d.optDouble("pitch", 0.0).toFloat(),
                    volumeSteps = d.optInt("volSteps", 30),
                    floatPrecisionDsp = d.optBoolean("floatPrecision", true),
                    resamplerQuality = d.optString("resampler").enumOrNull<ResamplerQuality>() ?: ResamplerQuality.HIGH_PRECISION,
                    ditherMode = d.optString("dither").enumOrNull<DitherMode>() ?: DitherMode.TRIANGULAR,
                    crossfadePauseResumeMs = d.optInt("xfadePauseMs", 220),
                    crossfadeSeekMs = d.optInt("xfadeSeekMs", 90),
                    playPauseFadeMs = d.optInt("playPauseFadeMs", 220)
                ).let { base ->
                    d.optJSONObject("ext")?.let { applyExtendedDspJson(base, it) } ?: base
                }
            )
        }

        obj.optJSONObject("skin")?.let { s ->
            saveSkin(skinFromJson(s))
        }

        obj.optJSONObject("wrapped")?.let { w ->
            saveWrapped(WrappedConfigJsonCodec.decode(w))
        }

        obj.optJSONObject("studio")?.let { st ->
            saveStudio(StudioConfigJsonCodec.decode(st))
        }
    }

    private fun encodeExtendedDspJson(d: DspConfig): JSONObject = JSONObject().apply {
        put("vinylCrackle", d.vinylCrackleAmount.toDouble())
        put("crossfeed", d.crossfeedAmount.toDouble())
        put("tubeWarmth", d.tubeWarmth.toDouble())
        put("loudnessContour", d.loudnessContourEnabled)
        put("ambientType", d.ambientMixType.name)
        put("ambientVol", d.ambientMixVolume.toDouble())
        put("vocalMode", d.vocalMode.name)
        put("vocalAmt", d.vocalAmount.toDouble())
        put("nightComp", d.nightCompressorEnabled)
        put("nightCompAmt", d.nightCompressorAmount.toDouble())
        put("logFade", d.logarithmicFadeEnabled)
        put("earProt", d.earProtectionEnabled)
        put("earProtMin", d.earProtectionLimitMin)
        put("navDuck", d.navDuckingPercent)
        put("silTrim", d.silenceTrimmerEnabled)
        put("bpmXfade", d.bpmCrossfadeEnabled)
        put("genreStage", d.perGenreStageEnabled)
        put("usbDacExcl", d.usbDacExclusiveEnabled)
        put("xfadeCurve", d.crossfadeCurve.name)
        put("pureDirect", d.pureDirectBypass)
        put("autoHeadroom", d.autoHeadroomEnabled)
    }

    private fun applyExtendedDspJson(base: DspConfig, e: JSONObject): DspConfig = base.copy(
        vinylCrackleAmount = e.optDouble("vinylCrackle", base.vinylCrackleAmount.toDouble()).toFloat().coerceIn(0f, 1f),
        crossfeedAmount = e.optDouble("crossfeed", base.crossfeedAmount.toDouble()).toFloat().coerceIn(0f, 1f),
        tubeWarmth = e.optDouble("tubeWarmth", base.tubeWarmth.toDouble()).toFloat().coerceIn(0f, 1f),
        loudnessContourEnabled = e.optBoolean("loudnessContour", base.loudnessContourEnabled),
        ambientMixType = e.optString("ambientType").enumOrNull<AmbientSoundType>() ?: base.ambientMixType,
        ambientMixVolume = e.optDouble("ambientVol", base.ambientMixVolume.toDouble()).toFloat().coerceIn(0f, 1f),
        vocalMode = e.optString("vocalMode").enumOrNull<VocalProcessMode>() ?: base.vocalMode,
        vocalAmount = e.optDouble("vocalAmt", base.vocalAmount.toDouble()).toFloat().coerceIn(0f, 1f),
        nightCompressorEnabled = e.optBoolean("nightComp", base.nightCompressorEnabled),
        nightCompressorAmount = e.optDouble("nightCompAmt", base.nightCompressorAmount.toDouble()).toFloat().coerceIn(0f, 1f),
        logarithmicFadeEnabled = e.optBoolean("logFade", base.logarithmicFadeEnabled),
        earProtectionEnabled = e.optBoolean("earProt", base.earProtectionEnabled),
        earProtectionLimitMin = e.optInt("earProtMin", base.earProtectionLimitMin).coerceIn(15, 240),
        navDuckingPercent = e.optInt("navDuck", base.navDuckingPercent).coerceIn(0, 100),
        silenceTrimmerEnabled = e.optBoolean("silTrim", base.silenceTrimmerEnabled),
        bpmCrossfadeEnabled = e.optBoolean("bpmXfade", base.bpmCrossfadeEnabled),
        perGenreStageEnabled = e.optBoolean("genreStage", base.perGenreStageEnabled),
        usbDacExclusiveEnabled = e.optBoolean("usbDacExcl", base.usbDacExclusiveEnabled),
        crossfadeCurve = e.optString("xfadeCurve").enumOrNull<CrossfadeCurve>() ?: base.crossfadeCurve,
        pureDirectBypass = e.optBoolean("pureDirect", base.pureDirectBypass),
        autoHeadroomEnabled = e.optBoolean("autoHeadroom", base.autoHeadroomEnabled)
    )

    private fun encodeExtendedSkinJson(s: SkinConfig): JSONObject = JSONObject().apply {
        put("bgContrast", s.bgContrast.toDouble())
        put("surfaceStyle", s.surfaceElevationStyle.name)
        put("fontFamily", s.appFontFamily.name)
        put("sysBarTint", s.systemBarTintMode.name)
        put("npLayout", s.npLayoutPreset.name)
        put("vinylRpm", s.vinylRpm.name)
        put("vinylDecel", s.vinylPauseDeceleration)
        put("artGlow", s.artShadowGlow.toDouble())
        put("waveSmooth", s.waveformSmoothing.toDouble())
        put("waveDetail", s.waveformDetail)
        put("waveAccent", s.waveformPlayedAccent)
        put("thumbStyle", s.seekbarThumbStyle.name)
        put("playShape", s.playButtonShape.name)
        put("playScale", s.playButtonScale.toDouble())
        put("badgeSr", s.showSampleRateBadge)
        put("badgeBd", s.showBitDepthBadge)
        put("badgeTrk", s.showTrackNumberBadge)
        put("marquee", s.titleMarqueeMode.name)
        put("keepOn", s.keepScreenOnMode.name)
        put("miniStyle", s.miniPlayerStyle.name)
        put("miniMargin", s.miniPlayerBottomMarginDp.toDouble())
        put("miniProg", s.miniProgressPosition.name)
        put("miniFav", s.miniShowFavorite)
        put("miniPrev", s.miniShowPrev)
        put("miniNext", s.miniShowNext)
        put("navMode", s.navLayoutMode.name)
        put("hdrMode", s.headerCollapseMode.name)
        put("startScr", s.startupScreen.name)
        put("lastTab", s.lastActiveTab.name)
        put("fastScr", s.fastScrollStyle.name)
        put("searchPos", s.searchBarPlacement.name)
        put("backBeh", s.backBehavior.name)
        put("colsAlb", s.albumGridColumns)
        put("colsArt", s.artistGridColumns)
        put("colsGen", s.genreGridColumns)
        put("colsFol", s.folderGridColumns)
        put("thumbShape", s.thumbnailShape.name)
        put("subFmt", s.subtitleFormat.name)
        put("minSizeKb", s.minFileSizeKb)
        put("ignArt", s.ignoreArticlePrefixes)
        put("multiArt", s.multiArtistDelimiters)
        put("smartLim", s.smartPlaylistLimit)
        put("smartNever", s.smartIncludeNeverPlayed)
        put("tapQueue", s.trackTapQueueRule.name)
        put("swipeDp", s.swipeThresholdDp.toDouble())
        put("pocketGuard", s.shakePocketGuard)
        put("btDelay", s.btReconnectDelaySec)
        put("notifWavy", s.notifWavySeekbar)
        put("notifPrevNext", s.notifShowPrevNext)
        put("autoDrive", s.autoLaunchDrivingOnCarBt)
        put("sleepFade", s.sleepFadeOutSec)
        put("sleepShake", s.sleepShakeToExtend)
        put("lyrSpace", s.lyricsLineSpacing.toDouble())
        put("lyrDim", s.lyricsInactiveDimness.toDouble())
        put("artPhoto", s.artistPhotoFetchEnabled)
        put("artPhotoRes", s.artistPhotoResolution.name)
        put("watchdog", s.folderWatchdogEnabled)
    }

    private fun applyExtendedSkinJson(base: SkinConfig, e: JSONObject): SkinConfig = base.copy(
        bgContrast = e.optDouble("bgContrast", 1.0).toFloat().coerceIn(0.6f, 1.8f),
        surfaceElevationStyle = e.optString("surfaceStyle").enumOrNull<SurfaceElevationStyle>() ?: base.surfaceElevationStyle,
        appFontFamily = e.optString("fontFamily").enumOrNull<AppFontFamily>() ?: base.appFontFamily,
        systemBarTintMode = e.optString("sysBarTint").enumOrNull<SystemBarTintMode>() ?: base.systemBarTintMode,
        npLayoutPreset = e.optString("npLayout").enumOrNull<NowPlayingLayoutPreset>() ?: base.npLayoutPreset,
        vinylRpm = e.optString("vinylRpm").enumOrNull<VinylRpm>() ?: base.vinylRpm,
        vinylPauseDeceleration = e.optBoolean("vinylDecel", base.vinylPauseDeceleration),
        artShadowGlow = e.optDouble("artGlow", 0.45).toFloat().coerceIn(0f, 1f),
        waveformSmoothing = e.optDouble("waveSmooth", 0.6).toFloat().coerceIn(0f, 1f),
        waveformDetail = e.optInt("waveDetail", base.waveformDetail).coerceIn(24, 96),
        waveformPlayedAccent = e.optBoolean("waveAccent", base.waveformPlayedAccent),
        seekbarThumbStyle = e.optString("thumbStyle").enumOrNull<SeekbarThumbStyle>() ?: base.seekbarThumbStyle,
        playButtonShape = e.optString("playShape").enumOrNull<PlayButtonShape>() ?: base.playButtonShape,
        playButtonScale = e.optDouble("playScale", 1.0).toFloat().coerceIn(0.8f, 1.3f),
        showSampleRateBadge = e.optBoolean("badgeSr", base.showSampleRateBadge),
        showBitDepthBadge = e.optBoolean("badgeBd", base.showBitDepthBadge),
        showTrackNumberBadge = e.optBoolean("badgeTrk", base.showTrackNumberBadge),
        titleMarqueeMode = e.optString("marquee").enumOrNull<TitleMarqueeMode>() ?: base.titleMarqueeMode,
        keepScreenOnMode = e.optString("keepOn").enumOrNull<KeepScreenOnMode>() ?: base.keepScreenOnMode,
        miniPlayerStyle = e.optString("miniStyle").enumOrNull<MiniPlayerStyle>() ?: base.miniPlayerStyle,
        miniPlayerBottomMarginDp = e.optDouble("miniMargin", 8.0).toFloat().coerceIn(0f, 32f),
        miniProgressPosition = e.optString("miniProg").enumOrNull<MiniProgressPosition>() ?: base.miniProgressPosition,
        miniShowFavorite = e.optBoolean("miniFav", base.miniShowFavorite),
        miniShowPrev = e.optBoolean("miniPrev", base.miniShowPrev),
        miniShowNext = e.optBoolean("miniNext", base.miniShowNext),
        navLayoutMode = e.optString("navMode").enumOrNull<NavLayoutMode>() ?: base.navLayoutMode,
        headerCollapseMode = e.optString("hdrMode").enumOrNull<HeaderCollapseMode>() ?: base.headerCollapseMode,
        startupScreen = e.optString("startScr").enumOrNull<StartupScreenOption>() ?: base.startupScreen,
        lastActiveTab = e.optString("lastTab").enumOrNull<LibraryTab>() ?: base.lastActiveTab,
        fastScrollStyle = e.optString("fastScr").enumOrNull<FastScrollStyle>() ?: base.fastScrollStyle,
        searchBarPlacement = e.optString("searchPos").enumOrNull<SearchBarPlacement>() ?: base.searchBarPlacement,
        backBehavior = e.optString("backBeh").enumOrNull<BackBehaviorOption>() ?: base.backBehavior,
        albumGridColumns = e.optInt("colsAlb", base.albumGridColumns).coerceIn(2, 4),
        artistGridColumns = e.optInt("colsArt", base.artistGridColumns).coerceIn(2, 4),
        genreGridColumns = e.optInt("colsGen", base.genreGridColumns).coerceIn(2, 4),
        folderGridColumns = e.optInt("colsFol", base.folderGridColumns).coerceIn(2, 4),
        thumbnailShape = e.optString("thumbShape").enumOrNull<ThumbnailShape>() ?: base.thumbnailShape,
        subtitleFormat = e.optString("subFmt").enumOrNull<SubtitleFormatOption>() ?: base.subtitleFormat,
        minFileSizeKb = e.optInt("minSizeKb", base.minFileSizeKb).coerceIn(0, 2048),
        ignoreArticlePrefixes = e.optBoolean("ignArt", base.ignoreArticlePrefixes),
        multiArtistDelimiters = e.optString("multiArt", base.multiArtistDelimiters),
        smartPlaylistLimit = e.optInt("smartLim", base.smartPlaylistLimit).coerceIn(10, 200),
        smartIncludeNeverPlayed = e.optBoolean("smartNever", base.smartIncludeNeverPlayed),
        trackTapQueueRule = e.optString("tapQueue").enumOrNull<TrackTapQueueRule>() ?: base.trackTapQueueRule,
        swipeThresholdDp = e.optDouble("swipeDp", 64.0).toFloat().coerceIn(32f, 120f),
        shakePocketGuard = e.optBoolean("pocketGuard", base.shakePocketGuard),
        btReconnectDelaySec = e.optInt("btDelay", base.btReconnectDelaySec).coerceIn(0, 5),
        notifWavySeekbar = e.optBoolean("notifWavy", base.notifWavySeekbar),
        notifShowPrevNext = e.optBoolean("notifPrevNext", base.notifShowPrevNext),
        autoLaunchDrivingOnCarBt = e.optBoolean("autoDrive", base.autoLaunchDrivingOnCarBt),
        sleepFadeOutSec = e.optInt("sleepFade", base.sleepFadeOutSec).coerceIn(5, 60),
        sleepShakeToExtend = e.optBoolean("sleepShake", base.sleepShakeToExtend),
        lyricsLineSpacing = e.optDouble("lyrSpace", 1.35).toFloat().coerceIn(1.0f, 2.2f),
        lyricsInactiveDimness = e.optDouble("lyrDim", 0.72).toFloat().coerceIn(0.35f, 0.95f),
        artistPhotoFetchEnabled = e.optBoolean("artPhoto", base.artistPhotoFetchEnabled),
        artistPhotoResolution = e.optString("artPhotoRes").enumOrNull<ArtistPhotoResolution>() ?: base.artistPhotoResolution,
        folderWatchdogEnabled = e.optBoolean("watchdog", base.folderWatchdogEnabled)
    )

    private inline fun <reified T : Enum<T>> String.enumOrNull(): T? =
        enumValues<T>().firstOrNull { it.name == this }
}
