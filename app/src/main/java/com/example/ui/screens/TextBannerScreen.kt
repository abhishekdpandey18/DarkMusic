package com.example.ui.screens

import android.content.pm.ActivityInfo
import android.view.WindowManager
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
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
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Flip
import androidx.compose.material.icons.rounded.Fullscreen
import androidx.compose.material.icons.rounded.ScreenRotation
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import com.example.domain.model.BannerAnimationPreset
import com.example.domain.model.RotationLockMode
import com.example.domain.model.StudioConfig
import com.example.ui.components.KineticBannerDisplay
import com.example.ui.components.findHostActivity
import com.example.ui.components.parseHexColorOrDefault
import com.example.ui.theme.AccentCyan
import com.example.ui.theme.AmoledBackground
import com.example.ui.theme.AmoledSurface
import com.example.ui.theme.AmoledSurfaceHighest
import kotlinx.coroutines.delay

private val BANNER_COLOR_SWATCHES = listOf(
    "#00E5FF" to "Cyan",
    "#FFFFFF" to "White",
    "#FF3D81" to "Neon Pink",
    "#FFD600" to "Amber",
    "#00E676" to "Acid Green",
    "#FF5252" to "Red"
)

/**
 * Standalone Full-Screen Horizontal Marquee ("Text Banner / Say-It-Loud Mode").
 * Operates completely independently of music playback, reusing the shared KineticTextEngine.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TextBannerScreen(
    studio: StudioConfig,
    onUpdateStudio: ((StudioConfig) -> StudioConfig) -> Unit,
    onClose: () -> Unit
) {
    var message by remember { mutableStateOf(studio.bannerHistory.firstOrNull() ?: "MEET AT THE FRONT") }
    var isLiveFullscreen by remember { mutableStateOf(false) }

    val launchBanner: () -> Unit = {
        val trimmed = message.trim()
        if (trimmed.isNotEmpty()) {
            val newHistory = (listOf(trimmed) + studio.bannerHistory.filterNot { it == trimmed }).take(10)
            onUpdateStudio { it.copy(bannerHistory = newHistory) }
            message = trimmed
        }
        isLiveFullscreen = true
    }

    if (isLiveFullscreen) {
        TextBannerLiveDisplay(
            message = message.ifBlank { "SAY IT LOUD" },
            studio = studio,
            onUpdateStudio = onUpdateStudio,
            onEdit = { isLiveFullscreen = false },
            onExit = {
                isLiveFullscreen = false
                onClose()
            }
        )
        return
    }

    BackHandler { onClose() }

    val bannerColor = remember(studio.bannerColorHex) {
        parseHexColorOrDefault(studio.bannerColorHex, AccentCyan)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(AmoledBackground)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        // Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onClose, modifier = Modifier.testTag("banner_composer_back_btn")) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = Color.White)
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Text Banner",
                    style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                    color = Color.White
                )
                Text(
                    text = "Say-It-Loud full-screen sign • Independent of music",
                    style = MaterialTheme.typography.bodySmall,
                    color = AccentCyan.copy(alpha = 0.85f)
                )
            }
        }

        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Live inline marquee preview
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = AmoledBackground,
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 720.dp)
                    .height(140.dp)
                    .border(1.dp, AccentCyan.copy(alpha = 0.4f), RoundedCornerShape(24.dp))
                    .clip(RoundedCornerShape(24.dp))
                    .clickable(onClick = launchBanner)
                    .testTag("banner_live_preview")
            ) {
                KineticBannerDisplay(
                    message = message,
                    preset = studio.bannerPreset,
                    textColor = bannerColor,
                    speedMultiplier = studio.bannerSpeed,
                    fontScaleFraction = studio.bannerFontScale,
                    mirrorText = studio.bannerMirrorText,
                    isPreview = true
                )
            }

            // Message input
            OutlinedTextField(
                value = message,
                onValueChange = { message = it },
                label = { Text("Your Banner Message") },
                placeholder = { Text("Type something loud & clear…") },
                singleLine = false,
                maxLines = 2,
                shape = RoundedCornerShape(20.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = AccentCyan,
                    unfocusedBorderColor = Color.White.copy(alpha = 0.22f),
                    focusedTextColor = Color.White,
                    unfocusedTextColor = Color.White,
                    cursorColor = AccentCyan,
                    focusedLabelColor = AccentCyan
                ),
                trailingIcon = {
                    if (message.isNotEmpty()) {
                        IconButton(onClick = { message = "" }) {
                            Icon(Icons.Rounded.Close, contentDescription = "Clear text", tint = Color.White.copy(alpha = 0.7f))
                        }
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 720.dp)
                    .testTag("banner_message_input")
            )

            // Primary Launch Button
            Button(
                onClick = launchBanner,
                shape = RoundedCornerShape(20.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = AccentCyan,
                    contentColor = AmoledBackground
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 720.dp)
                    .height(54.dp)
                    .testTag("banner_launch_button")
            ) {
                Icon(Icons.Rounded.Fullscreen, contentDescription = null, modifier = Modifier.size(22.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Launch Full-Screen Banner",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                )
            }

            // Style & Animation Card
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = AmoledSurface,
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 720.dp)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "Animation Style",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = Color.White
                    )
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        BannerAnimationPreset.entries.forEach { preset ->
                            val selected = studio.bannerPreset == preset
                            FilterChip(
                                selected = selected,
                                onClick = { onUpdateStudio { it.copy(bannerPreset = preset) } },
                                label = { Text(preset.label, maxLines = 1) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = AccentCyan.copy(alpha = 0.22f),
                                    selectedLabelColor = AccentCyan
                                ),
                                modifier = Modifier.testTag("banner_preset_${preset.name.lowercase()}")
                            )
                        }
                    }

                    Text(
                        text = "Text / Glow Color",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = Color.White
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        BANNER_COLOR_SWATCHES.forEach { (hex, label) ->
                            val swatch = parseHexColorOrDefault(hex)
                            val isSelected = studio.bannerColorHex.equals(hex, ignoreCase = true)
                            Box(
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(CircleShape)
                                    .clickable { onUpdateStudio { it.copy(bannerColorHex = hex) } }
                                    .testTag("banner_color_$label"),
                                contentAlignment = Alignment.Center
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(34.dp)
                                        .clip(CircleShape)
                                        .background(swatch)
                                        .border(
                                            width = if (isSelected) 3.dp else 1.dp,
                                            color = if (isSelected) Color.White else Color.White.copy(alpha = 0.2f),
                                            shape = CircleShape
                                        )
                                )
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Scroll / Pulse Speed", style = MaterialTheme.typography.bodyMedium, color = Color.White)
                        Text(String.format("%.1fx", studio.bannerSpeed), style = MaterialTheme.typography.labelMedium, color = AccentCyan)
                    }
                    Slider(
                        value = studio.bannerSpeed,
                        onValueChange = { v -> onUpdateStudio { it.copy(bannerSpeed = v.coerceIn(0.3f, 3.0f)) } },
                        valueRange = 0.3f..3.0f,
                        colors = SliderDefaults.colors(thumbColor = AccentCyan, activeTrackColor = AccentCyan)
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Font Height", style = MaterialTheme.typography.bodyMedium, color = Color.White)
                        Text("${(studio.bannerFontScale * 100).toInt()}%", style = MaterialTheme.typography.labelMedium, color = AccentCyan)
                    }
                    Slider(
                        value = studio.bannerFontScale,
                        onValueChange = { v -> onUpdateStudio { it.copy(bannerFontScale = v.coerceIn(0.25f, 0.92f)) } },
                        valueRange = 0.25f..0.92f,
                        colors = SliderDefaults.colors(thumbColor = AccentCyan, activeTrackColor = AccentCyan)
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Portrait Orientation", style = MaterialTheme.typography.bodyMedium, color = Color.White)
                            Text("Default auto-rotates to wide landscape", style = MaterialTheme.typography.bodySmall, color = Color.White.copy(alpha = 0.6f))
                        }
                        Switch(
                            checked = studio.bannerPortraitMode,
                            onCheckedChange = { v -> onUpdateStudio { it.copy(bannerPortraitMode = v) } },
                            colors = SwitchDefaults.colors(checkedThumbColor = AmoledBackground, checkedTrackColor = AccentCyan)
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Mirror Text", style = MaterialTheme.typography.bodyMedium, color = Color.White)
                            Text("Flip horizontally for car windshields or mirrors", style = MaterialTheme.typography.bodySmall, color = Color.White.copy(alpha = 0.6f))
                        }
                        Switch(
                            checked = studio.bannerMirrorText,
                            onCheckedChange = { v -> onUpdateStudio { it.copy(bannerMirrorText = v) } },
                            colors = SwitchDefaults.colors(checkedThumbColor = AmoledBackground, checkedTrackColor = AccentCyan)
                        )
                    }
                }
            }

            // Saved Phrases
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = AmoledSurface,
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 720.dp)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Saved Phrases",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = Color.White
                        )
                        OutlinedButton(
                            onClick = {
                                val trimmed = message.trim()
                                if (trimmed.isNotEmpty() && trimmed !in studio.bannerSavedPhrases) {
                                    onUpdateStudio { it.copy(bannerSavedPhrases = listOf(trimmed) + it.bannerSavedPhrases) }
                                }
                            },
                            modifier = Modifier.testTag("banner_save_phrase_btn")
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp), tint = AccentCyan)
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Save Current", color = AccentCyan)
                        }
                    }

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        studio.bannerSavedPhrases.forEach { phrase ->
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = AmoledSurfaceHighest,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(16.dp))
                                    .clickable { message = phrase }
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(start = 12.dp, end = 4.dp, top = 4.dp, bottom = 4.dp)
                                ) {
                                    Text(
                                        text = phrase,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = Color.White,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    IconButton(
                                        onClick = {
                                            onUpdateStudio { cfg ->
                                                cfg.copy(bannerSavedPhrases = cfg.bannerSavedPhrases.filterNot { it == phrase })
                                            }
                                        },
                                        modifier = Modifier.size(48.dp)
                                    ) {
                                        Icon(
                                            Icons.Rounded.Close,
                                            contentDescription = "Remove saved phrase",
                                            tint = Color.White.copy(alpha = 0.55f),
                                            modifier = Modifier.size(14.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    if (studio.bannerHistory.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Recent",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = AccentCyan
                        )
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            studio.bannerHistory.forEach { item ->
                                FilterChip(
                                    selected = message == item,
                                    onClick = { message = item },
                                    label = { Text(item, maxLines = 1) }
                                )
                            }
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

@Composable
private fun TextBannerLiveDisplay(
    message: String,
    studio: StudioConfig,
    onUpdateStudio: ((StudioConfig) -> StudioConfig) -> Unit,
    onEdit: () -> Unit,
    onExit: () -> Unit
) {
    val context = LocalContext.current
    val view = LocalView.current

    // Auto-lock to landscape (or portrait if flipped), keep awake, and hide system bars
    DisposableEffect(studio.bannerPortraitMode) {
        val activity = context.findHostActivity()
        val window = activity?.window
        val hadKeepOn = window?.attributes?.flags?.and(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON) != 0
        window?.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)

        val controller = window?.let { WindowCompat.getInsetsController(it, view) }
        controller?.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        controller?.hide(WindowInsetsCompat.Type.systemBars())

        activity?.requestedOrientation = if (studio.bannerPortraitMode) {
            ActivityInfo.SCREEN_ORIENTATION_SENSOR_PORTRAIT
        } else {
            ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
        }

        onDispose {
            if (!hadKeepOn) {
                window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
            }
            controller?.show(WindowInsetsCompat.Type.systemBars())
            activity?.requestedOrientation = when (studio.rotationLockMode) {
                RotationLockMode.AUTO -> ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
                RotationLockMode.PORTRAIT -> ActivityInfo.SCREEN_ORIENTATION_SENSOR_PORTRAIT
                RotationLockMode.LANDSCAPE -> ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
            }
        }
    }

    BackHandler { onEdit() }

    var showControls by remember { mutableStateOf(false) }
    var showSliders by remember { mutableStateOf(false) }
    var tick by remember { mutableIntStateOf(0) }

    LaunchedEffect(showControls, showSliders, tick) {
        if (showControls && !showSliders) {
            delay(3000L)
            showControls = false
        }
    }

    val bannerColor = remember(studio.bannerColorHex) {
        parseHexColorOrDefault(studio.bannerColorHex, AccentCyan)
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(AmoledBackground)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null
            ) {
                if (showSliders) {
                    showSliders = false
                    tick++
                } else {
                    showControls = !showControls
                    if (showControls) tick++
                }
            }
            .testTag("banner_fullscreen_root")
    ) {
        KineticBannerDisplay(
            message = message,
            preset = studio.bannerPreset,
            textColor = bannerColor,
            speedMultiplier = studio.bannerSpeed,
            fontScaleFraction = studio.bannerFontScale,
            mirrorText = studio.bannerMirrorText,
            isPreview = false
        )

        AnimatedVisibility(
            visible = showControls,
            enter = fadeIn(tween(200)),
            exit = fadeOut(tween(260)),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(horizontal = 16.dp, vertical = 14.dp)
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                AnimatedVisibility(visible = showSliders) {
                    Surface(
                        shape = RoundedCornerShape(22.dp),
                        color = AmoledSurface.copy(alpha = 0.94f),
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 520.dp)
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("Speed", style = MaterialTheme.typography.labelMedium, color = Color.White)
                                Text(String.format("%.1fx", studio.bannerSpeed), style = MaterialTheme.typography.labelMedium, color = AccentCyan)
                            }
                            Slider(
                                value = studio.bannerSpeed,
                                onValueChange = { v -> onUpdateStudio { it.copy(bannerSpeed = v.coerceIn(0.3f, 3.0f)) }; tick++ },
                                valueRange = 0.3f..3.0f,
                                colors = SliderDefaults.colors(thumbColor = AccentCyan, activeTrackColor = AccentCyan)
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("Size", style = MaterialTheme.typography.labelMedium, color = Color.White)
                                Text("${(studio.bannerFontScale * 100).toInt()}%", style = MaterialTheme.typography.labelMedium, color = AccentCyan)
                            }
                            Slider(
                                value = studio.bannerFontScale,
                                onValueChange = { v -> onUpdateStudio { it.copy(bannerFontScale = v.coerceIn(0.25f, 0.92f)) }; tick++ },
                                valueRange = 0.25f..0.92f,
                                colors = SliderDefaults.colors(thumbColor = AccentCyan, activeTrackColor = AccentCyan)
                            )
                        }
                    }
                }

                // Floating live pill bar
                Surface(
                    shape = RoundedCornerShape(28.dp),
                    color = AmoledSurface.copy(alpha = 0.92f),
                    modifier = Modifier.border(1.dp, AccentCyan.copy(alpha = 0.35f), RoundedCornerShape(28.dp))
                ) {
                    Row(
                        modifier = Modifier
                            .horizontalScroll(rememberScrollState())
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        // Cycle preset
                        FilterChip(
                            selected = true,
                            onClick = {
                                val next = BannerAnimationPreset.entries[
                                    (studio.bannerPreset.ordinal + 1) % BannerAnimationPreset.entries.size
                                ]
                                onUpdateStudio { it.copy(bannerPreset = next) }
                                tick++
                            },
                            label = { Text(studio.bannerPreset.label, maxLines = 1) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = AccentCyan.copy(alpha = 0.22f),
                                selectedLabelColor = AccentCyan
                            )
                        )
                        // Quick color dots
                        BANNER_COLOR_SWATCHES.take(4).forEach { (hex, label) ->
                            val swatch = parseHexColorOrDefault(hex)
                            Box(
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(CircleShape)
                                    .clickable {
                                        onUpdateStudio { it.copy(bannerColorHex = hex) }
                                        tick++
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(22.dp)
                                        .clip(CircleShape)
                                        .background(swatch)
                                        .border(
                                            if (studio.bannerColorHex.equals(hex, true)) 2.dp else 0.dp,
                                            Color.White,
                                            CircleShape
                                        )
                                )
                            }
                        }
                        IconButton(onClick = { showSliders = !showSliders; tick++ }) {
                            Icon(Icons.Rounded.Tune, contentDescription = "Speed & size sliders", tint = if (showSliders) AccentCyan else Color.White)
                        }
                        IconButton(onClick = { onUpdateStudio { it.copy(bannerMirrorText = !it.bannerMirrorText) }; tick++ }) {
                            Icon(Icons.Rounded.Flip, contentDescription = "Mirror text", tint = if (studio.bannerMirrorText) AccentCyan else Color.White)
                        }
                        IconButton(onClick = { onUpdateStudio { it.copy(bannerPortraitMode = !it.bannerPortraitMode) }; tick++ }) {
                            Icon(Icons.Rounded.ScreenRotation, contentDescription = "Flip orientation", tint = Color.White)
                        }
                        IconButton(onClick = onEdit, modifier = Modifier.testTag("banner_live_edit_btn")) {
                            Icon(Icons.Rounded.Edit, contentDescription = "Edit message", tint = AccentCyan)
                        }
                        IconButton(onClick = onExit, modifier = Modifier.testTag("banner_live_exit_btn")) {
                            Icon(Icons.Rounded.Close, contentDescription = "Exit banner", tint = Color.White)
                        }
                    }
                }
            }
        }
    }
}
