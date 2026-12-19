package com.example.ui.util

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

/**
 * Renders a 1080×1080 high-contrast lyric quote card offscreen and opens the system share sheet.
 */
object LyricQuoteExporter {
    suspend fun shareQuoteCard(
        context: Context,
        quote: String,
        trackTitle: String,
        artist: String,
        accentHex: Int = 0xFF3B82F6.toInt()
    ): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val size = 1080
            val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bmp)

            val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = LinearGradient(
                    0f, 0f, size.toFloat(), size.toFloat(),
                    intArrayOf(0xFF0E1117.toInt(), blendColor(0xFF151923.toInt(), accentHex, 0.28f), 0xFF090B10.toInt()),
                    null,
                    Shader.TileMode.CLAMP
                )
            }
            canvas.drawRect(0f, 0f, size.toFloat(), size.toFloat(), bgPaint)

            // Outer rounded card border
            val cardRect = RectF(68f, 68f, size - 68f, size - 68f)
            val cardFill = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.argb(38, 255, 255, 255) }
            val cardStroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = 3f
                color = Color.argb(72, 255, 255, 255)
            }
            canvas.drawRoundRect(cardRect, 56f, 56f, cardFill)
            canvas.drawRoundRect(cardRect, 56f, 56f, cardStroke)

            // Accent quote mark
            val markPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = accentHex
                textSize = 148f
                typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
            }
            canvas.drawText("“", 128f, 250f, markPaint)

            // Main lyric quote wrapped cleanly
            val textPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.WHITE
                textSize = if (quote.length > 90) 52f else 66f
                typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            }
            val layout = StaticLayout.Builder.obtain(quote.trim(), 0, quote.trim().length, textPaint, size - 270)
                .setAlignment(Layout.Alignment.ALIGN_NORMAL)
                .setLineSpacing(14f, 1.08f)
                .build()
            canvas.save()
            val quoteTop = ((size - layout.height) / 2f).coerceIn(240f, 440f)
            canvas.translate(135f, quoteTop)
            layout.draw(canvas)
            canvas.restore()

            // Footer track meta
            val divPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = accentHex
                strokeWidth = 5f
            }
            canvas.drawLine(135f, size - 220f, 240f, size - 220f, divPaint)

            val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.WHITE
                textSize = 38f
                typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            }
            val artistPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.argb(200, 226, 232, 240)
                textSize = 30f
                typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
            }
            canvas.drawText(trackTitle.take(36), 135f, size - 165f, titlePaint)
            canvas.drawText(artist.take(40), 135f, size - 122f, artistPaint)

            val outDir = File(context.cacheDir, "shared_quotes").apply { mkdirs() }
            val outFile = File(outDir, "lyric_quote_${System.currentTimeMillis()}.png")
            FileOutputStream(outFile).use { bmp.compress(Bitmap.CompressFormat.PNG, 95, it) }
            bmp.recycle()

            val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", outFile)
            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                type = "image/png"
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_TEXT, "\"$quote\" — $artist ($trackTitle)")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            val chooser = Intent.createChooser(shareIntent, "Share Lyric Quote").apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(chooser)
            "Lyric quote card ready to share"
        }
    }

    private fun blendColor(base: Int, tint: Int, ratio: Float): Int {
        val inv = 1f - ratio
        val r = (Color.red(base) * inv + Color.red(tint) * ratio).toInt().coerceIn(0, 255)
        val g = (Color.green(base) * inv + Color.green(tint) * ratio).toInt().coerceIn(0, 255)
        val b = (Color.blue(base) * inv + Color.blue(tint) * ratio).toInt().coerceIn(0, 255)
        return Color.rgb(r, g, b)
    }
}
