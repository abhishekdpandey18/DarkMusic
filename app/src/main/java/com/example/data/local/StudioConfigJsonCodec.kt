package com.example.data.local

import com.example.domain.model.ActiveProfileMode
import com.example.domain.model.AudioFocusBehavior
import com.example.domain.model.BannerAnimationPreset
import com.example.domain.model.ButtonGlowStyle
import com.example.domain.model.ColorBlindPalette
import com.example.domain.model.CoverDoubleTapAction
import com.example.domain.model.ExtendedSortOption
import com.example.domain.model.LandscapeLibrarySplitRatio
import com.example.domain.model.LandscapePlayerExpandAnim
import com.example.domain.model.LandscapePreviewDensity
import com.example.domain.model.LandscapeSplitRatio
import com.example.domain.model.LandscapeTabBarStyle
import com.example.domain.model.LauncherIconStyle
import com.example.domain.model.LyricAnimationPreset
import com.example.domain.model.LyricFontWeightOption
import com.example.domain.model.LyricsAlignment
import com.example.domain.model.NotificationActionType
import com.example.domain.model.NotificationBgStyle
import com.example.domain.model.NotificationRenderMode
import com.example.domain.model.NotificationTimeFormat
import com.example.domain.model.NowPlayingIndicatorStyle
import com.example.domain.model.NpElementSlot
import com.example.domain.model.PhysicalDeckSkin
import com.example.domain.model.ProCustomizations
import com.example.domain.model.RotationLockMode
import com.example.domain.model.RotationTransitionStyle
import com.example.domain.model.ScrollerHandedness
import com.example.domain.model.SettingsHistoryEntry
import com.example.domain.model.ShuffleAlgorithm
import com.example.domain.model.SmartPlaylistRule
import com.example.domain.model.StudioConfig
import com.example.domain.model.TabDisplayMode
import com.example.domain.model.VolumeBoostPreset
import org.json.JSONArray
import org.json.JSONObject

