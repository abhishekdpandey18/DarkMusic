package com.example.ui.components

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.os.Build
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.model.BannerAnimationPreset
import com.example.domain.model.LyricAnimationPreset
import com.example.domain.model.LyricFontWeightOption
import com.example.domain.model.LyricsAlignment
import kotlin.math.PI
import kotlin.math.max
import kotlin.math.roundToInt
import kotlin.math.sin

/** Safely walks a ContextWrapper chain to retrieve the hosting Activity. */
fun Context.findHostActivity(): Activity? {
    var ctx: Context? = this
    while (ctx is ContextWrapper) {
        if (ctx is Activity) return ctx
        ctx = ctx.baseContext
    }
    return null
}

fun LyricFontWeightOption.toComposeFontWeight(): FontWeight = when (this) {
    LyricFontWeightOption.NORMAL -> FontWeight.Normal
    LyricFontWeightOption.SEMI_BOLD -> FontWeight.SemiBold
    LyricFontWeightOption.BOLD -> FontWeight.Bold
    LyricFontWeightOption.BLACK -> FontWeight.ExtraBold
}

fun LyricsAlignment.toComposeTextAlign(): TextAlign = when (this) {
    LyricsAlignment.LEFT -> TextAlign.Start
    LyricsAlignment.CENTER -> TextAlign.Center
    LyricsAlignment.RIGHT -> TextAlign.End
}

fun LyricsAlignment.toHorizontalArrangement(): Arrangement.Horizontal = when (this) {
    LyricsAlignment.LEFT -> Arrangement.Start
    LyricsAlignment.CENTER -> Arrangement.Center
    LyricsAlignment.RIGHT -> Arrangement.End
}

fun LyricsAlignment.toHorizontalAlignment(): Alignment.Horizontal = when (this) {
    LyricsAlignment.LEFT -> Alignment.Start
    LyricsAlignment.CENTER -> Alignment.CenterHorizontally
    LyricsAlignment.RIGHT -> Alignment.End
}

fun parseHexColorOrDefault(hex: String, fallback: Color = Color(0xFF00E5FF)): Color =
    runCatching { Color(android.graphics.Color.parseColor(hex.trim())) }.getOrDefault(fallback)

