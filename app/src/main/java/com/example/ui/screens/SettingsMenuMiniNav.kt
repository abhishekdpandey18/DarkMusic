package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.domain.model.AppPreferences
import com.example.domain.model.BackBehaviorOption
import com.example.domain.model.ButtonGlowStyle
import com.example.domain.model.FastScrollStyle
import com.example.domain.model.HeaderCollapseMode
import com.example.domain.model.LibraryTab
import com.example.domain.model.MiniPlayerStyle
import com.example.domain.model.MiniProgressPosition
import com.example.domain.model.NavLayoutMode
import com.example.domain.model.NowPlayingIndicatorStyle
import com.example.domain.model.ScrollerHandedness
import com.example.domain.model.SearchBarPlacement
import com.example.domain.model.SkinConfig
import com.example.domain.model.StartupScreenOption
import com.example.domain.model.StudioConfig
import com.example.domain.model.TabDisplayMode

@Composable
internal fun SettingsMenuMiniNavScreen(
    prefs: AppPreferences,
    highlightId: String?,
    listState: LazyListState,
    onBack: () -> Unit,
    onSetTabOrder: (List<LibraryTab>) -> Unit,
    onUpdateSkin: ((SkinConfig) -> SkinConfig) -> Unit,
    onUpdateStudio: ((StudioConfig) -> StudioConfig) -> Unit = {},
    onResetSection: () -> Unit
) {
    val skin = prefs.skin
    val studio = prefs.studio
    val keys = listOf("preview", "m3_mini_style", "m3_tabs_order", "m3_nav_mode", "m3_startup_screen", "m3_back_behavior", "m3_micro_controls")
    LaunchedEffect(highlightId) {
        val mapped = when (highlightId) {
            "m3_mini_margin", "m3_mini_progress", "m3_mini_buttons" -> "m3_mini_style"
            "m3_composers_tab" -> "m3_tabs_order"
            "m3_header_mode" -> "m3_nav_mode"
            "m3_fast_scroll", "m3_search_pos" -> "m3_startup_screen"
            else -> highlightId
        }
        val idx = keys.indexOf(mapped)
        if (idx >= 0) listState.animateScrollToItem(idx)
    }

    OneUiSubpageScaffold(
        menu = SettingsMenuId.MINI_NAV,
        onBack = onBack,
        onResetSection = onResetSection,
        listState = listState
    ) {
        item(key = "preview") {
            val shape = when (skin.miniPlayerStyle) {
                MiniPlayerStyle.FULL_WIDTH -> RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp)
                MiniPlayerStyle.DOCKED_PILL -> RoundedCornerShape(skin.cornerRadiusDp.dp)
                MiniPlayerStyle.FLOATING_GLASS -> RoundedCornerShape(28.dp)
            }
            Surface(shape = shape, color = MaterialTheme.colorScheme.surface, tonalElevation = 3.dp, modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    if (skin.miniProgressPosition == MiniProgressPosition.TOP) {
                        LinearProgressIndicator(progress = { 0.58f }, modifier = Modifier.fillMaxWidth().height(2.5.dp))
                    }
                    Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Icon(Icons.Rounded.MusicNote, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Mini Player Preview", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
                            Text("${skin.miniPlayerStyle.label} · ${skin.miniProgressPosition.label}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(22.dp))
                        if (skin.miniShowNext) Icon(Icons.Rounded.SkipNext, contentDescription = null, modifier = Modifier.size(22.dp))
                    }
                    if (skin.miniProgressPosition == MiniProgressPosition.BOTTOM) {
                        LinearProgressIndicator(progress = { 0.58f }, modifier = Modifier.fillMaxWidth().height(2.5.dp))
                    }
                }
            }
        }

        item(key = "m3_mini_style") {
            OneUiSectionHeader("Mini Player")
            Spacer(modifier = Modifier.height(4.dp))
            OneUiHighlightCard(highlighted = highlightId in listOf("m3_mini_style", "m3_mini_margin", "m3_mini_progress", "m3_mini_buttons")) {
                OneUiChipSelectorRow(
                    label = "Mini Player Style",
                    options = MiniPlayerStyle.entries.map { it.label },
                    selectedIndex = MiniPlayerStyle.entries.indexOf(skin.miniPlayerStyle),
                    onSelect = { i -> onUpdateSkin { it.copy(miniPlayerStyle = MiniPlayerStyle.entries[i]) } }
                )
                OneUiSliderRow(
                    label = "Bottom Margin",
                    valueText = "${skin.miniPlayerBottomMarginDp.toInt()} dp",
                    value = skin.miniPlayerBottomMarginDp,
                    range = 0f..32f,
                    onValueChange = { v -> onUpdateSkin { it.copy(miniPlayerBottomMarginDp = v) } }
                )
                OneUiChipSelectorRow(
                    label = "Progress Bar Position",
                    options = MiniProgressPosition.entries.map { it.label },
                    selectedIndex = MiniProgressPosition.entries.indexOf(skin.miniProgressPosition),
                    onSelect = { i -> onUpdateSkin { it.copy(miniProgressPosition = MiniProgressPosition.entries[i]) } }
                )
                OneUiToggleRow("Show Favorite Button", "Add quick heart action on the mini player", skin.miniShowFavorite) { v -> onUpdateSkin { it.copy(miniShowFavorite = v) } }
                OneUiToggleRow("Show Previous Button", "Include skip-back button on the mini player", skin.miniShowPrev) { v -> onUpdateSkin { it.copy(miniShowPrev = v) } }
                OneUiToggleRow("Show Next Button", "Include skip-next button on the mini player", skin.miniShowNext) { v -> onUpdateSkin { it.copy(miniShowNext = v) } }
            }
        }

        item(key = "m3_tabs_order") {
            OneUiSectionHeader("Library Tabs & Composers")
            Spacer(modifier = Modifier.height(4.dp))
            OneUiHighlightCard(highlighted = highlightId in listOf("m3_tabs_order", "m3_composers_tab")) {
                Text(
                    "Reorder or hide tabs (including Composers). At least one tab stays visible.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                val visibleCount = prefs.tabOrder.count { it !in skin.hiddenTabs }
                prefs.tabOrder.forEachIndexed { idx, tab ->
                    val isHidden = tab in skin.hiddenTabs
                    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            "${idx + 1}. ${tab.label}",
                            style = MaterialTheme.typography.bodyLarge,
                            color = if (isHidden) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(onClick = {
                            val next = skin.hiddenTabs.toMutableSet()
                            if (isHidden) next.remove(tab) else if (visibleCount > 1) next.add(tab)
                            onUpdateSkin { it.copy(hiddenTabs = next) }
                        }) {
                            Icon(if (isHidden) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility, contentDescription = "Toggle ${tab.label}")
                        }
                        IconButton(enabled = idx > 0, onClick = {
                            val next = prefs.tabOrder.toMutableList()
                            next.add(idx - 1, next.removeAt(idx))
                            onSetTabOrder(next)
                        }) { Icon(Icons.Rounded.KeyboardArrowUp, contentDescription = "Move up") }
                        IconButton(enabled = idx < prefs.tabOrder.lastIndex, onClick = {
                            val next = prefs.tabOrder.toMutableList()
                            next.add(idx + 1, next.removeAt(idx))
                            onSetTabOrder(next)
                        }) { Icon(Icons.Rounded.KeyboardArrowDown, contentDescription = "Move down") }
                    }
                }
            }
        }

        item(key = "m3_nav_mode") {
            OneUiSectionHeader("Navigation Layout")
            Spacer(modifier = Modifier.height(4.dp))
            OneUiHighlightCard(highlighted = highlightId in listOf("m3_nav_mode", "m3_header_mode")) {
                OneUiChipSelectorRow(
                    label = "Navigation Mode",
                    options = NavLayoutMode.entries.map { it.label },
                    selectedIndex = NavLayoutMode.entries.indexOf(skin.navLayoutMode),
                    onSelect = { i -> onUpdateSkin { it.copy(navLayoutMode = NavLayoutMode.entries[i]) } }
                )
                OneUiChipSelectorRow(
                    label = "Header Behavior",
                    options = HeaderCollapseMode.entries.map { it.label },
                    selectedIndex = HeaderCollapseMode.entries.indexOf(skin.headerCollapseMode),
                    onSelect = { i -> onUpdateSkin { it.copy(headerCollapseMode = HeaderCollapseMode.entries[i]) } }
                )
            }
        }

        item(key = "m3_startup_screen") {
            OneUiSectionHeader("Startup, Scroll & Search")
            Spacer(modifier = Modifier.height(4.dp))
            OneUiHighlightCard(highlighted = highlightId in listOf("m3_startup_screen", "m3_fast_scroll", "m3_search_pos")) {
                OneUiChipSelectorRow(
                    label = "Startup Screen",
                    options = StartupScreenOption.entries.map { it.label },
                    selectedIndex = StartupScreenOption.entries.indexOf(skin.startupScreen),
                    onSelect = { i -> onUpdateSkin { it.copy(startupScreen = StartupScreenOption.entries[i]) } }
                )
                OneUiChipSelectorRow(
                    label = "Fast-Scroll Index Style",
                    options = FastScrollStyle.entries.map { it.label },
                    selectedIndex = FastScrollStyle.entries.indexOf(skin.fastScrollStyle),
                    onSelect = { i -> onUpdateSkin { it.copy(fastScrollStyle = FastScrollStyle.entries[i]) } }
                )
                OneUiChipSelectorRow(
                    label = "Search Bar Placement",
                    options = SearchBarPlacement.entries.map { it.label },
                    selectedIndex = SearchBarPlacement.entries.indexOf(skin.searchBarPlacement),
                    onSelect = { i -> onUpdateSkin { it.copy(searchBarPlacement = SearchBarPlacement.entries[i]) } }
                )
            }
        }

        item(key = "m3_back_behavior") {
            OneUiHighlightCard(highlighted = highlightId == "m3_back_behavior") {
                OneUiChipSelectorRow(
                    label = "Back Button Behavior",
                    options = BackBehaviorOption.entries.map { it.label },
                    selectedIndex = BackBehaviorOption.entries.indexOf(skin.backBehavior),
                    onSelect = { i -> onUpdateSkin { it.copy(backBehavior = BackBehaviorOption.entries[i]) } }
                )
            }
        }

        item(key = "m3_micro_controls") {
            OneUiSectionHeader("One-Handed & Micro-Controls")
            Spacer(modifier = Modifier.height(4.dp))
            OneUiHighlightCard(highlighted = highlightId == "m3_micro_controls") {
                OneUiChipSelectorRow(
                    label = "Library Tab Style",
                    options = TabDisplayMode.entries.map { it.label },
                    selectedIndex = TabDisplayMode.entries.indexOf(studio.tabDisplayMode),
                    onSelect = { i -> onUpdateStudio { it.copy(tabDisplayMode = TabDisplayMode.entries[i]) } }
                )
                OneUiChipSelectorRow(
                    label = "Fast-Scroller Handedness",
                    options = ScrollerHandedness.entries.map { it.label },
                    selectedIndex = ScrollerHandedness.entries.indexOf(studio.scrollerHandedness),
                    onSelect = { i -> onUpdateStudio { it.copy(scrollerHandedness = ScrollerHandedness.entries[i]) } }
                )
                OneUiChipSelectorRow(
                    label = "Button Touch Style",
                    options = ButtonGlowStyle.entries.map { it.label },
                    selectedIndex = ButtonGlowStyle.entries.indexOf(studio.buttonGlowStyle),
                    onSelect = { i -> onUpdateStudio { it.copy(buttonGlowStyle = ButtonGlowStyle.entries[i]) } }
                )
                OneUiChipSelectorRow(
                    label = "Active Track Indicator",
                    options = NowPlayingIndicatorStyle.entries.map { it.label },
                    selectedIndex = NowPlayingIndicatorStyle.entries.indexOf(studio.npIndicatorStyle),
                    onSelect = { i -> onUpdateStudio { it.copy(npIndicatorStyle = NowPlayingIndicatorStyle.entries[i]) } }
                )
                OneUiToggleRow("One-Handed Pull-Down Header", "Easy thumb reach for One UI headers", studio.oneHandedPullDownEnabled) { v -> onUpdateStudio { it.copy(oneHandedPullDownEnabled = v) } }
                OneUiToggleRow("Show Remaining Track Time", "Display −MM:SS countdown instead of total length", studio.showRemainingTime) { v -> onUpdateStudio { it.copy(showRemainingTime = v) } }
                OneUiToggleRow("Bookmark Markers on Seekbar", "Render subtle dots for saved track timestamps", studio.showChapterMarkersOnSeekbar) { v -> onUpdateStudio { it.copy(showChapterMarkersOnSeekbar = v) } }
            }
        }
    }
}