object StudioConfigJsonCodec {
    fun encode(cfg: StudioConfig): JSONObject = JSONObject().apply {
        put("showDemo", cfg.showDemoTracks)
        // Tactile & Physical
        put("needleDrop", cfg.vinylNeedleDropEnabled)
        put("microHaptic", cfg.microHapticScrubberEnabled)
        put("rotaryDetent", cfg.rotaryDetentSnapEnabled)
        put("vinylInertia", cfg.vinylInertiaScratchEnabled)
        put("beatHaptics", cfg.beatPulseHapticsEnabled)
        put("parallax", cfg.parallaxTiltEnabled)
        put("springPhysics", cfg.springVelocityPhysics)
        put("deckSkin", cfg.physicalDeckSkin.name)
        put("lyricFlip", cfg.lyricCardFlipEnabled)
        put("edgeScrub", cfg.edgePullQuickScrubEnabled)
        put("twoFingerVol", cfg.twoFingerVolumeBrightnessEnabled)
        put("pocketGuard", cfg.pocketGuardShieldEnabled)
        // Visual & Lyrics
        put("enhKaraoke", cfg.enhancedKaraokeLrcEnabled)
        put("dualLang", cfg.dualLanguageLyricsEnabled)
        put("kineticLrc", cfg.kineticTypographyMode)
        put("meshDrift", cfg.meshGradientDriftEnabled)
        put("sunsetTemp", cfg.sunsetColorTempShiftEnabled)
        put("oledShift", cfg.oledPixelShiftGuardEnabled)
        put("loopBgUri", cfg.animatedLoopBgUri)
        put("collages", cfg.collageCoversEnabled)
        put("notchRing", cfg.cameraCutoutRingEnabled)
        put("colorBlind", cfg.colorBlindPalette.name)
        // Queue & Rituals
        put("splitSwipe", cfg.splitSwipeQueueEnabled)
        put("autoSkipLow", cfg.autoSkipLowRatedEnabled)
        put("pinnedMix", JSONArray(cfg.pinnedMixKeys))
        put("pomoWork", cfg.pomodoroWorkMin)
        put("pomoBreak", cfg.pomodoroBreakMin)
        put("alarmOn", cfg.alarmEnabled)
        put("alarmHr", cfg.alarmHour)
        put("alarmMin", cfg.alarmMinute)
        // Library
        put("multiDisc", cfg.multiDiscGroupingEnabled)
        put("extSort", cfg.extendedSortOption.name)
        put("autoBkUri", cfg.autoBackupPlaylistsUri)
        put("autoBkOn", cfg.autoBackupPlaylistsEnabled)
        put("hiResOnly", cfg.hiResOnlyFilter)
        // Automation & Ecosystem
        put("carBtPlay", cfg.autoPlayOnCarBtEnabled)
        put("nightProf", cfg.nightProfileAfter11PmEnabled)
        put("focusRule", cfg.audioFocusBehavior.name)
        put("batAdapt", cfg.batterySaverAdaptEnabled)
        put("hpToast", cfg.headphonePluginToastEnabled)
        put("profile", cfg.activeProfile.name)
        // Micro-controls
        put("tabMode", cfg.tabDisplayMode.name)
        val tabLabelsObj = JSONObject()
        cfg.customTabLabels.forEach { (k, v) -> tabLabelsObj.put(k, v) }
        put("tabLabels", tabLabelsObj)
        put("npOrder", cfg.npElementOrder.joinToString(",") { it.name })
        put("showRem", cfg.showRemainingTime)
        put("chapMarks", cfg.showChapterMarkersOnSeekbar)
        put("glowStyle", cfg.buttonGlowStyle.name)
        put("npInd", cfg.npIndicatorStyle.name)
        put("scrollHand", cfg.scrollerHandedness.name)
        put("oneHand", cfg.oneHandedPullDownEnabled)
        put("seekStep", cfg.seekStepSeconds)
        put("prevThr", cfg.prevRestartThresholdSec)
        put("shufAlgo", cfg.shuffleAlgorithm.name)
        put("albumShuf", cfg.albumShuffleEnabled)
        put("folderCont", cfg.folderContinuousPlayEnabled)
        put("onlineLrc", cfg.onlineLyricsFallbackEnabled)
        put("uiClicks", cfg.themeUiClickSoundsEnabled)
        put("tourDone", cfg.guidedTourCompleted)
        // Cover art double-tap gestures
        put("dtSeekOn", cfg.doubleTapSeekEnabled)
        put("dtSeekSec", cfg.doubleTapSeekSeconds)
        put("dtLeft", cfg.doubleTapLeftAction.name)
        put("dtRight", cfg.doubleTapRightAction.name)
        // Launcher icon
        put("launcherIcon", cfg.launcherIconStyle.name)
        // Volume booster (100–500%)
        put("boostOn", cfg.volumeBoostEnabled)
        put("boostPct", cfg.volumeBoostPercent)
        put("boostPreset", cfg.volumeBoostPreset.name)
        put("boostGlobal", cfg.volumeBoostGlobalMode)
        put("boostLim", cfg.volumeBoostSoftKneeLimiter)
        // Rotation & landscape split
        put("rotLock", cfg.rotationLockMode.name)
        put("rotTrans", cfg.rotationTransitionStyle.name)
        put("lsSwap", cfg.landscapeSwapPanes)
        put("lsSplit", cfg.landscapeSplitRatio.name)
        put("lsLyr", cfg.landscapeShowLyricsTab)
        put("lsQ", cfg.landscapeShowQueueTab)
        put("lsSplitEn", cfg.landscapeSplitEnabled)
        put("lsLibRatio", cfg.landscapeLibrarySplitRatio.name)
        put("lsLibSwap", cfg.landscapeSwapLibraryPreview)
        put("lsPrevShow", cfg.landscapeShowPreviewCard)
        put("lsTabStyle", cfg.landscapeTabBarStyle.name)
        put("lsCompactHdr", cfg.landscapeCompactHeader)
        put("lsBannerBtn", cfg.landscapeShowTextBannerShortcut)
        put("lsImmersive", cfg.landscapeImmersiveHideBars)
        put("lsPrevDens", cfg.landscapePreviewDensity.name)
        put("lsPrevArtScl", cfg.landscapePreviewArtworkScale.toDouble())
        put("lsPrevTint", cfg.landscapePreviewAmbientTint)
        put("lsPrevViz", cfg.landscapePreviewShowVisualizer)
        put("lsPrevSeek", cfg.landscapePreviewShowSeekbar)
        put("lsPrevSR", cfg.landscapePreviewShowShuffleRepeat)
        put("lsPrevBoost", cfg.landscapePreviewShowBoostPill)
        put("lsExpAnim", cfg.landscapeExpandAnimation.name)
        put("lsBgParallax", cfg.landscapeBgDepthParallax)
        put("lsLyrRatio", cfg.landscapeLyricsSplitRatio.name)
        // Notification player
        put("nRender", cfg.notifRenderMode.name)
        put("nOrder", cfg.notifActionOrder.joinToString(",") { it.name })
        put("nVis", cfg.notifVisibleActions.joinToString(",") { it.name })
        put("nBg", cfg.notifBgStyle.name)
        put("nTime", cfg.notifTimeFormat.name)
        put("nCompact", cfg.notifCompactView)
        // Full-Screen Lyrics
        put("fsLyrPreset", cfg.fullScreenLyricsPreset.name)
        put("fsLyrWeight", cfg.fullScreenLyricsWeight.name)
        put("fsLyrSize", cfg.fullScreenLyricsSizeSp.toDouble())
        put("fsLyrAlign", cfg.fullScreenLyricsAlignment.name)
        // Text Banner (Say-It-Loud)
        put("bnPreset", cfg.bannerPreset.name)
        put("bnColor", cfg.bannerColorHex)
        put("bnSpeed", cfg.bannerSpeed.toDouble())
        put("bnFontScale", cfg.bannerFontScale.toDouble())
        put("bnPortrait", cfg.bannerPortraitMode)
        put("bnMirror", cfg.bannerMirrorText)
        put("bnSaved", JSONArray(cfg.bannerSavedPhrases))
        put("bnHist", JSONArray(cfg.bannerHistory))
        if (cfg.proOptions.modifiedCount() > 0) {
            put("proOpts", cfg.proOptions.toJsonObject())
        }
    }

