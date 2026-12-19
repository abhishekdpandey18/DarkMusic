package com.example.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.model.LyricLine
import com.example.domain.model.LyricsAlignment
import com.example.domain.model.SkinConfig
import com.example.domain.model.StudioConfig

/**
 * Enhanced Lyrics renderer supporting:
 * - Word-by-word karaoke fill (when LyricLine.words is present)
 * - Dual-language translation subtitle line
 * - Kinetic typography scale/drift
 * - One-tap shareable Lyric Quote Card export
 */
@Composable
fun ExpressiveLyricsList(
    lyrics: List<LyricLine>,
    positionMs: Long,
    skin: SkinConfig,
    studio: StudioConfig,
    primaryText: Color,
    secondaryText: Color,
    accentColor: Color,
    onSeek: (Long) -> Unit,
    onShareQuote: (LyricLine) -> Unit,
    modifier: Modifier = Modifier
) {
    val listState = rememberLazyListState()
    val haptic = LocalHapticFeedback.current
    val effectivePos = positionMs + skin.lyricsOffsetMs.toLong()
    val activeIdx = lyrics.indexOfLast { it.timeMs <= effectivePos }.coerceAtLeast(0)

    LaunchedEffect(activeIdx) {
        if (lyrics.isNotEmpty() && activeIdx in lyrics.indices) {
            listState.animateScrollToItem((activeIdx - 2).coerceAtLeast(0))
        }
    }

    val textAlign = when (skin.lyricsAlignment) {
        LyricsAlignment.LEFT -> TextAlign.Start
        LyricsAlignment.CENTER -> TextAlign.Center
        LyricsAlignment.RIGHT -> TextAlign.End
    }

    LazyColumn(
        state = listState,
        modifier = modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy((10f * skin.lyricsLineSpacing).dp)
    ) {
        itemsIndexed(lyrics, key = { idx, line -> "${idx}_${line.timeMs}" }) { idx, line ->
            val isActive = idx == activeIdx
            val scale by animateFloatAsState(
                targetValue = when {
                    isActive && studio.kineticTypographyMode -> 1.12f
                    isActive -> 1.04f
                    else -> 0.96f
                },
                animationSpec = spring(stiffness = 380f, dampingRatio = 0.78f),
                label = "lyric_scale"
            )
            val lineAlpha = if (isActive) 1f else (1f - skin.lyricsInactiveDimness).coerceIn(0.28f, 0.78f)

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable {
                        if (studio.microHapticScrubberEnabled) {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        }
                        onSeek(line.timeMs)
                    }
                    .padding(horizontal = 8.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .graphicsLayer {
                            scaleX = scale
                            scaleY = scale
                            if (studio.kineticTypographyMode && isActive) {
                                translationY = -2f
                            }
                        }
                        .alpha(lineAlpha)
                ) {
                    if (isActive && studio.enhancedKaraokeLrcEnabled && line.words.isNotEmpty()) {
                        val annotated = buildAnnotatedString {
                            line.words.forEachIndexed { wIdx, word ->
                                val activeWord = effectivePos >= word.startMs
                                val currentWord = effectivePos in word.startMs..word.endMs
                                withStyle(
                                    SpanStyle(
                                        color = when {
                                            currentWord -> accentColor
                                            activeWord -> primaryText
                                            else -> secondaryText.copy(alpha = 0.6f)
                                        },
                                        fontWeight = if (activeWord) FontWeight.ExtraBold else FontWeight.Medium
                                    )
                                ) {
                                    append(word.text)
                                }
                                if (wIdx < line.words.lastIndex) append(" ")
                            }
                        }
                        Text(
                            text = annotated,
                            fontSize = skin.lyricsFontSizeSp.sp,
                            lineHeight = (skin.lyricsFontSizeSp * skin.lyricsLineSpacing).sp,
                            textAlign = textAlign,
                            modifier = Modifier.fillMaxWidth()
                        )
                    } else {
                        Text(
                            text = line.text,
                            fontSize = skin.lyricsFontSizeSp.sp,
                            lineHeight = (skin.lyricsFontSizeSp * skin.lyricsLineSpacing).sp,
                            fontWeight = if (isActive) FontWeight.Bold else FontWeight.Medium,
                            color = if (isActive) primaryText else secondaryText,
                            textAlign = textAlign,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    if (studio.dualLanguageLyricsEnabled && !line.translation.isNullOrBlank()) {
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = line.translation,
                            fontSize = (skin.lyricsFontSizeSp * 0.72f).coerceAtLeast(12f).sp,
                            fontStyle = FontStyle.Italic,
                            color = if (isActive) accentColor else secondaryText.copy(alpha = 0.85f),
                            textAlign = textAlign,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
                if (isActive) {
                    IconButton(onClick = { onShareQuote(line) }) {
                        Icon(
                            imageVector = Icons.Rounded.Share,
                            contentDescription = "Share lyric quote card",
                            tint = accentColor,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
    }
}

/** Booklet / liner-notes sleeve back rendered when flipping the Now Playing cover in 3D. */
@Composable
fun LinerNotesSleeveCard(
    title: String,
    artist: String,
    album: String,
    notes: String,
    lyricsPreview: List<LyricLine>,
    onFlipBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.94f),
        modifier = modifier
            .fillMaxSize()
            .clickable(onClick = onFlipBack)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(20.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Column {
                Text("LINER NOTES • BACK SLEEVE", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                Spacer(modifier = Modifier.height(4.dp))
                Text(title, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
                Text("$artist — $album", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(modifier = Modifier.height(12.dp))
                Text(notes, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                if (lyricsPreview.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(12.dp))
                    lyricsPreview.take(4).forEach { line ->
                        Text(
                            text = line.text,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.9f),
                            modifier = Modifier.padding(vertical = 2.dp)
                        )
                    }
                }
            }
            Text(
                text = "Tap sleeve to flip back",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}
