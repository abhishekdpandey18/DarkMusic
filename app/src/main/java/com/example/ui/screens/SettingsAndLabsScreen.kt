package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.Equalizer
import androidx.compose.material.icons.rounded.Headset
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.ui.components.oneUiPressScale
import com.example.R
import com.example.data.local.SafFolderEntity
import com.example.data.media.PlaylistFileFormat
import com.example.domain.model.AccentOption
import com.example.domain.model.AppPreferences
import com.example.domain.model.DeviceRamTier
import com.example.domain.model.DiagnosticsSnapshot
import com.example.domain.model.DspConfig
import com.example.domain.model.GestureMap
import com.example.domain.model.HardwareRamInfo
import com.example.domain.model.HeadsetClickAction
import com.example.domain.model.LibraryTab
import com.example.domain.model.ListeningStats
import com.example.domain.model.NowPlayingBgStyle
import com.example.domain.model.SkinConfig
import com.example.domain.model.SkinSlotInfo
import com.example.domain.model.ThemeModeOption
import com.example.audio.UsbDacStatus
import com.example.domain.model.SettingsHistoryEntry
import com.example.domain.model.StudioConfig
import com.example.domain.model.UserPlaylist
import com.example.ui.theme.LocalReadableAccent
import com.example.ui.viewmodel.ArtworkDownloadState

