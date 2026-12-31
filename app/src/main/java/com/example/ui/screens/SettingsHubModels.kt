package com.example.ui.screens

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.Equalizer
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.Lyrics
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material.icons.rounded.ViewCarousel
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import com.example.domain.model.PRO_CUSTOMIZATION_CATALOG
import com.example.domain.model.ProOptionGroup

enum class SettingsMenuId(
    val number: Int,
    val title: String,
    val summary: String,
    val featureCount: Int,
    val icon: ImageVector,
    val badgeColor: Color
) {
    LOOK_THEME(
        number = 1,
        title = "Appearance",
        summary = "Theme, colors, icons & fonts",
        featureCount = 16,
        icon = Icons.Rounded.Palette,
        badgeColor = Color(0xFF3B82F6)
    ),
    NOW_PLAYING(
        number = 2,
        title = "Now Playing",
        summary = "Layout, landscape & visualizer",
        featureCount = 16,
        icon = Icons.Rounded.Album,
        badgeColor = Color(0xFF8B5CF6)
    ),
    MINI_NAV(
        number = 3,
        title = "Navigation",
        summary = "Mini player, tabs & startup",
        featureCount = 12,
        icon = Icons.Rounded.ViewCarousel,
        badgeColor = Color(0xFF0EA5E9)
    ),
    LIBRARY_GRID(
        number = 4,
        title = "Library",
        summary = "Grids, density & smart filters",
        featureCount = 13,
        icon = Icons.Rounded.LibraryMusic,
        badgeColor = Color(0xFF10B981)
    ),
    AUDIO_DSP(
        number = 5,
        title = "Audio & Equalizer",
        summary = "EQ, volume boost & DSP",
        featureCount = 17,
        icon = Icons.Rounded.Equalizer,
        badgeColor = Color(0xFFF59E0B)
    ),
    GESTURES_HW(
        number = 6,
        title = "Gestures & Hardware",
        summary = "Swipes, headset & notifications",
        featureCount = 11,
        icon = Icons.Rounded.TouchApp,
        badgeColor = Color(0xFFEC4899)
    ),
    LYRICS_TAGS(
        number = 7,
        title = "Lyrics & Tags",
        summary = "Sync, artwork & playlists",
        featureCount = 8,
        icon = Icons.Rounded.Lyrics,
        badgeColor = Color(0xFF14B8A6)
    ),
    PERF_BACKUP(
        number = 8,
        title = "System & Backup",
        summary = "Performance, cache & restore",
        featureCount = 7,
        icon = Icons.Rounded.Speed,
        badgeColor = Color(0xFF6366F1)
    )
}

@Immutable
data class SettingsSearchEntry(
    val id: String,
    val featureNumber: Int,
    val menu: SettingsMenuId,
    val title: String,
    val subtitle: String,
    val keywords: String
)