/**
 * Shared kinetic typography renderer for synced lines in Full-Screen Animated Lyrics mode.
 * Runs all per-frame motion strictly inside graphicsLayer for 60/120Hz fluidity.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun KineticLyricLine(
    text: String,
    translation: String = "",
    isActive: Boolean,
    isPast: Boolean,
    distanceFromActive: Int,
    lineProgress: Float,
    preset: LyricAnimationPreset,
    fontWeightOption: LyricFontWeightOption,
    fontSizeSp: Float,
    alignment: LyricsAlignment,
    accentColor: Color,
    allowBlur: Boolean = true,
    modifier: Modifier = Modifier
) {
    val targetScale = when {
        isActive && preset == LyricAnimationPreset.SYNCED_KARAOKE_GLOW -> 1.12f
        isActive && preset == LyricAnimationPreset.WAVE_KINETIC_BOUNCE -> 1.08f
        isActive -> 1.06f
        else -> 0.94f
    }
    val scale by animateFloatAsState(
        targetValue = targetScale,
        animationSpec = spring(dampingRatio = 0.72f, stiffness = 360f),
        label = "kinetic_line_scale"
    )
    val targetAlpha = when {
        isActive -> 1.0f
        distanceFromActive == 1 -> if (isPast) 0.42f else 0.50f
        distanceFromActive == 2 -> 0.30f
        else -> 0.20f
    }
    val alpha by animateFloatAsState(
        targetValue = targetAlpha,
        animationSpec = tween(durationMillis = 280),
        label = "kinetic_line_alpha"
    )

    val blurDp = if (allowBlur && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && !isActive) {
        (distanceFromActive * 0.85f).coerceIn(0.6f, 2.2f).dp
    } else {
        0.dp
    }

    val composeWeight = fontWeightOption.toComposeFontWeight()
    val composeAlign = alignment.toComposeTextAlign()
    val clampedSize = fontSizeSp.coerceIn(16f, 52f)
    val lineColor = if (isActive) Color.White else Color.White.copy(alpha = 0.86f)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
                this.alpha = alpha
            }
            .then(if (blurDp > 0.dp) Modifier.blur(blurDp) else Modifier),
        contentAlignment = when (alignment) {
            LyricsAlignment.LEFT -> Alignment.CenterStart
            LyricsAlignment.CENTER -> Alignment.Center
            LyricsAlignment.RIGHT -> Alignment.CenterEnd
        }
    ) {
        when {
            isActive && preset == LyricAnimationPreset.WAVE_KINETIC_BOUNCE -> {
                val words = remember(text) { text.split(" ").filter { it.isNotBlank() } }
                val infinite = rememberInfiniteTransition(label = "lyric_wave")
                val phase by infinite.animateFloat(
                    initialValue = 0f,
                    targetValue = (2.0 * PI).toFloat(),
                    animationSpec = infiniteRepeatable(
                        animation = tween(durationMillis = 1900, easing = LinearEasing),
                        repeatMode = RepeatMode.Restart
                    ),
                    label = "lyric_wave_phase"
                )
                val density = LocalDensity.current
                val ampPx = remember(density) { with(density) { 6.dp.toPx() } }

                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = alignment.toHorizontalArrangement(),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    words.forEachIndexed { idx, word ->
                        val wordThreshold = if (words.isNotEmpty()) idx.toFloat() / words.size else 0f
                        val isLit = lineProgress >= wordThreshold
                        Text(
                            text = if (idx < words.lastIndex) "$word " else word,
                            style = TextStyle(
                                fontSize = clampedSize.sp,
                                lineHeight = (clampedSize * 1.28f).sp,
                                fontWeight = composeWeight,
                                color = if (isLit) Color.White else accentColor.copy(alpha = 0.65f),
                                shadow = Shadow(
                                    color = accentColor.copy(alpha = if (isLit) 0.9f else 0.35f),
                                    offset = Offset.Zero,
                                    blurRadius = if (isLit) 22f else 10f
                                )
                            ),
                            modifier = Modifier.graphicsLayer {
                                val wave = sin(phase - idx * 0.7f)
                                val activeBoost = if (isLit) 1f else 0.45f
                                translationY = wave * ampPx * activeBoost
                            }
                        )
                    }
                }
            }

            isActive && preset == LyricAnimationPreset.TYPEWRITER_NEON_PULSE -> {
                val infinite = rememberInfiniteTransition(label = "lyric_neon_pulse")
                val pulse by infinite.animateFloat(
                    initialValue = 0.55f,
                    targetValue = 1.0f,
                    animationSpec = infiniteRepeatable(
                        animation = tween(durationMillis = 1100, easing = LinearEasing),
                        repeatMode = RepeatMode.Reverse
                    ),
                    label = "lyric_pulse"
                )
                val visibleCount = (text.length * lineProgress.coerceIn(0.08f, 1f))
                    .roundToInt()
                    .coerceIn(1, text.length.coerceAtLeast(1))
                val shown = if (text.isEmpty()) "" else text.take(visibleCount)
                val cursor = if (visibleCount < text.length) "▍" else ""

                Text(
                    text = shown + cursor,
                    textAlign = composeAlign,
                    style = TextStyle(
                        fontSize = clampedSize.sp,
                        lineHeight = (clampedSize * 1.3f).sp,
                        fontWeight = composeWeight,
                        color = Color.White,
                        shadow = Shadow(
                            color = accentColor.copy(alpha = 0.85f * pulse),
                            offset = Offset.Zero,
                            blurRadius = 28f * pulse
                        )
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
            }

            else -> {
                val glowShadow = if (isActive) {
                    Shadow(
                        color = accentColor.copy(alpha = 0.92f),
                        offset = Offset.Zero,
                        blurRadius = 30f
                    )
                } else {
                    null
                }
                Text(
                    text = text,
                    textAlign = composeAlign,
                    style = TextStyle(
                        fontSize = clampedSize.sp,
                        lineHeight = (clampedSize * 1.3f).sp,
                        fontWeight = composeWeight,
                        color = lineColor,
                        shadow = glowShadow
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }

    if (translation.isNotBlank() && isActive) {
        Text(
            text = translation,
            textAlign = composeAlign,
            style = TextStyle(
                fontSize = (clampedSize * 0.56f).coerceIn(13f, 24f).sp,
                fontWeight = FontWeight.Medium,
                color = accentColor.copy(alpha = 0.88f)
            ),
            modifier = Modifier.fillMaxWidth()
        )
    }
}

/**
 * Shared kinetic marquee / neon sign renderer powering both the Text Banner composer preview
 * and the full-screen Say-It-Loud live display. Adapts font scale dynamically to container height
 * so phones and wide tablets look crisp and dramatic.
 */
