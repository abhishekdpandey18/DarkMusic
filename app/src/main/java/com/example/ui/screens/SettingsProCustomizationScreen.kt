package com.example.ui.screens

import androidx.activity.compose.PredictiveBackHandler
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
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
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.domain.model.PRO_CUSTOMIZATION_CATALOG
import com.example.domain.model.PRO_OPTIONS_BY_ID
import com.example.domain.model.ProCustomizations
import com.example.domain.model.ProOptionControl
import com.example.domain.model.ProOptionDef
import com.example.domain.model.ProOptionGroup
import com.example.domain.model.StudioConfig
import com.example.ui.components.oneUiPredictiveBack
import com.example.ui.components.oneUiPressScale
import com.example.ui.theme.LocalReadableAccent
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import java.util.Locale
import kotlin.math.roundToInt

/**
 * Clean Samsung One UI screen housing 100 neatly grouped, persisted customization options.
 * Short labels, inset dividers, category pills, instant search, and zero text clutter.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsProCustomizationScreen(
    studio: StudioConfig,
    initialHighlightId: String? = null,
    onUpdateStudio: ((StudioConfig) -> StudioConfig) -> Unit,
    onBack: () -> Unit
) {
    val pro = studio.proOptions
    val initialGroup = remember(initialHighlightId) {
        initialHighlightId?.let { PRO_OPTIONS_BY_ID[it]?.group } ?: ProOptionGroup.PLAYBACK
    }
    var selectedGroup by remember(initialHighlightId) { mutableStateOf(initialGroup) }
    var filterQuery by remember { mutableStateOf("") }
    var showResetDialog by remember { mutableStateOf(false) }
    var activeHighlight by remember(initialHighlightId) { mutableStateOf(initialHighlightId) }

    LaunchedEffect(initialHighlightId) {
        if (initialHighlightId != null) {
            activeHighlight = initialHighlightId
            delay(2200L)
            activeHighlight = null
        }
    }

    var backProgress by remember { mutableFloatStateOf(0f) }
    var backEdge by remember { mutableIntStateOf(0) }
    PredictiveBackHandler { progress ->
        try {
            progress.collect { event ->
                backProgress = event.progress
                backEdge = event.swipeEdge
            }
            backProgress = 0f
            onBack()
        } catch (_: CancellationException) {
            backProgress = 0f
        }
    }

    val listState = rememberLazyListState()
    val showHeaderDivider by remember(listState) {
        derivedStateOf {
            listState.firstVisibleItemIndex > 0 || listState.firstVisibleItemScrollOffset > 12
        }
    }

    val q = remember(filterQuery) { filterQuery.trim().lowercase() }
    val visibleOptions = remember(selectedGroup, q) {
        if (q.isEmpty()) {
            PRO_CUSTOMIZATION_CATALOG.filter { it.group == selectedGroup }
        } else {
            PRO_CUSTOMIZATION_CATALOG.filter { def ->
                def.title.lowercase().contains(q) ||
                    def.keywords.lowercase().contains(q) ||
                    def.group.label.lowercase().contains(q)
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .oneUiPredictiveBack(backProgress, backEdge)
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        // Minimal One UI Top Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = onBack,
                modifier = Modifier.testTag("pro_settings_back_btn")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = stringResource(R.string.action_back),
                    tint = MaterialTheme.colorScheme.onBackground
                )
            }
            Text(
                text = "More Customization",
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.weight(1f)
            )
            IconButton(
                onClick = { showResetDialog = true },
                modifier = Modifier.testTag("pro_settings_reset_btn")
            ) {
                Icon(
                    imageVector = Icons.Rounded.RestartAlt,
                    contentDescription = "Reset options",
                    tint = LocalReadableAccent.current
                )
            }
        }

        // Clean search bar
        OutlinedTextField(
            value = filterQuery,
            onValueChange = { filterQuery = it },
            placeholder = { Text("Filter options") },
            leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
            trailingIcon = {
                if (filterQuery.isNotEmpty()) {
                    IconButton(onClick = { filterQuery = "" }) {
                        Icon(Icons.Rounded.Clear, contentDescription = "Clear filter")
                    }
                }
            },
            singleLine = true,
            shape = RoundedCornerShape(28.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 4.dp)
                .testTag("pro_settings_search_input")
        )

        // Category pills (hidden while searching across all 100)
        if (q.isEmpty()) {
            val pillScroll = rememberScrollState()
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(pillScroll)
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                ProOptionGroup.entries.forEach { group ->
                    val selected = group == selectedGroup
                    val modCount = pro.modifiedCount(group)
                    val bg by animateColorAsState(
                        targetValue = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                        animationSpec = tween(180),
                        label = "proTabBg"
                    )
                    val fg by animateColorAsState(
                        targetValue = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                        animationSpec = tween(180),
                        label = "proTabFg"
                    )
                    val interaction = remember { MutableInteractionSource() }
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = bg,
                        modifier = Modifier
                            .oneUiPressScale(interaction, 0.96f)
                            .clip(RoundedCornerShape(20.dp))
                            .clickable(
                                interactionSource = interaction,
                                indication = androidx.compose.material3.ripple(),
                                onClick = { selectedGroup = group }
                            )
                            .testTag("pro_group_${group.id}")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = group.label,
                                style = MaterialTheme.typography.labelLarge.copy(
                                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
                                ),
                                color = fg
                            )
                            if (modCount > 0) {
                                Box(
                                    modifier = Modifier
                                        .size(6.dp)
                                        .clip(CircleShape)
                                        .background(if (selected) MaterialTheme.colorScheme.onPrimary else LocalReadableAccent.current)
                                )
                            }
                        }
                    }
                }
            }
        }

        if (showHeaderDivider) {
            HorizontalDivider(
                thickness = 0.5.dp,
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)
            )
        }

        LazyColumn(
            state = listState,
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier
                .fillMaxSize()
                .imePadding()
        ) {
            if (visibleOptions.isEmpty()) {
                item(key = "pro_empty") {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 48.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "No results for \"$filterQuery\"",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            } else {
                item(key = "pro_group_header") {
                    OneUiSectionHeader(if (q.isEmpty()) selectedGroup.label else "Matches")
                }

                item(key = "pro_group_card_${if (q.isEmpty()) selectedGroup.id else "search"}") {
                    Surface(
                        shape = RoundedCornerShape(24.dp),
                        color = MaterialTheme.colorScheme.surface,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                        ) {
                            visibleOptions.forEachIndexed { idx, def ->
                                val isHighlighted = activeHighlight == def.id
                                ProOptionRow(
                                    def = def,
                                    pro = pro,
                                    highlighted = isHighlighted,
                                    showGroupLabel = q.isNotEmpty(),
                                    onUpdatePro = { transform ->
                                        onUpdateStudio { cur -> cur.copy(proOptions = transform(cur.proOptions)) }
                                    }
                                )
                                if (idx < visibleOptions.lastIndex) {
                                    HorizontalDivider(
                                        thickness = 0.5.dp,
                                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
                                    )
                                }
                            }
                        }
                    }
                }

                if (q.isEmpty() && pro.modifiedCount(selectedGroup) > 0) {
                    item(key = "pro_reset_group_btn") {
                        OutlinedButton(
                            onClick = {
                                onUpdateStudio { cur ->
                                    cur.copy(proOptions = cur.proOptions.resetGroup(selectedGroup))
                                }
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Reset ${selectedGroup.label}")
                        }
                    }
                }

                item { Spacer(modifier = Modifier.height(20.dp)) }
            }
        }
    }

    if (showResetDialog) {
        AlertDialog(
            onDismissRequest = { showResetDialog = false },
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            title = { Text("Reset customization?") },
            text = { Text("Restore all ${PRO_CUSTOMIZATION_CATALOG.size} options to defaults.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        showResetDialog = false
                        onUpdateStudio { it.copy(proOptions = ProCustomizations()) }
                    }
                ) { Text("Reset", color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = {
                TextButton(onClick = { showResetDialog = false }) { Text("Cancel") }
            }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ProOptionRow(
    def: ProOptionDef,
    pro: ProCustomizations,
    highlighted: Boolean,
    showGroupLabel: Boolean,
    onUpdatePro: ((ProCustomizations) -> ProCustomizations) -> Unit
) {
    val highlightMod = if (highlighted) {
        Modifier
            .clip(RoundedCornerShape(12.dp))
            .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.25f))
            .border(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.6f), RoundedCornerShape(12.dp))
            .padding(horizontal = 8.dp, vertical = 4.dp)
    } else {
        Modifier.padding(vertical = 6.dp)
    }

    Column(modifier = Modifier.fillMaxWidth().then(highlightMod)) {
        val subtitle = if (showGroupLabel) def.group.label else ""
        when (val ctrl = def.control) {
            is ProOptionControl.Toggle -> {
                OneUiToggleRow(
                    title = def.title,
                    subtitle = subtitle,
                    checked = pro.getBool(def.id),
                    onCheckedChange = { v -> onUpdatePro { it.withToggle(def.id, v) } }
                )
            }

            is ProOptionControl.Slider -> {
                val raw = pro.getFloat(def.id)
                val formatted = if (ctrl.decimals > 0) {
                    String.format(Locale.US, "%.${ctrl.decimals}f%s", raw, ctrl.unit)
                } else {
                    "${raw.roundToInt()}${ctrl.unit}"
                }
                OneUiSliderRow(
                    label = if (showGroupLabel) "${def.title} · ${def.group.label}" else def.title,
                    valueText = formatted,
                    value = raw,
                    range = ctrl.min..ctrl.max,
                    onValueChange = { next ->
                        val snapped = if (ctrl.step > 0f) {
                            ((next / ctrl.step).roundToInt() * ctrl.step).coerceIn(ctrl.min, ctrl.max)
                        } else {
                            next.coerceIn(ctrl.min, ctrl.max)
                        }
                        onUpdatePro { it.withNumber(def.id, snapped) }
                    }
                )
            }

            is ProOptionControl.Choice -> {
                val current = pro.getChoice(def.id)
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = if (showGroupLabel) "${def.title} · ${def.group.label}" else def.title,
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        ctrl.options.forEach { option ->
                            FilterChip(
                                selected = current == option,
                                onClick = { onUpdatePro { it.withChoice(def.id, option) } },
                                label = { Text(option) },
                                modifier = Modifier.testTag("pro_opt_${def.id}_${option.lowercase()}")
                            )
                        }
                    }
                }
            }
        }
    }
}