@Composable
fun SettingsAndLabsScreen(
    prefs: AppPreferences,
    stats: ListeningStats,
    safFolders: List<SafFolderEntity>,
    skinSlots: List<SkinSlotInfo>,
    cueTrackCount: Int,
    userPlaylists: List<UserPlaylist>,
    artworkDownloadState: ArtworkDownloadState,
    hardwareRamInfo: HardwareRamInfo,
    loadDiagnostics: suspend () -> DiagnosticsSnapshot,
    onBack: () -> Unit,
    onOpenEqualizer: () -> Unit,
    onOpenDrivingMode: () -> Unit,
    onRescanLibrary: () -> Unit,
    onFullRescan: () -> Unit,
    onClearCaches: () -> Unit,
    onResetDsp: () -> Unit,
    onSetRamProfile: (DeviceRamTier) -> Unit,
    onSetLightweightMode: (Boolean) -> Unit,
    onAddSafFolder: (Uri) -> Unit,
    onRemoveSafFolder: (String) -> Unit,
    onSetThemeMode: (ThemeModeOption) -> Unit,
    onSetAccentOption: (AccentOption) -> Unit,
    onSetNpBgStyle: (NowPlayingBgStyle) -> Unit,
    onSetTabOrder: (List<LibraryTab>) -> Unit,
    onUpdateSkin: ((SkinConfig) -> SkinConfig) -> Unit,
    onUpdateGestures: ((GestureMap) -> GestureMap) -> Unit,
    onPickGalleryBg: (Uri) -> Unit,
    onClearGalleryBg: () -> Unit,
    onSaveSkinSlot: (Int, String) -> Unit,
    onApplySkinSlot: (Int) -> Unit,
    onDeleteSkinSlot: (Int) -> Unit,
    onStartArtworkDownload: () -> Unit,
    onCancelArtworkDownload: () -> Unit,
    onClearArtworkCache: () -> Unit,
    onImportCue: (Uri) -> Unit,
    onClearCues: () -> Unit,
    onImportPlaylist: (Uri, String) -> Unit,
    onExportPlaylist: (UserPlaylist, PlaylistFileFormat, Uri) -> Unit,
    onSetIgnoreShortClips: (Boolean, Int?) -> Unit,
    onSetAutoPauseOnDisconnect: (Boolean) -> Unit,
    onSetAutoResumeOnReconnect: (Boolean) -> Unit,
    onSetShakeToSkip: (Boolean, Float?) -> Unit,
    onSetHeadsetActions: (HeadsetClickAction, HeadsetClickAction, HeadsetClickAction) -> Unit,
    onSetDrivingMode: (Boolean) -> Unit,
    onUpdateDsp: ((DspConfig) -> DspConfig) -> Unit,
    onSetSkipSilence: (Boolean) -> Unit,
    onSetSmartVolume: (Boolean) -> Unit,
    onExportBackup: (Uri) -> Unit,
    onImportBackup: (Uri) -> Unit,
    onOpenWrapped: () -> Unit,
    usbDacStatus: UsbDacStatus = UsbDacStatus(),
    onUpdateStudio: ((StudioConfig) -> StudioConfig) -> Unit = {},
    onOpenStandMode: () -> Unit = {},
    onOpenLibraryTools: (Int) -> Unit = {},
    onOpenRituals: () -> Unit = {},
    settingsHistory: List<SettingsHistoryEntry> = emptyList(),
    onUndoLastSettingChange: () -> Unit = {}
) {
    var activeMenu by remember { mutableStateOf<SettingsMenuId?>(null) }
    var highlightId by remember { mutableStateOf<String?>(null) }
    var searchQuery by remember { mutableStateOf("") }
    var showGuidedTour by remember { mutableStateOf(false) }

    BackHandler(enabled = activeMenu == null) { onBack() }

    val openSubpage: (SettingsMenuId, String?) -> Unit = { menu, targetId ->
        highlightId = targetId
        activeMenu = menu
    }
    val backToHub: () -> Unit = {
        activeMenu = null
        highlightId = null
    }

    val resetAllDefaults: () -> Unit = {
        onSetThemeMode(ThemeModeOption.CHARCOAL)
        onSetAccentOption(AccentOption.VIBRANT_BLUE)
        onSetNpBgStyle(NowPlayingBgStyle.BLURRED_ART)
        onSetTabOrder(LibraryTab.DEFAULT_ORDER)
        onUpdateSkin { SkinConfig() }
        onUpdateGestures { GestureMap() }
        onResetDsp()
    }

    AnimatedContent(
        targetState = activeMenu,
        transitionSpec = {
            if (targetState != null && initialState == null) {
                (slideInHorizontally(com.example.ui.components.OneUiSprings.SheetOffset) { it / 3 } +
                    fadeIn(com.example.ui.components.OneUiSprings.Sheet)) togetherWith
                    fadeOut(tween(140))
            } else {
                fadeIn(tween(160)) togetherWith
                    (slideOutHorizontally(com.example.ui.components.OneUiSprings.SheetOffset) { it / 3 } +
                        fadeOut(tween(140)))
            }
        },
        label = "settings_hub_navigation"
    ) { menu ->
        when (menu) {
            null -> SettingsRootHub(
                searchQuery = searchQuery,
                onSearchQueryChange = { searchQuery = it },
                onBack = onBack,
                onOpenWrapped = onOpenWrapped,
                onSelectMenu = { openSubpage(it, null) },
                onSelectSearchResult = { entry ->
                    if (entry.id == "m8_stats_streak") onOpenWrapped()
                    else openSubpage(entry.menu, entry.id)
                }
            )

            SettingsMenuId.LOOK_THEME -> SettingsMenuLookThemeScreen(
                prefs = prefs,
                skinSlots = skinSlots,
                highlightId = highlightId,
                listState = rememberLazyListState(),
                onBack = backToHub,
                onSetThemeMode = onSetThemeMode,
                onSetAccentOption = onSetAccentOption,
                onSetNpBgStyle = onSetNpBgStyle,
                onUpdateSkin = onUpdateSkin,
                onUpdateStudio = onUpdateStudio,
                onPickGalleryBg = onPickGalleryBg,
                onClearGalleryBg = onClearGalleryBg,
                onSaveSkinSlot = onSaveSkinSlot,
                onApplySkinSlot = onApplySkinSlot,
                onDeleteSkinSlot = onDeleteSkinSlot,
                onResetSection = {
                    val defaults = SkinConfig()
                    onSetThemeMode(ThemeModeOption.CHARCOAL)
                    onSetAccentOption(AccentOption.VIBRANT_BLUE)
                    onSetNpBgStyle(NowPlayingBgStyle.BLURRED_ART)
                    onUpdateSkin {
                        it.copy(
                            cornerRadiusDp = defaults.cornerRadiusDp,
                            densityScale = defaults.densityScale,
                            fontScale = defaults.fontScale,
                            customAccentHex = "",
                            bgBlurDp = defaults.bgBlurDp,
                            bgOpacity = defaults.bgOpacity,
                            bgSaturation = defaults.bgSaturation,
                            bgContrast = defaults.bgContrast,
                            bgDimness = defaults.bgDimness,
                            bgCropMode = defaults.bgCropMode,
                            blendedSkinMode = false,
                            textColorMode = defaults.textColorMode,
                            customPrimaryTextHex = "",
                            customSecondaryTextHex = "",
                            npScrimOpacity = defaults.npScrimOpacity,
                            highContrastTextBoost = false,
                            surfaceElevationStyle = defaults.surfaceElevationStyle,
                            appFontFamily = defaults.appFontFamily,
                            systemBarTintMode = defaults.systemBarTintMode
                        )
                    }
                }
            )

            SettingsMenuId.NOW_PLAYING -> SettingsMenuNowPlayingScreen(
                prefs = prefs,
                highlightId = highlightId,
                listState = rememberLazyListState(),
                onBack = backToHub,
                onSetNpBgStyle = onSetNpBgStyle,
                onUpdateSkin = onUpdateSkin,
                onUpdateStudio = onUpdateStudio,
                onOpenStandMode = onOpenStandMode,
                onResetSection = {
                    val d = SkinConfig()
                    onUpdateSkin {
                        it.copy(
                            npLayoutPreset = d.npLayoutPreset,
                            albumArtStyle = d.albumArtStyle,
                            vinylRpm = d.vinylRpm,
                            vinylPauseDeceleration = d.vinylPauseDeceleration,
                            artShadowGlow = d.artShadowGlow,
                            artTransitionStyle = d.artTransitionStyle,
                            seekbarStyle = d.seekbarStyle,
                            seekbarThumbStyle = d.seekbarThumbStyle,
                            waveformDetail = d.waveformDetail,
                            waveformSmoothing = d.waveformSmoothing,
                            waveformPlayedAccent = d.waveformPlayedAccent,
                            playButtonShape = d.playButtonShape,
                            playButtonScale = d.playButtonScale,
                            showSampleRateBadge = d.showSampleRateBadge,
                            showBitDepthBadge = d.showBitDepthBadge,
                            showTrackNumberBadge = d.showTrackNumberBadge,
                            titleMarqueeMode = d.titleMarqueeMode,
                            visualizerMode = d.visualizerMode,
                            proButtonsLayout = false,
                            keepScreenOnMode = d.keepScreenOnMode
                        )
                    }
                }
            )

            SettingsMenuId.MINI_NAV -> SettingsMenuMiniNavScreen(
                prefs = prefs,
                highlightId = highlightId,
                listState = rememberLazyListState(),
                onBack = backToHub,
                onSetTabOrder = onSetTabOrder,
                onUpdateSkin = onUpdateSkin,
                onUpdateStudio = onUpdateStudio,
                onResetSection = {
                    val d = SkinConfig()
                    onSetTabOrder(LibraryTab.DEFAULT_ORDER)
                    onUpdateSkin {
                        it.copy(
                            hiddenTabs = LibraryTab.DEFAULT_HIDDEN,
                            miniPlayerStyle = d.miniPlayerStyle,
                            miniPlayerBottomMarginDp = d.miniPlayerBottomMarginDp,
                            miniProgressPosition = d.miniProgressPosition,
                            miniShowFavorite = d.miniShowFavorite,
                            miniShowPrev = d.miniShowPrev,
                            miniShowNext = d.miniShowNext,
                            navLayoutMode = d.navLayoutMode,
                            headerCollapseMode = d.headerCollapseMode,
                            startupScreen = d.startupScreen,
                            fastScrollStyle = d.fastScrollStyle,
                            searchBarPlacement = d.searchBarPlacement,
                            backBehavior = d.backBehavior
                        )
                    }
                }
            )

            SettingsMenuId.LIBRARY_GRID -> SettingsMenuLibraryFiltersScreen(
                prefs = prefs,
                highlightId = highlightId,
                listState = rememberLazyListState(),
                onBack = backToHub,
                onUpdateSkin = onUpdateSkin,
                onUpdateStudio = onUpdateStudio,
                onOpenLibraryTools = onOpenLibraryTools,
                onOpenRituals = onOpenRituals,
                onSetIgnoreShortClips = onSetIgnoreShortClips,
                onResetSection = {
                    val d = SkinConfig()
                    onSetIgnoreShortClips(false, 30)
                    onUpdateSkin {
                        it.copy(
                            gridColumns = d.gridColumns,
                            albumGridColumns = d.albumGridColumns,
                            artistGridColumns = d.artistGridColumns,
                            genreGridColumns = d.genreGridColumns,
                            folderGridColumns = d.folderGridColumns,
                            thumbnailShape = d.thumbnailShape,
                            subtitleFormat = d.subtitleFormat,
                            listDensity = d.listDensity,
                            minFileSizeKb = 0,
                            folderHierarchyMode = false,
                            ignoreArticlePrefixes = true,
                            multiArtistDelimiters = ",;/&",
                            smartPlaylistLimit = 50,
                            smartIncludeNeverPlayed = true,
                            trackTapQueueRule = d.trackTapQueueRule
                        )
                    }
                }
            )

            SettingsMenuId.AUDIO_DSP -> SettingsMenuAudioDspScreen(
                prefs = prefs,
                usbDacStatus = usbDacStatus,
                highlightId = highlightId,
                listState = rememberLazyListState(),
                onBack = backToHub,
                onOpenEqualizer = onOpenEqualizer,
                onUpdateDsp = onUpdateDsp,
                onUpdateSkin = onUpdateSkin,
                onUpdateStudio = onUpdateStudio,
                onSetSkipSilence = onSetSkipSilence,
                onSetSmartVolume = onSetSmartVolume,
                onResetSection = onResetDsp
            )

            SettingsMenuId.GESTURES_HW -> SettingsMenuGesturesHwScreen(
                prefs = prefs,
                highlightId = highlightId,
                listState = rememberLazyListState(),
                onBack = backToHub,
                onOpenDrivingMode = onOpenDrivingMode,
                onUpdateSkin = onUpdateSkin,
                onUpdateStudio = onUpdateStudio,
                onUpdateGestures = onUpdateGestures,
                onSetAutoPauseOnDisconnect = onSetAutoPauseOnDisconnect,
                onSetAutoResumeOnReconnect = onSetAutoResumeOnReconnect,
                onSetShakeToSkip = onSetShakeToSkip,
                onSetHeadsetActions = onSetHeadsetActions,
                onSetDrivingMode = onSetDrivingMode,
                onResetSection = {
                    val d = SkinConfig()
                    onUpdateGestures { GestureMap() }
                    onUpdateSkin {
                        it.copy(
                            swipeThresholdDp = d.swipeThresholdDp,
                            shakePocketGuard = true,
                            btReconnectDelaySec = d.btReconnectDelaySec,
                            notifWavySeekbar = true,
                            notifShowPrevNext = true,
                            volumeKeyLongPressSkip = false,
                            autoLaunchDrivingOnCarBt = false,
                            sleepFadeOutSec = d.sleepFadeOutSec,
                            sleepShakeToExtend = false
                        )
                    }
                }
            )

            SettingsMenuId.LYRICS_TAGS -> SettingsMenuLyricsTagsScreen(
                skin = prefs.skin,
                studio = prefs.studio,
                cueTrackCount = cueTrackCount,
                userPlaylists = userPlaylists,
                artworkDownloadState = artworkDownloadState,
                highlightId = highlightId,
                listState = rememberLazyListState(),
                onBack = backToHub,
                onUpdateSkin = onUpdateSkin,
                onUpdateStudio = onUpdateStudio,
                onStartArtworkDownload = onStartArtworkDownload,
                onCancelArtworkDownload = onCancelArtworkDownload,
                onClearArtworkCache = onClearArtworkCache,
                onImportCue = onImportCue,
                onClearCues = onClearCues,
                onImportPlaylist = onImportPlaylist,
                onExportPlaylist = onExportPlaylist,
                onOpenBatchTagEditor = { onOpenLibraryTools(1) },
                onResetSection = {
                    val d = SkinConfig()
                    onUpdateSkin {
                        it.copy(
                            lyricsFontSizeSp = d.lyricsFontSizeSp,
                            lyricsAlignment = d.lyricsAlignment,
                            lyricsLineSpacing = d.lyricsLineSpacing,
                            lyricsInactiveDimness = d.lyricsInactiveDimness,
                            lyricsOffsetMs = 0,
                            artistPhotoFetchEnabled = false,
                            artistPhotoResolution = d.artistPhotoResolution
                        )
                    }
                }
            )

            SettingsMenuId.PERF_BACKUP -> SettingsMenuPerformanceBackupScreen(
                prefs = prefs,
                stats = stats,
                safFolders = safFolders,
                hardwareRamInfo = hardwareRamInfo,
                highlightId = highlightId,
                listState = rememberLazyListState(),
                loadDiagnostics = loadDiagnostics,
                onBack = backToHub,
                onSetRamProfile = onSetRamProfile,
                onSetLightweightMode = onSetLightweightMode,
                onUpdateSkin = onUpdateSkin,
                onClearCaches = onClearCaches,
                onRescanLibrary = onRescanLibrary,
                onFullRescan = onFullRescan,
                onResetDsp = onResetDsp,
                onAddSafFolder = onAddSafFolder,
                onRemoveSafFolder = onRemoveSafFolder,
                onExportBackup = onExportBackup,
                onImportBackup = onImportBackup,
                onOpenWrapped = onOpenWrapped,
                onFactoryResetAll = resetAllDefaults,
                settingsHistory = settingsHistory,
                onUpdateStudio = onUpdateStudio,
                onUndoLastSettingChange = onUndoLastSettingChange,
                onOpenGuidedTour = { showGuidedTour = true }
            )
        }
    }

    if (showGuidedTour) {
        GuidedTourDialog(
            onOpenAudioDsp = { openSubpage(SettingsMenuId.AUDIO_DSP, "m5_analog_warmth") },
            onOpenNowPlayingMenu = { openSubpage(SettingsMenuId.NOW_PLAYING, "m2_decks_physics") },
            onFinish = {
                onUpdateStudio { it.copy(guidedTourCompleted = true) }
                showGuidedTour = false
            },
            onDismiss = { showGuidedTour = false }
        )
    }
}