@Composable
fun KineticBannerDisplay(
    message: String,
    preset: BannerAnimationPreset,
    textColor: Color,
    speedMultiplier: Float,
    fontScaleFraction: Float,
    mirrorText: Boolean,
    isPreview: Boolean = false,
    modifier: Modifier = Modifier
) {
    val cleanMessage = remember(message) {
        message.replace('\n', ' ').trim().ifEmpty { "SAY IT LOUD" }
    }
    val safeSpeed = speedMultiplier.coerceIn(0.3f, 3.0f)
    val safeScale = fontScaleFraction.coerceIn(0.22f, 0.92f)

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .clipToBounds()
            .graphicsLayer {
                if (mirrorText) scaleX = -1f
            },
        contentAlignment = Alignment.Center
    ) {
        val density = LocalDensity.current
        val computedFontSp: TextUnit = remember(maxHeight, safeScale, isPreview) {
            val hDp = maxHeight.value
            val factor = if (isPreview) 0.52f else 0.72f
            (hDp * safeScale * factor).coerceIn(if (isPreview) 24f else 48f, 320f).sp
        }
        val textMeasurer = rememberTextMeasurer()

        val infinite = rememberInfiniteTransition(label = "banner_kinetic_transition")
        val scrollProgress by infinite.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(
                    durationMillis = ((6500f / safeSpeed).roundToInt()).coerceIn(1400, 18000),
                    easing = LinearEasing
                ),
                repeatMode = RepeatMode.Restart
            ),
            label = "banner_scroll"
        )
        val pulseValue by infinite.animateFloat(
            initialValue = 0.28f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(
                    durationMillis = ((680f / safeSpeed).roundToInt()).coerceIn(220, 2200),
                    easing = LinearEasing
                ),
                repeatMode = RepeatMode.Reverse
            ),
            label = "banner_pulse"
        )
        val wavePhase by infinite.animateFloat(
            initialValue = 0f,
            targetValue = (2.0 * PI).toFloat(),
            animationSpec = infiniteRepeatable(
                animation = tween(
                    durationMillis = ((1400f / safeSpeed).roundToInt()).coerceIn(450, 4200),
                    easing = LinearEasing
                ),
                repeatMode = RepeatMode.Restart
            ),
            label = "banner_wave"
        )

        when (preset) {
            BannerAnimationPreset.BLINK_PULSE -> {
                Text(
                    text = cleanMessage,
                    maxLines = 2,
                    textAlign = TextAlign.Center,
                    overflow = TextOverflow.Ellipsis,
                    style = TextStyle(
                        fontSize = (computedFontSp.value * if (cleanMessage.length > 14) 0.62f else 0.85f).sp,
                        fontWeight = FontWeight.Black,
                        color = textColor,
                        shadow = Shadow(
                            color = textColor.copy(alpha = 0.9f),
                            offset = Offset.Zero,
                            blurRadius = 36f * pulseValue
                        )
                    ),
                    modifier = Modifier
                        .graphicsLayer {
                            val s = 0.90f + 0.14f * pulseValue
                            scaleX = s
                            scaleY = s
                            alpha = 0.35f + 0.65f * pulseValue
                        }
                )
            }

            BannerAnimationPreset.KINETIC_WAVE -> {
                val chars = remember(cleanMessage) { cleanMessage.toList() }
                val waveFontSp = (computedFontSp.value * if (chars.size > 16) 0.56f else 0.78f).sp
                val ampPx = remember(density, maxHeight) {
                    with(density) { (maxHeight.value * 0.10f).coerceIn(6f, 44f).dp.toPx() }
                }
                val style = remember(waveFontSp, textColor) {
                    TextStyle(
                        fontSize = waveFontSp,
                        fontWeight = FontWeight.Black,
                        color = textColor,
                        shadow = Shadow(
                            color = textColor.copy(alpha = 0.82f),
                            offset = Offset.Zero,
                            blurRadius = 24f
                        )
                    )
                }
                val singleWidthPx = remember(cleanMessage, style) {
                    max(1, textMeasurer.measure(cleanMessage, style = style, maxLines = 1, softWrap = false).size.width)
                }
                val viewportPx = with(density) { maxWidth.toPx() }

                val totalTravel = viewportPx + singleWidthPx
                val baseX = viewportPx - scrollProgress * totalTravel

                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer { translationX = baseX },
                    contentAlignment = Alignment.CenterStart
                ) {
                    androidx.compose.foundation.layout.Row(
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        chars.forEachIndexed { idx, ch ->
                            Text(
                                text = ch.toString(),
                                style = style,
                                maxLines = 1,
                                softWrap = false,
                                modifier = Modifier.graphicsLayer {
                                    translationY = sin(wavePhase - idx * 0.55f) * ampPx
                                }
                            )
                        }
                    }
                }
            }

            BannerAnimationPreset.SMOOTH_MARQUEE,
            BannerAnimationPreset.NEON_CYAN_GLOW,
            BannerAnimationPreset.LED_DOT_MATRIX -> {
                val isNeon = preset == BannerAnimationPreset.NEON_CYAN_GLOW
                val isLed = preset == BannerAnimationPreset.LED_DOT_MATRIX
                val shadowBlur = when {
                    isNeon -> 34f + 22f * pulseValue
                    isLed -> 18f
                    else -> 8f
                }
                val style = remember(computedFontSp, textColor, preset, shadowBlur) {
                    TextStyle(
                        fontSize = computedFontSp,
                        fontWeight = FontWeight.Black,
                        fontFamily = if (isLed) FontFamily.Monospace else FontFamily.SansSerif,
                        letterSpacing = if (isLed) 4.sp else 1.5.sp,
                        color = if (isNeon) Color.White else textColor,
                        shadow = Shadow(
                            color = textColor.copy(alpha = if (isNeon) 0.98f else 0.72f),
                            offset = Offset.Zero,
                            blurRadius = shadowBlur
                        )
                    )
                }
                val measured = remember(cleanMessage, style) {
                    textMeasurer.measure(
                        text = cleanMessage,
                        style = style,
                        maxLines = 1,
                        softWrap = false
                    )
                }
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val gap = size.width * 0.25f
                    val span = measured.size.width + gap
                    val offsetX = size.width - (scrollProgress * (size.width + measured.size.width))
                    val centerY = (size.height - measured.size.height) / 2f

                    if (isNeon) {
                        // Outer soft halo pass
                        drawText(
                            textLayoutResult = measured,
                            color = textColor.copy(alpha = 0.42f + 0.30f * pulseValue),
                            topLeft = Offset(offsetX, centerY),
                            shadow = Shadow(
                                color = textColor,
                                offset = Offset.Zero,
                                blurRadius = 64f
                            )
                        )
                    }
                    drawText(
                        textLayoutResult = measured,
                        topLeft = Offset(offsetX, centerY)
                    )
                    // Draw trailing copy if screen is wide enough to create seamless loop feel
                    if (offsetX + span < size.width) {
                        drawText(
                            textLayoutResult = measured,
                            topLeft = Offset(offsetX + span, centerY)
                        )
                    }

                    if (isLed) {
                        drawLedDotMatrixGrid(stepPx = (if (isPreview) 6.dp else 9.dp).toPx())
                    }
                }
            }
        }
    }
}

private fun DrawScope.drawLedDotMatrixGrid(stepPx: Float) {
    val lineColor = Color.Black.copy(alpha = 0.78f)
    val stroke = (stepPx * 0.32f).coerceAtLeast(1.5f)
    var x = 0f
    while (x <= size.width) {
        drawLine(lineColor, Offset(x, 0f), Offset(x, size.height), strokeWidth = stroke)
        x += stepPx
    }
    var y = 0f
    while (y <= size.height) {
        drawLine(lineColor, Offset(0f, y), Offset(size.width, y), strokeWidth = stroke)
        y += stepPx
    }
}