/** Complete 100-feature real-time search index across all 8 One UI Settings menus. */
val SETTINGS_SEARCH_INDEX: List<SettingsSearchEntry> = listOf(
    // Menu 1: Look, Theme & Background Studio (1–16)
    SettingsSearchEntry("m1_theme_mode", 1, SettingsMenuId.LOOK_THEME, "Theme Mode", "System, Crisp Light, One UI Charcoal, AMOLED", "theme dark light amoled charcoal system"),
    SettingsSearchEntry("m1_bg_picker", 2, SettingsMenuId.LOOK_THEME, "Custom Background Image", "Pick gallery wallpaper with persistent copy", "gallery wallpaper background image photo picker"),
    SettingsSearchEntry("m1_bg_crop", 3, SettingsMenuId.LOOK_THEME, "Background Crop & Scale", "Fill, Fit Center, Pan/Parallax, Top-Aligned, Tile", "crop scale fill fit parallax top aligned tile"),
    SettingsSearchEntry("m1_bg_blur", 4, SettingsMenuId.LOOK_THEME, "Background Blur Radius", "0dp sharp to 40dp frosted glass", "blur radius frosted glass wallpaper"),
    SettingsSearchEntry("m1_bg_dim", 5, SettingsMenuId.LOOK_THEME, "Background Dimness & Scrim", "0%–90% overlay tint for text readability", "dimness scrim overlay opacity dark tint"),
    SettingsSearchEntry("m1_bg_sat_con", 6, SettingsMenuId.LOOK_THEME, "Background Saturation & Contrast", "Vibrancy and contrast adjustments", "saturation contrast vibrancy wallpaper"),
    SettingsSearchEntry("m1_np_backdrop", 7, SettingsMenuId.LOOK_THEME, "Now Playing Backdrop Source", "Blurred art, gallery, animated mesh, blended, solid", "backdrop source blurred art mesh blended solid"),
    SettingsSearchEntry("m1_accent", 8, SettingsMenuId.LOOK_THEME, "Accent Color Studio", "One UI presets, HEX picker, Material You / art", "accent color hex blue violet emerald crimson material you dynamic"),
    SettingsSearchEntry("m1_text_readability", 9, SettingsMenuId.LOOK_THEME, "Text & Readability (WCAG AA)", "Auto 4.5:1, presets, custom HEX, scrim & boost", "text color readability contrast wcag white black hex boost scrim"),
    SettingsSearchEntry("m1_corner_radius", 10, SettingsMenuId.LOOK_THEME, "Card Corner Roundness", "4dp crisp to 30dp soft One UI corners", "corner radius roundness cards shape"),
    SettingsSearchEntry("m1_surface_style", 11, SettingsMenuId.LOOK_THEME, "Surface & Elevation Style", "Flat AMOLED, Elevated One UI, Glassmorphism", "surface elevation flat amoled glass glassmorphism"),
    SettingsSearchEntry("m1_icon_style", 12, SettingsMenuId.LOOK_THEME, "Icon Style", "Classic One UI, Minimal Outline, Bold Solid", "icon style outline solid classic"),
    SettingsSearchEntry("m1_font_family", 13, SettingsMenuId.LOOK_THEME, "Custom Font Family", "One UI Sans, Geometric Modern, Monospace, Serif", "font family typography sans mono serif jakarta playfair"),
    SettingsSearchEntry("m1_density_scale", 14, SettingsMenuId.LOOK_THEME, "UI Density & Font Scale", "Compact spacing and text scaling", "density font scale size typography"),
    SettingsSearchEntry("m1_sys_bar_tint", 15, SettingsMenuId.LOOK_THEME, "Status & Nav Bar Tint", "Auto, Transparent, or Solid bar chrome", "status bar navigation bar tint chrome transparent solid"),
    SettingsSearchEntry("m1_skin_slots", 16, SettingsMenuId.LOOK_THEME, "Saved Skin Slots", "Save, load, and delete custom theme snapshots", "skin slot preset save load snapshot"),
    SettingsSearchEntry("m1_visual_comfort", 105, SettingsMenuId.LOOK_THEME, "Visual Comfort & Color-Blind", "Mesh drift, sunset shift, OLED guard, collages & color-blind modes", "mesh gradient sunset amber oled burn in collage mosaic color blind protanopia deuteranopia tritanopia"),
    SettingsSearchEntry("m1_launcher_icon", 114, SettingsMenuId.LOOK_THEME, "App Icon & Theme Icons", "Switch 4 One UI Dark launcher icons and internal icon packs", "app icon launcher alias one ui amoled titanium crimson vinyl pack"),

    // Menu 2: Now Playing Screen & Visualizer (17–32)
    SettingsSearchEntry("m2_decks_physics", 106, SettingsMenuId.NOW_PLAYING, "Deck Skins, Haptics & Stand Mode", "Cassette, Walkman, CD jewel-case, 3D tilt, sleeve flip & clock stand", "cassette walkman cd jewel case parallax tilt lyric flip haptics beat pulse pocket guard desk clock stand"),
    SettingsSearchEntry("m2_orientation_split", 115, SettingsMenuId.NOW_PLAYING, "Orientation & Landscape Split View", "Rotation lock, morph/elastic transition, swap panes, split ratio & tabs", "orientation rotation lock portrait landscape split ratio swap panes lyrics queue"),
    SettingsSearchEntry("m2_landscape_studio", 121, SettingsMenuId.NOW_PLAYING, "Horizontal Library & Preview", "Split ratio (60/40–70/30), swap sides, preview density, artwork scale, zoom animation, parallax, tabs & immersive mode", "horizontal landscape split preview ratio swap 60 40 70 30 50 55 65 density compact minimal artwork scale zoom animation slide fade parallax visualizer seekbar boost pill immersive tabs header"),
    SettingsSearchEntry("m2_layout_preset", 17, SettingsMenuId.NOW_PLAYING, "Now Playing Layout Preset", "Standard, Compact, Edge-to-Edge, Split Landscape", "layout preset standard compact edge split landscape tablet"),
    SettingsSearchEntry("m2_art_style", 18, SettingsMenuId.NOW_PLAYING, "Album Art Style", "Rounded Square, Edge-to-Edge, Circular Vinyl, Compact", "album art style rounded vinyl square compact"),
    SettingsSearchEntry("m2_vinyl", 19, SettingsMenuId.NOW_PLAYING, "Vinyl RPM & Pause Deceleration", "33⅓ / 45 RPM spin speed and smooth coast", "vinyl rpm 33 45 spin deceleration pause"),
    SettingsSearchEntry("m2_art_glow", 20, SettingsMenuId.NOW_PLAYING, "Album Art Shadow Glow", "Independent ambient drop-shadow intensity", "shadow glow depth album art"),
    SettingsSearchEntry("m2_art_transition", 21, SettingsMenuId.NOW_PLAYING, "Art Swipe Animation", "Crossfade, Slide, Scale, Cube Rotate, None", "transition animation crossfade slide scale cube rotate"),
    SettingsSearchEntry("m2_seekbar_style", 22, SettingsMenuId.NOW_PLAYING, "Seekbar Style", "Thin Samsung, Thick Rounded, Waveform, Segmented", "seekbar style thin thick waveform segmented"),
    SettingsSearchEntry("m2_waveform", 23, SettingsMenuId.NOW_PLAYING, "Waveform Detail & Smoothing", "Bar count, smoothing, and accent fill", "waveform detail smoothing accent bars"),
    SettingsSearchEntry("m2_seekbar_thumb", 24, SettingsMenuId.NOW_PLAYING, "Seekbar Thumb Style", "Hidden, Dot, Vertical Pill, Glowing Ring", "thumb handle dot pill glowing ring seekbar"),
    SettingsSearchEntry("m2_play_button", 25, SettingsMenuId.NOW_PLAYING, "Play/Pause Shape & Size", "Circle, Squircle, Pill, Outline Ring + scale", "play pause button shape size circle squircle pill"),
    SettingsSearchEntry("m2_action_buttons", 26, SettingsMenuId.NOW_PLAYING, "Action Bar Buttons", "Show, hide, and reorder quick controls", "action bar buttons order favorite playlist volume lyrics eq"),
    SettingsSearchEntry("m2_meta_badges", 27, SettingsMenuId.NOW_PLAYING, "Metadata Badges", "Format, Sample Rate, Bit Depth, Signal Path, Track #", "badges flac sample rate bit depth track signal path"),
    SettingsSearchEntry("m2_marquee", 28, SettingsMenuId.NOW_PLAYING, "Title Marquee Behavior", "Always scroll, while playing, or static", "marquee title scroll ellipsis"),
    SettingsSearchEntry("m2_visualizer_mode", 29, SettingsMenuId.NOW_PLAYING, "Visualizer Mode", "Off, Edge Glow, Bars, Circular Wave, Particles, Milkdrop", "visualizer edge glow bars circular wave particles milkdrop"),
    SettingsSearchEntry("m2_viz_opacity", 30, SettingsMenuId.NOW_PLAYING, "Visualizer Opacity & Fade", "Tune intensity and decay smoothness", "visualizer opacity fade intensity"),
    SettingsSearchEntry("m2_pro_buttons", 31, SettingsMenuId.NOW_PLAYING, "Pro Transport Buttons", "Extra skip ±10s and quick controls layout", "pro buttons transport skip 10s"),
    SettingsSearchEntry("m2_keep_screen", 32, SettingsMenuId.NOW_PLAYING, "Keep Screen On", "System default, while charging, or always on", "keep screen on awake charging"),

    // Menu 3: Mini Player & Navigation Layout (33–44)
    SettingsSearchEntry("m3_mini_style", 33, SettingsMenuId.MINI_NAV, "Mini Player Style", "Docked Pill, Full-Width, Floating Glass", "mini player style docked pill full width floating glass"),
    SettingsSearchEntry("m3_mini_margin", 34, SettingsMenuId.MINI_NAV, "Mini Player Bottom Margin", "Spacing above bottom navigation bar", "mini player margin bottom float"),
    SettingsSearchEntry("m3_mini_progress", 35, SettingsMenuId.MINI_NAV, "Mini Progress Position", "Top edge, bottom edge, circular ring, hidden", "mini progress bar position top bottom circular ring"),
    SettingsSearchEntry("m3_mini_buttons", 36, SettingsMenuId.MINI_NAV, "Mini Player Buttons", "Toggle Prev, Next, and Favorite buttons", "mini player buttons favorite prev next"),
    SettingsSearchEntry("m3_tabs_order", 37, SettingsMenuId.MINI_NAV, "Tab Order & Visibility", "Reorder tabs and show/hide Favorites to Composers", "tabs order reorder visibility hide show composers"),
    SettingsSearchEntry("m3_composers_tab", 38, SettingsMenuId.MINI_NAV, "Composers Tab", "Enable dedicated Composers grouping tab", "composers tab library"),
    SettingsSearchEntry("m3_nav_mode", 39, SettingsMenuId.MINI_NAV, "Navigation Layout", "Top scrollable tabs or Bottom icon bar", "navigation layout top tabs bottom bar icon"),
    SettingsSearchEntry("m3_header_mode", 40, SettingsMenuId.MINI_NAV, "Header Behavior", "Expandable One UI, Fixed compact, Auto-hide", "header collapse expandable fixed auto hide"),
    SettingsSearchEntry("m3_startup_screen", 41, SettingsMenuId.MINI_NAV, "Startup Screen", "Tracks, Last Tab, Playlists, or Now Playing", "startup screen launch default tab"),
    SettingsSearchEntry("m3_fast_scroll", 42, SettingsMenuId.MINI_NAV, "Fast-Scroll Index Style", "Letter bubble, slim line, or hidden", "fast scroll alphabet bubble line index"),
    SettingsSearchEntry("m3_search_pos", 43, SettingsMenuId.MINI_NAV, "Search Bar Placement", "Top bar icon, persistent bar, or pull-down", "search bar placement icon persistent pull down"),
    SettingsSearchEntry("m3_back_behavior", 44, SettingsMenuId.MINI_NAV, "Back Button Behavior", "Home tab then exit, exit direct, or minimize", "back button exit minimize home"),
    SettingsSearchEntry("m3_micro_controls", 110, SettingsMenuId.MINI_NAV, "One-Handed & Micro-Controls", "Tab style, scroller handedness, remaining time, bookmark dots & indicator", "tab style icon text left right handed scroller remaining time countdown chapter bookmark dot button glow eq indicator"),

    // Menu 4: Library Lists, Grids & Smart Filters (45–57)
    SettingsSearchEntry("m4_album_cols", 45, SettingsMenuId.LIBRARY_GRID, "Albums Grid Columns", "2 to 4 columns with pinch-to-zoom", "albums grid columns pinch zoom"),
    SettingsSearchEntry("m4_artist_cols", 46, SettingsMenuId.LIBRARY_GRID, "Artists Grid Columns", "2 to 4 columns independently", "artists grid columns"),
    SettingsSearchEntry("m4_genre_folder_cols", 47, SettingsMenuId.LIBRARY_GRID, "Genres & Folders Columns", "Independent grid density for browsing", "genres folders grid columns"),
    SettingsSearchEntry("m4_thumb_shape", 48, SettingsMenuId.LIBRARY_GRID, "Thumbnail Shape", "Rounded, Circle, or Sharp cover thumbnails", "thumbnail shape rounded circle sharp"),
    SettingsSearchEntry("m4_list_density", 49, SettingsMenuId.LIBRARY_GRID, "List Row Density", "Compact, Normal, or Spacious row heights", "list density compact normal spacious"),
    SettingsSearchEntry("m4_subtitle_fmt", 50, SettingsMenuId.LIBRARY_GRID, "Row Subtitle Format", "Artist•Album, Artist, Artist•Year, Artist•Format", "subtitle format artist album year bitrate"),
    SettingsSearchEntry("m4_row_badges", 51, SettingsMenuId.LIBRARY_GRID, "Track Row Metadata Badges", "Format, bitrate, duration, year, file path", "badges format bitrate duration year path"),
    SettingsSearchEntry("m4_min_duration", 52, SettingsMenuId.LIBRARY_GRID, "Minimum Track Duration", "Ignore short clips and ringtones (0–120s)", "short clips ringtones minimum duration ignore"),
    SettingsSearchEntry("m4_min_size", 53, SettingsMenuId.LIBRARY_GRID, "Minimum File Size", "Skip tiny notifications (0KB–2MB)", "file size minimum filter kb mb"),
    SettingsSearchEntry("m4_folder_tree", 54, SettingsMenuId.LIBRARY_GRID, "Hierarchical Folder Tree", "Browse nested folders with parent navigation", "folder hierarchy tree nested saf"),
    SettingsSearchEntry("m4_article_prefix", 55, SettingsMenuId.LIBRARY_GRID, "Ignore Article Prefixes", "Sort 'The', 'A', 'An' by main title/artist", "article prefix the a an sort"),
    SettingsSearchEntry("m4_multi_artist", 56, SettingsMenuId.LIBRARY_GRID, "Multi-Artist Delimiters", "Split collaborations on comma, semicolon, slash", "multi artist delimiter split collaboration"),
    SettingsSearchEntry("m4_smart_queue", 57, SettingsMenuId.LIBRARY_GRID, "Smart Rules & Queue Tap", "Playlist limit, Never Played, tap queue rule", "smart playlist limit never played queue tap play single append"),
    SettingsSearchEntry("m4_library_tools", 107, SettingsMenuId.LIBRARY_GRID, "Library Audit, Duplicates & Storage", "Lossless/hi-res audit, duplicate finder, missing files, ReplayGain & m3u8 mirror", "lossless hi res audit duplicate finder broken missing file scanner storage analyzer replaygain m3u8 backup multi disc bpm"),
    SettingsSearchEntry("m4_smart_rules", 108, SettingsMenuId.LIBRARY_GRID, "Custom Smart Playlist Rule Builder", "Combine genre, play count, lossless rules into dynamic mixes", "smart playlist rule builder genre lossless dynamic mix"),
    SettingsSearchEntry("m4_trash_bin", 109, SettingsMenuId.LIBRARY_GRID, "Trash Bin Soft-Delete Recovery", "Safely restore removed duplicates or clear trash", "trash bin soft delete recover restore"),

    // Menu 5: Audio Engine, Equalizer & DSP (58–74)
    SettingsSearchEntry("m5_eq_deck", 58, SettingsMenuId.AUDIO_DSP, "Interactive Equalizer Deck", "5/10/15/31/32-band Graphic & 64-band Parametric", "equalizer eq bands graphic parametric open deck"),
    SettingsSearchEntry("m5_autoeq", 59, SettingsMenuId.AUDIO_DSP, "AutoEq Presets & Import", "Built-in headphone targets & .txt import", "autoeq headphone target txt import harman sony"),
    SettingsSearchEntry("m5_lr_eq", 60, SettingsMenuId.AUDIO_DSP, "Independent L/R EQ Banks", "Separate Left and Right channel curves", "independent left right eq channel balance"),
    SettingsSearchEntry("m5_tone", 61, SettingsMenuId.AUDIO_DSP, "Bass & Treble Tone Deck", "Center frequency, Q factor & smooth gains", "bass treble tone freq q smooth gains"),
    SettingsSearchEntry("m5_preamp_lim", 62, SettingsMenuId.AUDIO_DSP, "Preamp & Soft Limiter", "Prevent digital clipping with peak protection", "preamp limiter clipping overload"),
    SettingsSearchEntry("m5_dvc", 63, SettingsMenuId.AUDIO_DSP, "Direct Volume Control (DVC)", "Extended headroom with safe software fallback", "dvc direct volume control headroom fallback"),
    SettingsSearchEntry("m5_stereo", 64, SettingsMenuId.AUDIO_DSP, "Stereo Width, Balance & Mono", "Spatial wideness, L-R pan, mono downmix", "stereo width balance mono downmix"),
    SettingsSearchEntry("m5_speed_pitch", 65, SettingsMenuId.AUDIO_DSP, "Tempo Speed & Pitch", "Independent speed multiplier & semitones", "tempo speed pitch semitones"),
    SettingsSearchEntry("m5_reverb", 66, SettingsMenuId.AUDIO_DSP, "Room Reverb & Wet Mix", "Studio, Concert Hall, Arena, Warm Plate", "reverb room studio hall arena plate wet"),
    SettingsSearchEntry("m5_replaygain", 67, SettingsMenuId.AUDIO_DSP, "ReplayGain & Preamp", "Off, Track, Album, Smart loudness matching", "replaygain loudness track album smart"),
    SettingsSearchEntry("m5_precision", 68, SettingsMenuId.AUDIO_DSP, "Float Precision & Resampler", "High-precision DSP & quality tier", "float precision resampler quality"),
    SettingsSearchEntry("m5_dither", 69, SettingsMenuId.AUDIO_DSP, "Dither Mode", "Off, TPDF Dither, Noise-Shaped", "dither tpdf noise shaped"),
    SettingsSearchEntry("m5_crossfade", 70, SettingsMenuId.AUDIO_DSP, "Crossfade & Gapless", "Track, pause/resume, and seek smoothing", "crossfade gapless smoothing seek"),
    SettingsSearchEntry("m5_vol_steps", 71, SettingsMenuId.AUDIO_DSP, "Custom Volume Steps", "30, 50, or 100 fine volume increments", "volume steps 30 50 100"),
    SettingsSearchEntry("m5_play_fade", 72, SettingsMenuId.AUDIO_DSP, "Play/Pause Fade Duration", "Soft ramp on play and pause (0–1500ms)", "play pause fade duration ramp"),
    SettingsSearchEntry("m5_buffer_size", 73, SettingsMenuId.AUDIO_DSP, "Audio Buffer Size", "Small, Medium, or Large anti-skip buffer", "audio buffer size latency small medium large"),
    SettingsSearchEntry("m5_signal_auto", 74, SettingsMenuId.AUDIO_DSP, "Signal Path & Auto-EQ Rules", "Codec/sample-rate badge & per-device presets", "signal path auto eq device genre album skip silence"),
    SettingsSearchEntry("m5_analog_warmth", 101, SettingsMenuId.AUDIO_DSP, "Vinyl Crackle, Crossfeed & Tube Warmth", "Needle drop, surface dust, binaural crossfeed & loudness contour", "vinyl needle drop crackle crossfeed tube tape warmth loudness contour fletcher munson"),
    SettingsSearchEntry("m5_ambient_mixer", 102, SettingsMenuId.AUDIO_DSP, "Ambient Soundscape Mixer", "Layer rain, fireplace, café, vinyl dust or brown noise", "ambient soundscape mixer rain fireplace cafe brown noise"),
    SettingsSearchEntry("m5_vocal_night", 103, SettingsMenuId.AUDIO_DSP, "Vocal Isolator, Night Mode & Curve", "Karaoke reducer/boost, night compressor, BPM & log fade", "vocal isolator karaoke boost night mode compressor crossfade curve bpm logarithmic fade"),
    SettingsSearchEntry("m5_usb_dac_safety", 104, SettingsMenuId.AUDIO_DSP, "USB DAC, Ducking & Ear Protection", "USB-C DAC status, nav ducking % & safe session reminder", "usb dac exclusive bit perfect ducking navigation ear protection"),
    SettingsSearchEntry("m5_volume_booster", 116, SettingsMenuId.AUDIO_DSP, "Volume Booster (Up to 500%)", "LoudnessEnhancer + soft-knee limiter & global session 0 mode", "volume booster 500% loud loudness enhancer dynamics processing limiter global"),

    // Menu 6: Gestures, Hardware Buttons & Lock Screen (75–85)
    SettingsSearchEntry("m6_gesture_map", 75, SettingsMenuId.GESTURES_HW, "Album Art & Mini Gestures", "Swipe, double-tap, and long-press actions", "gesture map swipe double tap long press album art mini"),
    SettingsSearchEntry("m6_swipe_thresh", 76, SettingsMenuId.GESTURES_HW, "Swipe Sensitivity Threshold", "Tune drag distance (32dp–120dp)", "swipe sensitivity threshold distance"),
    SettingsSearchEntry("m6_shake_skip", 77, SettingsMenuId.GESTURES_HW, "Shake to Skip & Pocket Guard", "Accelerometer skip with proximity guard", "shake skip sensitivity pocket proximity guard"),
    SettingsSearchEntry("m6_vol_skip", 78, SettingsMenuId.GESTURES_HW, "Volume Key Long-Press Skip", "Short press stays normal volume", "volume key long press skip hardware button"),
    SettingsSearchEntry("m6_headset_clicks", 79, SettingsMenuId.GESTURES_HW, "Headset Button Clicks", "Single, double, and triple click actions", "headset button clicks single double triple"),
    SettingsSearchEntry("m6_bt_resume", 80, SettingsMenuId.GESTURES_HW, "Bluetooth Auto-Pause & Resume", "Disconnect pause + 0–5s reconnect delay", "bluetooth auto pause resume reconnect delay"),
    SettingsSearchEntry("m6_notification", 81, SettingsMenuId.GESTURES_HW, "Notification Style & Actions", "Wavy seekbar, favorite & prev/next toggles", "notification style wavy seekbar favorite prev next"),
    SettingsSearchEntry("m6_lockscreen", 82, SettingsMenuId.GESTURES_HW, "Lock Screen Player Card", "Optional activity card (zero overlay perm)", "lock screen card blur activity"),
    SettingsSearchEntry("m6_driving", 83, SettingsMenuId.GESTURES_HW, "Driving Mode & Car BT Trigger", "Large-button car screen & auto-launch", "driving mode car bluetooth auto launch"),
    SettingsSearchEntry("m6_sleep_fade", 84, SettingsMenuId.GESTURES_HW, "Sleep Timer Fade & Shake", "5–60s fade-out and shake-to-extend", "sleep timer fade out shake extend"),
    SettingsSearchEntry("m6_widget", 85, SettingsMenuId.GESTURES_HW, "Home Screen Widget Studio", "Theme, layout, alpha, radius & accent sync", "widget theme layout alpha radius accent glance"),
    SettingsSearchEntry("m6_ecosystem", 111, SettingsMenuId.GESTURES_HW, "Transport Rules & Ecosystem", "Quick Settings tile, shortcuts, Tasker intents, shuffle algorithm & audio focus", "quick settings tile shortcut tasker macrodroid android auto wear os cast audio focus shuffle algorithm seek step car bluetooth"),
    SettingsSearchEntry("m6_cover_gestures", 117, SettingsMenuId.GESTURES_HW, "Interactive Cover Art Gestures", "Double-tap left/right halves to seek 5s-30s or trigger actions", "cover art double tap seek 5s 10s 15s 30s left right"),
    SettingsSearchEntry("m6_notif_studio", 118, SettingsMenuId.GESTURES_HW, "Customizable Notification Player", "Reorder buttons, blur/AMOLED/One UI Cyan bg, seekbar & timestamps", "notification bar custom remoteviews buttons order amoled blur cyan timestamp compact"),
    SettingsSearchEntry("m6_text_banner", 119, SettingsMenuId.GESTURES_HW, "Text Banner (Say-It-Loud Mode)", "Standalone full-screen glowing marquee, neon wave & LED dot-matrix sign", "text banner marquee say it loud screen sign led neon wave"),

    // Menu 7: Lyrics, Tags & Album Art Engine (86–93)
    SettingsSearchEntry("m7_lyrics_style", 86, SettingsMenuId.LYRICS_TAGS, "Lyrics Font, Spacing & Dimness", "Font size, alignment, spacing & inactive fade", "lyrics font alignment spacing dimness inactive"),
    SettingsSearchEntry("m7_lyrics_offset", 87, SettingsMenuId.LYRICS_TAGS, "Lyrics Offset Fine Tuner", "±50ms precision sync shift", "lyrics offset sync ms 50ms timing"),
    SettingsSearchEntry("m7_tag_editor", 88, SettingsMenuId.LYRICS_TAGS, "Extended Tag & Lyrics Editor", "Edit tags & embedded lyrics w/ safe fallback", "tag editor id3 album artist track number embedded lyrics"),
    SettingsSearchEntry("m7_custom_art", 89, SettingsMenuId.LYRICS_TAGS, "Custom Album Art Picker", "Pick & attach cover art safely", "custom album art picker embed cover"),
    SettingsSearchEntry("m7_art_fetcher", 90, SettingsMenuId.LYRICS_TAGS, "Auto Artwork Downloader", "Wi-Fi default iTunes & Cover Art Archive", "auto album art downloader itunes cover archive wifi"),
    SettingsSearchEntry("m7_artist_photo", 91, SettingsMenuId.LYRICS_TAGS, "Artist Photo Fetch & Cap", "Optional artist images with resolution cap", "artist photo fetch resolution cap 300 600 1000"),
    SettingsSearchEntry("m7_cue_sheets", 92, SettingsMenuId.LYRICS_TAGS, "CUE Sheet Virtual Tracks", "Import and split .cue disc images", "cue sheet virtual tracks import clear"),
    SettingsSearchEntry("m7_playlist_io", 93, SettingsMenuId.LYRICS_TAGS, "Playlist Import & Export", "Support for .m3u, .m3u8, .pls & .wpl", "playlist import export m3u m3u8 pls wpl"),
    SettingsSearchEntry("m7_fullscreen_lyrics", 120, SettingsMenuId.LYRICS_TAGS, "Full-Screen Animated Lyrics", "Karaoke glow, kinetic wave, typewriter pulse, weight, size & alignment", "full screen animated lyrics karaoke glow wave bounce typewriter neon pulse"),

    // Menu 8: Performance, Diagnostics & Backup (94–100)
    SettingsSearchEntry("m8_ram_profile", 94, SettingsMenuId.PERF_BACKUP, "RAM & Performance Profile", "2–3GB, 4–6GB, 8+GB + Lightweight Mode", "ram performance profile optimization low end lightweight"),
    SettingsSearchEntry("m8_cache_cleaner", 95, SettingsMenuId.PERF_BACKUP, "Dynamic Caches & Cleaner", "Bounded LRU limits & one-tap cache clear", "cache clear memory lru coil artwork"),
    SettingsSearchEntry("m8_folder_watchdog", 96, SettingsMenuId.PERF_BACKUP, "Folder Watchdog & Rescan", "Auto-scan new audio, delta sync & full rescan", "folder watchdog auto scan rescan delta full saf"),
    SettingsSearchEntry("m8_diagnostics", 97, SettingsMenuId.PERF_BACKUP, "Diagnostics & Underrun Counter", "Heap, DSP frame time, limiter & buffer underruns", "diagnostics telemetry heap dsp frame time underrun overload"),
    SettingsSearchEntry("m8_stats_streak", 98, SettingsMenuId.PERF_BACKUP, "Listening Stats & Wrapped", "Offline monthly/yearly Wrapped, Story Mode, streaks & share cards", "listening stats insights wrapped month year story export card incognito streak artists flac"),
    SettingsSearchEntry("m8_backup_restore", 99, SettingsMenuId.PERF_BACKUP, "Export, Share & Restore Settings", "Save or share complete JSON backup across updates & devices", "export share transfer device update migration backup restore json import settings full everything wrapped play sessions"),
    SettingsSearchEntry("m8_factory_reset", 100, SettingsMenuId.PERF_BACKUP, "Global & Section Reset", "Restore clean Samsung One UI defaults safely", "reset defaults factory restore"),
    SettingsSearchEntry("m8_profiles_history", 112, SettingsMenuId.PERF_BACKUP, "Profiles, Guest Mode & Undo History", "Personal/Workout/Car/Guest profile, night mode, battery saver & undo stack", "profile guest mode workout car night 11pm battery saver ui click sound undo history snapshot"),
    SettingsSearchEntry("m8_guided_tour", 113, SettingsMenuId.PERF_BACKUP, "Guided Tour & Audiophile Sandbox", "Walkthrough of demo tracks, analog DSP warmth, deck skins & karaoke lyrics", "guided tour onboarding sandbox demo walkthrough tutorial")
) + PRO_CUSTOMIZATION_CATALOG.map { def ->
    val targetMenu = when (def.group) {
        ProOptionGroup.PLAYBACK, ProOptionGroup.AUDIO -> SettingsMenuId.AUDIO_DSP
        ProOptionGroup.VISUALS, ProOptionGroup.CONTROLS -> SettingsMenuId.NOW_PLAYING
        ProOptionGroup.LIBRARY, ProOptionGroup.SEARCH -> SettingsMenuId.LIBRARY_GRID
        ProOptionGroup.LYRICS -> SettingsMenuId.LYRICS_TAGS
        ProOptionGroup.GESTURES, ProOptionGroup.NOTIFICATIONS -> SettingsMenuId.GESTURES_HW
        ProOptionGroup.SYSTEM -> SettingsMenuId.PERF_BACKUP
    }
    SettingsSearchEntry(
        id = "pro_${def.id}",
        featureNumber = 121 + def.number,
        menu = targetMenu,
        title = def.title,
        subtitle = "More Customization · ${def.group.label}",
        keywords = "${def.keywords} ${def.group.label.lowercase()} pro custom"
    )
}