@Composable
private fun SettingsRootHub(
    searchQuery: String,
    onSearchQueryChange: (String) -> Unit,
    onBack: () -> Unit,
    onOpenWrapped: () -> Unit,
    onSelectMenu: (SettingsMenuId) -> Unit,
    onSelectSearchResult: (SettingsSearchEntry) -> Unit
) {
    val q = remember(searchQuery) { searchQuery.trim().lowercase() }
    val searchResults = remember(q) {
        if (q.isEmpty()) emptyList()
        else SETTINGS_SEARCH_INDEX.filter { entry ->
            entry.title.lowercase().contains(q) ||
                entry.subtitle.lowercase().contains(q) ||
                entry.keywords.lowercase().contains(q) ||
                entry.menu.title.lowercase().contains(q)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack, modifier = Modifier.testTag("settings_back_button")) {
                Icon(
                    Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = stringResource(R.string.action_back),
                    tint = MaterialTheme.colorScheme.onBackground
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    "Settings",
                    style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    "8 One UI menus · 100 customization options",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        OutlinedTextField(
            value = searchQuery,
            onValueChange = onSearchQueryChange,
            placeholder = { Text("Search 100 settings (vinyl, DVC, font, shake…)") },
            leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
            trailingIcon = {
                if (searchQuery.isNotEmpty()) {
                    IconButton(onClick = { onSearchQueryChange("") }) {
                        Icon(Icons.Rounded.Clear, contentDescription = "Clear search")
                    }
                }
            },
            singleLine = true,
            shape = RoundedCornerShape(24.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 6.dp)
                .testTag("settings_search_input")
        )

        LazyColumn(
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier
                .fillMaxSize()
                .imePadding()
        ) {
            if (q.isNotEmpty()) {
                if (searchResults.isEmpty()) {
                    item(key = "search_empty", contentType = "search_empty") {
                        Box(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 48.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                "No settings matched \"$searchQuery\"",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                } else {
                    items(searchResults, key = { it.id }, contentType = { "search_result" }) { entry ->
                        val itemInteraction = remember { MutableInteractionSource() }
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = MaterialTheme.colorScheme.surface,
                            modifier = Modifier
                                .fillMaxWidth()
                                .oneUiPressScale(itemInteraction, 0.985f)
                                .clickable(
                                    interactionSource = itemInteraction,
                                    indication = androidx.compose.material3.ripple(),
                                    onClick = { onSelectSearchResult(entry) }
                                )
                                .testTag("settings_search_result_${entry.id}")
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(38.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(entry.menu.badgeColor),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        entry.menu.icon,
                                        contentDescription = null,
                                        tint = Color.White,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        entry.title,
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        entry.subtitle,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        "Menu ${entry.menu.number}: ${entry.menu.title}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = LocalReadableAccent.current
                                    )
                                }
                                Icon(
                                    Icons.Rounded.ChevronRight,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            } else {
                item(key = "insights_wrapped_card", contentType = "wrapped_hero") {
                    val wrappedInteraction = remember { MutableInteractionSource() }
                    Surface(
                        shape = RoundedCornerShape(22.dp),
                        color = MaterialTheme.colorScheme.primaryContainer,
                        tonalElevation = 2.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .oneUiPressScale(wrappedInteraction, 0.98f)
                            .clickable(
                                interactionSource = wrappedInteraction,
                                indication = androidx.compose.material3.ripple(),
                                onClick = onOpenWrapped
                            )
                            .testTag("settings_insights_wrapped_card")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(MaterialTheme.colorScheme.primary),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.AutoAwesome,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onPrimary,
                                    modifier = Modifier.size(24.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(14.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Listening Stats & Wrapped",
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                                Text(
                                    text = "Offline monthly & yearly recap, Story Mode, streaks & share cards",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f),
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Icon(
                                imageVector = Icons.Rounded.ChevronRight,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                    }
                }
                items(SettingsMenuId.entries, key = { it.name }, contentType = { "menu_card" }) { menu ->
                    val cardInteraction = remember { MutableInteractionSource() }
                    Surface(
                        shape = RoundedCornerShape(22.dp),
                        color = MaterialTheme.colorScheme.surface,
                        tonalElevation = 1.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .oneUiPressScale(cardInteraction, 0.98f)
                            .clickable(
                                interactionSource = cardInteraction,
                                indication = androidx.compose.material3.ripple(),
                                onClick = { onSelectMenu(menu) }
                            )
                            .testTag("settings_menu_card_${menu.number}")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(menu.badgeColor),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = menu.icon,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(24.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(14.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = menu.title,
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                                        color = MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.weight(1f, fill = false)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = MaterialTheme.colorScheme.primaryContainer
                                    ) {
                                        Text(
                                            text = "${menu.featureCount}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = menu.summary,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Icon(
                                imageVector = Icons.Rounded.ChevronRight,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
                item { Spacer(modifier = Modifier.height(16.dp)) }
            }
        }
    }
}

@Composable
private fun HeadsetActionRow(
    label: String,
    selected: HeadsetClickAction,
    onSelect: (HeadsetClickAction) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium)
        Box {
            OutlinedButton(onClick = { expanded = true }, shape = RoundedCornerShape(16.dp)) {
                Text(selected.label, style = MaterialTheme.typography.labelMedium)
            }
            DropdownMenu(
                expanded = expanded,
                onDismissRequest = { expanded = false },
                containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
            ) {
                HeadsetClickAction.entries.forEach { action ->
                    DropdownMenuItem(
                        text = {
                            Text(
                                action.label,
                                color = if (action == selected) MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.onSurface
                            )
                        },
                        onClick = {
                            onSelect(action)
                            expanded = false
                        }
                    )
                }
            }
        }
    }
}