    fun decode(raw: String?): StudioConfig {
        if (raw.isNullOrBlank()) return StudioConfig()
        return runCatching { decode(JSONObject(raw)) }.getOrDefault(StudioConfig())
    }

    fun decode(o: JSONObject): StudioConfig {
        val d = StudioConfig()
        val pinned = o.optJSONArray("pinnedMix")?.let { arr ->
            buildList { for (i in 0 until arr.length()) arr.optString(i).takeIf { it.isNotBlank() }?.let(::add) }
        } ?: d.pinnedMixKeys
        val labels = o.optJSONObject("tabLabels")?.let { obj ->
            buildMap { obj.keys().forEach { k -> put(k, obj.optString(k)) } }
        } ?: emptyMap()
        val bnSaved = o.optJSONArray("bnSaved")?.let { arr ->
            buildList { for (i in 0 until arr.length()) arr.optString(i).takeIf { it.isNotBlank() }?.let(::add) }
        } ?: d.bannerSavedPhrases
        val bnHist = o.optJSONArray("bnHist")?.let { arr ->
            buildList { for (i in 0 until arr.length()) arr.optString(i).takeIf { it.isNotBlank() }?.let(::add) }
        } ?: emptyList()
        return StudioConfig(
            showDemoTracks = o.optBoolean("showDemo", d.showDemoTracks),
            vinylNeedleDropEnabled = o.optBoolean("needleDrop", d.vinylNeedleDropEnabled),
            microHapticScrubberEnabled = o.optBoolean("microHaptic", d.microHapticScrubberEnabled),
            rotaryDetentSnapEnabled = o.optBoolean("rotaryDetent", d.rotaryDetentSnapEnabled),
            vinylInertiaScratchEnabled = o.optBoolean("vinylInertia", d.vinylInertiaScratchEnabled),
            beatPulseHapticsEnabled = o.optBoolean("beatHaptics", d.beatPulseHapticsEnabled),
            parallaxTiltEnabled = o.optBoolean("parallax", d.parallaxTiltEnabled),
            springVelocityPhysics = o.optBoolean("springPhysics", d.springVelocityPhysics),
            physicalDeckSkin = enumOr(o.optString("deckSkin"), d.physicalDeckSkin),
            lyricCardFlipEnabled = o.optBoolean("lyricFlip", d.lyricCardFlipEnabled),
            edgePullQuickScrubEnabled = o.optBoolean("edgeScrub", d.edgePullQuickScrubEnabled),
            twoFingerVolumeBrightnessEnabled = o.optBoolean("twoFingerVol", d.twoFingerVolumeBrightnessEnabled),
            pocketGuardShieldEnabled = o.optBoolean("pocketGuard", d.pocketGuardShieldEnabled),
            enhancedKaraokeLrcEnabled = o.optBoolean("enhKaraoke", d.enhancedKaraokeLrcEnabled),
            dualLanguageLyricsEnabled = o.optBoolean("dualLang", d.dualLanguageLyricsEnabled),
            kineticTypographyMode = o.optBoolean("kineticLrc", d.kineticTypographyMode),
            meshGradientDriftEnabled = o.optBoolean("meshDrift", d.meshGradientDriftEnabled),
            sunsetColorTempShiftEnabled = o.optBoolean("sunsetTemp", d.sunsetColorTempShiftEnabled),
            oledPixelShiftGuardEnabled = o.optBoolean("oledShift", d.oledPixelShiftGuardEnabled),
            animatedLoopBgUri = o.optString("loopBgUri", ""),
            collageCoversEnabled = o.optBoolean("collages", d.collageCoversEnabled),
            cameraCutoutRingEnabled = o.optBoolean("notchRing", d.cameraCutoutRingEnabled),
            colorBlindPalette = enumOr(o.optString("colorBlind"), d.colorBlindPalette),
            splitSwipeQueueEnabled = o.optBoolean("splitSwipe", d.splitSwipeQueueEnabled),
            autoSkipLowRatedEnabled = o.optBoolean("autoSkipLow", d.autoSkipLowRatedEnabled),
            pinnedMixKeys = pinned.take(5),
            pomodoroWorkMin = o.optInt("pomoWork", d.pomodoroWorkMin).coerceIn(5, 90),
            pomodoroBreakMin = o.optInt("pomoBreak", d.pomodoroBreakMin).coerceIn(1, 30),
            alarmEnabled = o.optBoolean("alarmOn", d.alarmEnabled),
            alarmHour = o.optInt("alarmHr", d.alarmHour).coerceIn(0, 23),
            alarmMinute = o.optInt("alarmMin", d.alarmMinute).coerceIn(0, 59),
            multiDiscGroupingEnabled = o.optBoolean("multiDisc", d.multiDiscGroupingEnabled),
            extendedSortOption = enumOr(o.optString("extSort"), d.extendedSortOption),
            autoBackupPlaylistsUri = o.optString("autoBkUri", ""),
            autoBackupPlaylistsEnabled = o.optBoolean("autoBkOn", d.autoBackupPlaylistsEnabled),
            hiResOnlyFilter = o.optBoolean("hiResOnly", d.hiResOnlyFilter),
            autoPlayOnCarBtEnabled = o.optBoolean("carBtPlay", d.autoPlayOnCarBtEnabled),
            nightProfileAfter11PmEnabled = o.optBoolean("nightProf", d.nightProfileAfter11PmEnabled),
            audioFocusBehavior = enumOr(o.optString("focusRule"), d.audioFocusBehavior),
            batterySaverAdaptEnabled = o.optBoolean("batAdapt", d.batterySaverAdaptEnabled),
            headphonePluginToastEnabled = o.optBoolean("hpToast", d.headphonePluginToastEnabled),
            activeProfile = enumOr(o.optString("profile"), d.activeProfile),
            tabDisplayMode = enumOr(o.optString("tabMode"), d.tabDisplayMode),
            customTabLabels = labels,
            npElementOrder = NpElementSlot.parseOrder(o.optString("npOrder")),
            showRemainingTime = o.optBoolean("showRem", d.showRemainingTime),
            showChapterMarkersOnSeekbar = o.optBoolean("chapMarks", d.showChapterMarkersOnSeekbar),
            buttonGlowStyle = enumOr(o.optString("glowStyle"), d.buttonGlowStyle),
            npIndicatorStyle = enumOr(o.optString("npInd"), d.npIndicatorStyle),
            scrollerHandedness = enumOr(o.optString("scrollHand"), d.scrollerHandedness),
            oneHandedPullDownEnabled = o.optBoolean("oneHand", d.oneHandedPullDownEnabled),
            seekStepSeconds = o.optInt("seekStep", d.seekStepSeconds).coerceIn(5, 60),
            prevRestartThresholdSec = o.optInt("prevThr", d.prevRestartThresholdSec).coerceIn(1, 10),
            shuffleAlgorithm = enumOr(o.optString("shufAlgo"), d.shuffleAlgorithm),
            albumShuffleEnabled = o.optBoolean("albumShuf", d.albumShuffleEnabled),
            folderContinuousPlayEnabled = o.optBoolean("folderCont", d.folderContinuousPlayEnabled),
            onlineLyricsFallbackEnabled = o.optBoolean("onlineLrc", d.onlineLyricsFallbackEnabled),
            themeUiClickSoundsEnabled = o.optBoolean("uiClicks", d.themeUiClickSoundsEnabled),
            guidedTourCompleted = o.optBoolean("tourDone", d.guidedTourCompleted),
            doubleTapSeekEnabled = o.optBoolean("dtSeekOn", d.doubleTapSeekEnabled),
            doubleTapSeekSeconds = o.optInt("dtSeekSec", d.doubleTapSeekSeconds).coerceIn(5, 60),
            doubleTapLeftAction = enumOr(o.optString("dtLeft"), d.doubleTapLeftAction),
            doubleTapRightAction = enumOr(o.optString("dtRight"), d.doubleTapRightAction),
            launcherIconStyle = enumOr(o.optString("launcherIcon"), d.launcherIconStyle),
            volumeBoostEnabled = o.optBoolean("boostOn", d.volumeBoostEnabled),
            volumeBoostPercent = o.optInt("boostPct", d.volumeBoostPercent).coerceIn(100, 500),
            volumeBoostPreset = enumOr(o.optString("boostPreset"), d.volumeBoostPreset),
            volumeBoostGlobalMode = o.optBoolean("boostGlobal", d.volumeBoostGlobalMode),
            volumeBoostSoftKneeLimiter = o.optBoolean("boostLim", d.volumeBoostSoftKneeLimiter),
            rotationLockMode = enumOr(o.optString("rotLock"), d.rotationLockMode),
            rotationTransitionStyle = enumOr(o.optString("rotTrans"), d.rotationTransitionStyle),
            landscapeSwapPanes = o.optBoolean("lsSwap", d.landscapeSwapPanes),
            landscapeSplitRatio = enumOr(o.optString("lsSplit"), d.landscapeSplitRatio),
            landscapeShowLyricsTab = o.optBoolean("lsLyr", d.landscapeShowLyricsTab),
            landscapeShowQueueTab = o.optBoolean("lsQ", d.landscapeShowQueueTab),
            landscapeSplitEnabled = o.optBoolean("lsSplitEn", d.landscapeSplitEnabled),
            landscapeLibrarySplitRatio = enumOr(o.optString("lsLibRatio"), d.landscapeLibrarySplitRatio),
            landscapeSwapLibraryPreview = o.optBoolean("lsLibSwap", d.landscapeSwapLibraryPreview),
            landscapeShowPreviewCard = o.optBoolean("lsPrevShow", d.landscapeShowPreviewCard),
            landscapeTabBarStyle = enumOr(o.optString("lsTabStyle"), d.landscapeTabBarStyle),
            landscapeCompactHeader = o.optBoolean("lsCompactHdr", d.landscapeCompactHeader),
            landscapeShowTextBannerShortcut = o.optBoolean("lsBannerBtn", d.landscapeShowTextBannerShortcut),
            landscapeImmersiveHideBars = o.optBoolean("lsImmersive", d.landscapeImmersiveHideBars),
            landscapePreviewDensity = enumOr(o.optString("lsPrevDens"), d.landscapePreviewDensity),
            landscapePreviewArtworkScale = o.optDouble("lsPrevArtScl", d.landscapePreviewArtworkScale.toDouble()).toFloat().coerceIn(0.75f, 1.35f),
            landscapePreviewAmbientTint = o.optBoolean("lsPrevTint", d.landscapePreviewAmbientTint),
            landscapePreviewShowVisualizer = o.optBoolean("lsPrevViz", d.landscapePreviewShowVisualizer),
            landscapePreviewShowSeekbar = o.optBoolean("lsPrevSeek", d.landscapePreviewShowSeekbar),
            landscapePreviewShowShuffleRepeat = o.optBoolean("lsPrevSR", d.landscapePreviewShowShuffleRepeat),
            landscapePreviewShowBoostPill = o.optBoolean("lsPrevBoost", d.landscapePreviewShowBoostPill),
            landscapeExpandAnimation = enumOr(o.optString("lsExpAnim"), d.landscapeExpandAnimation),
            landscapeBgDepthParallax = o.optBoolean("lsBgParallax", d.landscapeBgDepthParallax),
            landscapeLyricsSplitRatio = enumOr(o.optString("lsLyrRatio"), d.landscapeLyricsSplitRatio),
            notifRenderMode = enumOr(o.optString("nRender"), d.notifRenderMode),
            notifActionOrder = NotificationActionType.parseOrder(o.optString("nOrder")),
            notifVisibleActions = NotificationActionType.parseList(o.optString("nVis")),
            notifBgStyle = enumOr(o.optString("nBg"), d.notifBgStyle),
            notifTimeFormat = enumOr(o.optString("nTime"), d.notifTimeFormat),
            notifCompactView = o.optBoolean("nCompact", d.notifCompactView),
            fullScreenLyricsPreset = enumOr(o.optString("fsLyrPreset"), d.fullScreenLyricsPreset),
            fullScreenLyricsWeight = enumOr(o.optString("fsLyrWeight"), d.fullScreenLyricsWeight),
            fullScreenLyricsSizeSp = o.optDouble("fsLyrSize", d.fullScreenLyricsSizeSp.toDouble()).toFloat().coerceIn(18f, 44f),
            fullScreenLyricsAlignment = enumOr(o.optString("fsLyrAlign"), d.fullScreenLyricsAlignment),
            bannerPreset = enumOr(o.optString("bnPreset"), d.bannerPreset),
            bannerColorHex = o.optString("bnColor", d.bannerColorHex).ifBlank { d.bannerColorHex },
            bannerSpeed = o.optDouble("bnSpeed", d.bannerSpeed.toDouble()).toFloat().coerceIn(0.3f, 3.0f),
            bannerFontScale = o.optDouble("bnFontScale", d.bannerFontScale.toDouble()).toFloat().coerceIn(0.25f, 0.95f),
            bannerPortraitMode = o.optBoolean("bnPortrait", d.bannerPortraitMode),
            bannerMirrorText = o.optBoolean("bnMirror", d.bannerMirrorText),
            bannerSavedPhrases = bnSaved.take(16),
            bannerHistory = bnHist.take(12),
            proOptions = ProCustomizations.fromJsonObject(o.optJSONObject("proOpts"))
        )
    }

