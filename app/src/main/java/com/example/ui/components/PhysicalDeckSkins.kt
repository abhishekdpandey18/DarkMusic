package com.example.ui.components

import android.net.Uri
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.model.PhysicalDeckSkin

/**
 * Optional retro physical deck overlays (Cassette / Walkman / CD Jewel-Case)
 * with animated tape reels & disc spin proportional to playback progress.
 */
@Composable
fun PhysicalDeckArtwork(
    skin: PhysicalDeckSkin,
    artUri: Uri?,
    title: String,
    artist: String,
    progressFraction: Float,
    modifier: Modifier = Modifier
) {
    val p = progressFraction.coerceIn(0f, 1f)
    when (skin) {
        PhysicalDeckSkin.CASSETTE -> CassetteDeckCard(title, artist, p, modifier)
        PhysicalDeckSkin.WALKMAN -> WalkmanDeckCard(artUri, title, p, modifier)
        PhysicalDeckSkin.CD_JEWEL -> CdJewelCaseCard(artUri, title, artist, p, modifier)
        PhysicalDeckSkin.NONE -> AlbumArtImage(
            artUri = artUri,
            contentDescription = title,
            modifier = modifier.fillMaxSize(),
            cornerRadius = 24.dp,
            targetSizePx = 640,
            preferRgb565 = false
        )
    }
}

@Composable
private fun CassetteDeckCard(
    title: String,
    artist: String,
    progress: Float,
    modifier: Modifier
) {
    val reelAngle = progress * 360f * 14f
    val leftRadiusFactor = (0.48f - progress * 0.22f).coerceIn(0.22f, 0.48f)
    val rightRadiusFactor = (0.22f + progress * 0.26f).coerceIn(0.22f, 0.48f)

    Box(
        modifier = modifier
            .aspectRatio(1.42f)
            .clip(RoundedCornerShape(18.dp))
            .background(Brush.verticalGradient(listOf(Color(0xFF2B2D33), Color(0xFF1A1C20))))
            .border(2.dp, Color.White.copy(alpha = 0.16f), RoundedCornerShape(18.dp))
            .padding(14.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Top paper label
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = Color(0xFFF3E9D2),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("SIDE A • 90 MIN", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = Color(0xFF8B3A2B), fontFamily = FontFamily.Monospace)
                        Text("TYPE II CHROME", fontSize = 10.sp, color = Color(0xFF4A4035), fontFamily = FontFamily.Monospace)
                    }
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = title,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF1D1B18),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = artist,
                        fontSize = 12.sp,
                        color = Color(0xFF4E483E),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            // Reel window
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(78.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color(0xFF0E0F12))
                    .border(1.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(12.dp))
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val cy = size.height / 2f
                    val lx = size.width * 0.27f
                    val rx = size.width * 0.73f
                    val maxR = size.height * 0.85f

                    // Tape spool amounts
                    drawCircle(Color(0xFF3E2C1F), radius = maxR * leftRadiusFactor, center = Offset(lx, cy))
                    drawCircle(Color(0xFF3E2C1F), radius = maxR * rightRadiusFactor, center = Offset(rx, cy))

                    listOf(lx, rx).forEach { cx ->
                        rotate(degrees = reelAngle, pivot = Offset(cx, cy)) {
                            drawCircle(Color(0xFFE5E7EB), radius = 18.dp.toPx(), center = Offset(cx, cy))
                            drawCircle(Color(0xFF111318), radius = 9.dp.toPx(), center = Offset(cx, cy))
                            for (i in 0 until 6) {
                                val a = i * 60.0 * Math.PI / 180.0
                                drawLine(
                                    color = Color(0xFF111318),
                                    start = Offset(cx + kotlin.math.cos(a).toFloat() * 9.dp.toPx(), cy + kotlin.math.sin(a).toFloat() * 9.dp.toPx()),
                                    end = Offset(cx + kotlin.math.cos(a).toFloat() * 17.dp.toPx(), cy + kotlin.math.sin(a).toFloat() * 17.dp.toPx()),
                                    strokeWidth = 2.5.dp.toPx()
                                )
                            }
                        }
                    }
                    // Center tape window strip
                    drawLine(
                        color = Color.White.copy(alpha = 0.16f),
                        start = Offset(size.width * 0.39f, cy),
                        end = Offset(size.width * 0.61f, cy),
                        strokeWidth = 1.dp.toPx()
                    )
                }
            }

            // Bottom trapezoid bezel hint
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                repeat(4) {
                    Box(
                        modifier = Modifier
                            .size(width = 14.dp, height = 8.dp)
                            .clip(CircleShape)
                            .background(Color.Black.copy(alpha = 0.65f))
                            .border(1.dp, Color.White.copy(alpha = 0.15f), CircleShape)
                    )
                }
            }
        }
    }
}

