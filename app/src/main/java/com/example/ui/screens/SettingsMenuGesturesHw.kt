package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.domain.model.AppPreferences
import com.example.domain.model.AudioFocusBehavior
import com.example.domain.model.GestureMap
import com.example.domain.model.HeadsetClickAction
import com.example.domain.model.ShuffleAlgorithm
import com.example.domain.model.SkinConfig
import com.example.domain.model.StudioConfig

@Composable
internal fun SettingsMenuGesturesHwScreen(
    prefs: AppPreferences,
    highlightId: String?,
    listState: LazyListState,
    onBack: () -> Unit,
    onOpenDrivingMode: () -> Unit,
    onUpdateSkin: ((SkinConfig) -> SkinConfig) -> Unit,
    onUpdateStudio: ((StudioConfig) -> StudioConfig) -> Unit = {},
    onUpdateGestures: ((GestureMap) -> GestureMap) -> Unit,
    onSetAutoPauseOnDisconnect: (Boolean) -> Unit,
    onSetAutoResumeOnReconnect: (Boolean) -> Unit,
    onSetShakeToSkip: (Boolean, Float?) -> Unit,
    onSetHeadsetActions: (HeadsetClickAction, HeadsetClickAction, HeadsetClickAction) -> Unit,
    onSetDrivingMode: (Boolean) -> Unit,
    onResetSection: () -> Unit
) {
    val skin = prefs.skin
    val studio = prefs.studio
    val keys = listOf("m6_gesture_map", "m6_swipe_thresh", "m6_notification", "m6_bt_resume", "m6_driving", "m6_sleep_fade", "m6_ecosystem")
    LaunchedEffect(highlightId) {
        val mapped = when (highlightId) {
            "m6_shake_skip", "m6_vol_skip" -> "m6_swipe_thresh"
            "m6_lockscreen" -> "m6_notification"
            "m6_headset_clicks" -> "m6_bt_resume"
            else -> highlightId
        }
        val idx = keys.indexOf(mapped)
        if (idx >= 0) listState.animateScrollToItem(idx)
    }

    OneUiSubpageScaffold(
        menu = SettingsMenuId.GESTURES_HW,
        onBack = onBack,
        onResetSection = onResetSection,
        listState = listState
    ) {
        item(key = "m6_cover_gestures") {
            CoverArtGesturesCard(
                studio = studio,
                onUpdateStudio = onUpdateStudio
            )
        }

        item(key = "m6_notif_studio") {
            NotificationPlayerStudioCard(
                studio = studio,
                skin = skin,
                onUpdateStudio = onUpdateStudio,
                onUpdateSkin = onUpdateSkin
            )
        }

        item(key = "m6_gesture_map") {
            GestureMapperCard(gestures = prefs.gestures, onUpdateGestures = onUpdateGestures)
        }

        item(key = "m6_swipe_thresh") {
            OneUiSectionHeader("Touch & Motion Sensors")
            Spacer(modifier = Modifier.height(4.dp))
            OneUiHighlightCard(highlighted = highlightId in listOf("m6_swipe_thresh", "m6_shake_skip", "m6_vol_skip")) {
                OneUiSliderRow(
                    label = "Swipe Sensitivity Threshold",
                    valueText = "${skin.swipeThresholdDp.toInt()} dp",
                    value = skin.swipeThresholdDp,
                    range = 32f..120f,
                    onValueChange = { v -> onUpdateSkin { it.copy(swipeThresholdDp = v) } }
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                OneUiToggleRow(
                    title = "Shake to Skip",
                    subtitle = "Shake phone firmly to skip to the next track",
                    checked = prefs.shakeToSkipEnabled,
                    onCheckedChange = { onSetShakeToSkip(it, prefs.shakeSensitivity) }
                )
                if (prefs.shakeToSkipEnabled) {
                    OneUiSliderRow(
                        label = "Shake Force (Lower = More Sensitive)",
                        valueText = String.format("%.1f G", prefs.shakeSensitivity),
                        value = prefs.shakeSensitivity,
                        range = 1.5f..4.0f,
                        onValueChange = { s -> onSetShakeToSkip(true, s) }
                    )
                    OneUiToggleRow(
                        title = "Pocket Proximity Guard",
                        subtitle = "Suppress accidental skips when proximity sensor is covered",
                        checked = skin.shakePocketGuard,
                        onCheckedChange = { v -> onUpdateSkin { it.copy(shakePocketGuard = v) } }
                    )
                    FallbackBadge("Uses accelerometer + proximity sensor when available")
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                OneUiToggleRow(
                    title = "Volume Key Long-Press Skip",
                    subtitle = "Hold Vol+/Vol− to skip; short press always adjusts volume",
                    checked = skin.volumeKeyLongPressSkip,
                    onCheckedChange = { v -> onUpdateSkin { it.copy(volumeKeyLongPressSkip = v) } }
                )
            }
        }

        item(key = "m6_notification") {
            OneUiSectionHeader("Notification & Lock Screen")
            Spacer(modifier = Modifier.height(4.dp))
            OneUiHighlightCard(highlighted = highlightId in listOf("m6_notification", "m6_lockscreen")) {
                OneUiToggleRow(
                    title = "Android 13+ Wavy Seekbar",
                    subtitle = "Enable animated media notification progress wave",
                    checked = skin.notifWavySeekbar,
                    onCheckedChange = { v -> onUpdateSkin { it.copy(notifWavySeekbar = v) } }
                )
                OneUiToggleRow(
                    title = "Show Prev/Next Buttons in Notification",
                    subtitle = "Display full transport controls in compact shade",
                    checked = skin.notifShowPrevNext,
                    onCheckedChange = { v -> onUpdateSkin { it.copy(notifShowPrevNext = v) } }
                )
                NotificationAndLockScreenCard(skin = skin, onUpdateSkin = onUpdateSkin)
            }
        }

        item(key = "m6_bt_resume") {
            OneUiSectionHeader("Bluetooth & Headset")
            Spacer(modifier = Modifier.height(4.dp))
            OneUiHighlightCard(highlighted = highlightId in listOf("m6_bt_resume", "m6_headset_clicks")) {
                OneUiToggleRow("Auto-Pause on Disconnect", "Pause when headphones or Bluetooth disconnect", prefs.autoPauseOnDisconnect, onSetAutoPauseOnDisconnect)
                OneUiToggleRow("Auto-Resume on Reconnect", "Resume playback automatically on reconnect", prefs.autoResumeOnReconnect, onSetAutoResumeOnReconnect)
                if (prefs.autoResumeOnReconnect) {
                    OneUiSliderRow(
                        label = "Reconnect Resume Delay",
                        valueText = "${skin.btReconnectDelaySec}s",
                        value = skin.btReconnectDelaySec.toFloat(),
                        range = 0f..5f,
                        onValueChange = { v -> onUpdateSkin { it.copy(btReconnectDelaySec = v.toInt()) } }
                    )
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                HwHeadsetRow("Single Click", prefs.headsetSingleClick) { onSetHeadsetActions(it, prefs.headsetDoubleClick, prefs.headsetTripleClick) }
                HwHeadsetRow("Double Click", prefs.headsetDoubleClick) { onSetHeadsetActions(prefs.headsetSingleClick, it, prefs.headsetTripleClick) }
                HwHeadsetRow("Triple Click", prefs.headsetTripleClick) { onSetHeadsetActions(prefs.headsetSingleClick, prefs.headsetDoubleClick, it) }
            }
        }

        item(key = "m6_driving") {
            OneUiHighlightCard(highlighted = highlightId == "m6_driving") {
                OneUiToggleRow("Driving Mode Shortcut", "Large-button glance controls", prefs.drivingModeEnabled, onSetDrivingMode)
                OneUiToggleRow("Auto-Launch on Car Bluetooth", "Open Driving Mode automatically when paired to a car stereo", skin.autoLaunchDrivingOnCarBt) { v -> onUpdateSkin { it.copy(autoLaunchDrivingOnCarBt = v) } }
                if (prefs.drivingModeEnabled) {
                    OutlinedButton(
                        onClick = onOpenDrivingMode,
                        shape = RoundedCornerShape(22.dp),
                        modifier = Modifier.fillMaxWidth().testTag("launch_driving_mode_button")
                    ) {
                        Icon(Icons.Rounded.DirectionsCar, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Launch Driving Mode")
                    }
                }
            }
        }

        item(key = "m6_sleep_fade") {
            OneUiSectionHeader("Sleep Timer & Widget")
            Spacer(modifier = Modifier.height(4.dp))
            OneUiHighlightCard(highlighted = highlightId == "m6_sleep_fade") {
                OneUiSliderRow(
                    label = "Sleep Timer Fade-Out",
                    valueText = "${skin.sleepFadeOutSec}s",
                    value = skin.sleepFadeOutSec.toFloat(),
                    range = 5f..60f,
                    onValueChange = { v -> onUpdateSkin { it.copy(sleepFadeOutSec = v.toInt()) } }
                )
                OneUiToggleRow(
                    title = "Shake to Extend Sleep Timer",
                    subtitle = "Adds +5 minutes when shaken during the fade-out",
                    checked = skin.sleepShakeToExtend,
                    onCheckedChange = { v -> onUpdateSkin { it.copy(sleepShakeToExtend = v) } }
                )
            }
        }

        item(key = "m6_ecosystem") {
            OneUiSectionHeader("Transport Rules & Ecosystem")
            Spacer(modifier = Modifier.height(4.dp))
            OneUiHighlightCard(highlighted = highlightId == "m6_ecosystem") {
                OneUiChipSelectorRow(
                    label = "Audio Focus Behavior",
                    options = AudioFocusBehavior.entries.map { it.label },
                    selectedIndex = AudioFocusBehavior.entries.indexOf(studio.audioFocusBehavior),
                    onSelect = { i -> onUpdateStudio { it.copy(audioFocusBehavior = AudioFocusBehavior.entries[i]) } }
                )
                OneUiChipSelectorRow(
                    label = "Shuffle Algorithm",
                    options = ShuffleAlgorithm.entries.map { it.label },
                    selectedIndex = ShuffleAlgorithm.entries.indexOf(studio.shuffleAlgorithm),
                    onSelect = { i -> onUpdateStudio { it.copy(shuffleAlgorithm = ShuffleAlgorithm.entries[i]) } }
                )
                OneUiSliderRow(
                    label = "Quick Seek Step",
                    valueText = "${studio.seekStepSeconds}s",
                    value = studio.seekStepSeconds.toFloat(),
                    range = 5f..30f,
                    onValueChange = { v -> onUpdateStudio { it.copy(seekStepSeconds = v.toInt()) } }
                )
                OneUiSliderRow(
                    label = "Restart Track Threshold",
                    valueText = "${studio.prevRestartThresholdSec}s",
                    value = studio.prevRestartThresholdSec.toFloat(),
                    range = 1f..10f,
                    onValueChange = { v -> onUpdateStudio { it.copy(prevRestartThresholdSec = v.toInt()) } }
                )
                OneUiToggleRow("Auto-Play on Car Bluetooth", "Resume last track when paired with car stereo", studio.autoPlayOnCarBtEnabled) { v -> onUpdateStudio { it.copy(autoPlayOnCarBtEnabled = v) } }
                OneUiToggleRow("Album Shuffle Mode", "Shuffle complete albums instead of single songs", studio.albumShuffleEnabled) { v -> onUpdateStudio { it.copy(albumShuffleEnabled = v) } }
                OneUiToggleRow("Continuous Folder Playback", "Advance automatically to the next folder", studio.folderContinuousPlayEnabled) { v -> onUpdateStudio { it.copy(folderContinuousPlayEnabled = v) } }
                OneUiToggleRow("Headphone Plug-In Toast", "Show quick route notice when headset connects", studio.headphonePluginToastEnabled) { v -> onUpdateStudio { it.copy(headphonePluginToastEnabled = v) } }
                FallbackBadge("Active: Quick Settings Tile, App Shortcuts (Play/Search/Wrapped), and Tasker/MacroDroid intents. Wear OS / Cast / Android Auto appear automatically when paired.")
            }
        }
    }
}

@Composable
private fun HwHeadsetRow(
    label: String,
    selected: HeadsetClickAction,
    onSelect: (HeadsetClickAction) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }
    Row(
        modifier = Modifier.fillMaxWidth(),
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
                        text = { Text(action.label, color = if (action == selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface) },
                        onClick = { onSelect(action); expanded = false }
                    )
                }
            }
        }
    }
}