    fun encodeRules(rules: List<SmartPlaylistRule>): String {
        val arr = JSONArray()
        rules.forEach { r ->
            arr.put(JSONObject().apply {
                put("id", r.id)
                put("name", r.name)
                put("genre", r.genreContains)
                put("minPlay", r.minPlayCount)
                put("minRate", r.minRatingHalfStars)
                put("lossless", r.losslessOnly)
                put("days", r.addedWithinDays)
            })
        }
        return arr.toString()
    }

    fun decodeRules(raw: String?): List<SmartPlaylistRule> {
        if (raw.isNullOrBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    add(
                        SmartPlaylistRule(
                            id = o.optLong("id", i.toLong()),
                            name = o.optString("name", "Custom Smart Mix"),
                            genreContains = o.optString("genre", ""),
                            minPlayCount = o.optInt("minPlay", 0),
                            minRatingHalfStars = o.optInt("minRate", 0),
                            losslessOnly = o.optBoolean("lossless", false),
                            addedWithinDays = o.optInt("days", 0)
                        )
                    )
                }
            }
        }.getOrDefault(emptyList())
    }

    fun encodeHistory(history: List<SettingsHistoryEntry>): String {
        val arr = JSONArray()
        history.takeLast(12).forEach { h ->
            arr.put(JSONObject().apply {
                put("ts", h.timestampMs)
                put("sum", h.summary)
                put("prev", h.previousJson)
            })
        }
        return arr.toString()
    }

    fun decodeHistory(raw: String?): List<SettingsHistoryEntry> {
        if (raw.isNullOrBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    add(SettingsHistoryEntry(o.optLong("ts"), o.optString("sum"), o.optString("prev")))
                }
            }
        }.getOrDefault(emptyList())
    }

    private inline fun <reified T : Enum<T>> enumOr(name: String, fallback: T): T =
        enumValues<T>().firstOrNull { it.name == name } ?: fallback
}