@Composable
private fun WalkmanDeckCard(
    artUri: Uri?,
    title: String,
    progress: Float,
    modifier: Modifier
) {
    Box(
        modifier = modifier
            .aspectRatio(0.92f)
            .clip(RoundedCornerShape(22.dp))
            .background(Brush.linearGradient(listOf(Color(0xFF1E3A5F), Color(0xFF0F1D30))))
            .border(2.dp, Color(0xFF93C5FD).copy(alpha = 0.35f), RoundedCornerShape(22.dp))
            .padding(18.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("PORTABLE STEREO", color = Color(0xFFDBEAFE), fontSize = 11.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(Color(0xFFEF4444))
                )
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .padding(vertical = 12.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .border(2.dp, Color.White.copy(alpha = 0.25f), RoundedCornerShape(14.dp))
            ) {
                AlbumArtImage(artUri = artUri, contentDescription = title, modifier = Modifier.fillMaxSize(), cornerRadius = 14.dp, targetSizePx = 512)
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .fillMaxWidth(progress)
                        .height(4.dp)
                        .background(Color(0xFF60A5FA))
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("AUTO REVERSE", color = Color(0xFF93C5FD), fontSize = 10.sp, fontFamily = FontFamily.Monospace)
                Text("${(progress * 100).toInt()}%", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
            }
        }
    }
}

@Composable
private fun CdJewelCaseCard(
    artUri: Uri?,
    title: String,
    artist: String,
    progress: Float,
    modifier: Modifier
) {
    val discAngle = progress * 360f * 18f
    Box(
        modifier = modifier
            .aspectRatio(1.08f)
            .clip(RoundedCornerShape(10.dp))
            .background(Color.White.copy(alpha = 0.14f))
            .border(2.dp, Color.White.copy(alpha = 0.35f), RoundedCornerShape(10.dp))
            .padding(6.dp)
    ) {
        // Left spine ridge
        Box(
            modifier = Modifier
                .align(Alignment.CenterStart)
                .fillMaxWidth(0.08f)
                .height(220.dp)
                .background(Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.3f), Color.Black.copy(alpha = 0.25f), Color.White.copy(alpha = 0.3f))))
        )
        // Spinning disc peeking behind the booklet cover
        Canvas(
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .fillMaxSize(0.84f)
                .padding(end = 2.dp)
        ) {
            val r = minOf(size.width, size.height) / 2f
            val c = Offset(size.width / 2f, size.height / 2f)
            rotate(degrees = discAngle, pivot = c) {
                drawCircle(
                    brush = Brush.sweepGradient(listOf(Color(0xFFE5E7EB), Color(0xFF93C5FD), Color(0xFFFBCFE8), Color(0xFF6EE7B7), Color(0xFFE5E7EB)), center = c),
                    radius = r,
                    center = c
                )
                drawCircle(Color(0xFF1F2937), radius = r * 0.28f, center = c, style = Stroke(width = 2.dp.toPx()))
                drawCircle(Color(0xFF0B0C10), radius = r * 0.16f, center = c)
            }
        }
        // Booklet cover slightly offset left
        AlbumArtImage(
            artUri = artUri,
            contentDescription = "$title by $artist",
            modifier = Modifier
                .align(Alignment.CenterStart)
                .padding(start = 18.dp)
                .fillMaxSize(0.76f)
                .border(1.dp, Color.White.copy(alpha = 0.4f), RoundedCornerShape(4.dp)),
            cornerRadius = 4.dp,
            targetSizePx = 512
        )
        // Specular jewel-case sheen
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.linearGradient(
                        listOf(Color.White.copy(alpha = 0.18f), Color.Transparent, Color.White.copy(alpha = 0.08f))
                    )
                )
        )
    }
}
