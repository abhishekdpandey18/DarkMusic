package com.example.ui.util

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.core.content.FileProvider
import androidx.core.graphics.ColorUtils
import androidx.core.graphics.drawable.toBitmap
import coil.imageLoader
import coil.request.ImageRequest
import coil.request.SuccessResult
import com.example.domain.model.WrappedBackdropSource
import com.example.domain.model.WrappedConfig
import com.example.domain.model.WrappedExportFormat
import com.example.domain.model.WrappedExportRatio
import com.example.domain.model.WrappedFontStyle
import com.example.domain.model.WrappedSlideType
import com.example.domain.model.WrappedSummary
import com.example.domain.model.formatDurationHms
import com.example.domain.model.formatShortHour
import com.example.domain.model.maskIfInitials
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

data class WrappedExportPalette(
    val bgTop: Int,
    val bgBottom: Int,
    val cardBg: Int,
    val accent: Int,
    val primaryText: Int,
    val secondaryText: Int
)

object WrappedCardExporter {

    fun contrastRatio(fg: Int, bg: Int): Double = ColorUtils.calculateContrast(fg, bg)

    fun enforceWcagPalette(
        bgTop: Int,
        bgBottom: Int,
        cardBg: Int,
        preferredAccent: Int
    ): WrappedExportPalette {
        val midBg = ColorUtils.blendARGB(bgTop, bgBottom, 0.5f)
        val lightInk = 0xFFF5F5F7.toInt()
        val darkInk = 0xFF111113.toInt()

        val primary = if (ColorUtils.calculateContrast(lightInk, cardBg) >= ColorUtils.calculateContrast(darkInk, cardBg)) {
            if (ColorUtils.calculateContrast(lightInk, cardBg) >= 4.5) lightInk else 0xFFFFFFFF.toInt()
        } else {
            if (ColorUtils.calculateContrast(darkInk, cardBg) >= 4.5) darkInk else 0xFF000000.toInt()
        }

        val secondaryCandidate = ColorUtils.blendARGB(primary, cardBg, 0.24f)
        val secondary = if (ColorUtils.calculateContrast(secondaryCandidate, cardBg) >= 4.5) {
            secondaryCandidate
        } else {
            primary
        }

        val hsl = FloatArray(3)
        ColorUtils.colorToHSL(preferredAccent, hsl)
        val brighten = ColorUtils.calculateLuminance(midBg) < 0.45
        var safeAccent = preferredAccent
        for (i in 0..16) {
            if (ColorUtils.calculateContrast(safeAccent, cardBg) >= 4.5 &&
                ColorUtils.calculateContrast(safeAccent, midBg) >= 4.5
            ) break
            hsl[2] = (hsl[2] + if (brighten) 0.05f else -0.05f).coerceIn(0.08f, 0.94f)
            safeAccent = ColorUtils.HSLToColor(hsl)
        }
        return WrappedExportPalette(
            bgTop = bgTop,
            bgBottom = bgBottom,
            cardBg = cardBg,
            accent = safeAccent,
            primaryText = primary,
            secondaryText = secondary
        )
    }

    suspend fun renderCardBitmap(
        context: Context,
        summary: WrappedSummary,
        config: WrappedConfig,
        slide: WrappedSlideType?,
        palette: WrappedExportPalette,
        ratio: WrappedExportRatio = config.exportRatio,
        cornerRadiusDp: Float = config.exportCornerRadiusDp,
        includeWatermark: Boolean = config.exportWatermark,
        customBgUri: String = ""
    ): Bitmap = withContext(Dispatchers.IO) {
        val w = ratio.widthPx
        val h = ratio.heightPx
        val density = (w / 360f)
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)

        val clipPath = Path().apply {
            val r = (cornerRadiusDp.coerceIn(0f, 48f) * density)
            addRoundRect(RectF(0f, 0f, w.toFloat(), h.toFloat()), r, r, Path.Direction.CW)
        }
        canvas.save()
        canvas.clipPath(clipPath)

        // Base gradient backdrop
        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(0f, 0f, w.toFloat(), h.toFloat(), palette.bgTop, palette.bgBottom, Shader.TileMode.CLAMP)
        }
        canvas.drawRect(0f, 0f, w.toFloat(), h.toFloat(), bgPaint)

        // Optional downsampled artwork / gallery backdrop (capped at 512px to stay OOM-safe)
        val backdropUriString = when (config.backdropSource) {
            WrappedBackdropSource.GALLERY_BG -> customBgUri.takeIf { it.isNotBlank() }
            WrappedBackdropSource.BLUR_TOP_ART -> summary.topArtUri
            WrappedBackdropSource.APP_THEME -> null
        }
        val bgArt = loadDownsampledBitmap(context, backdropUriString, maxPx = 512)
        if (bgArt != null) {
            val srcW = bgArt.width.toFloat()
            val srcH = bgArt.height.toFloat()
            val scale = maxOf(w / srcW, h / srcH)
            val dw = srcW * scale
            val dh = srcH * scale
            val dst = RectF((w - dw) / 2f, (h - dh) / 2f, (w + dw) / 2f, (h + dh) / 2f)
            val artPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG).apply { alpha = 110 }
            canvas.drawBitmap(bgArt, null, dst, artPaint)
            bgArt.recycle()
            val isLight = ColorUtils.calculateLuminance(palette.bgTop) >= 0.45
            val scrimColor = if (isLight) 0xBBF4F5F8.toInt() else 0xC809090C.toInt()
            canvas.drawColor(scrimColor)
        }

        // Decorative glow orb
        val orbPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = ColorUtils.setAlphaComponent(palette.accent, 52)
        }
        canvas.drawCircle(w * 0.85f, h * 0.14f, w * 0.42f, orbPaint)
        canvas.drawCircle(w * 0.14f, h * 0.88f, w * 0.34f, orbPaint)

        val typeface = when (config.fontStyle) {
            WrappedFontStyle.MODERN -> Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            WrappedFontStyle.EDITORIAL -> Typeface.create(Typeface.SERIF, Typeface.BOLD)
            WrappedFontStyle.MONO -> Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
        }
        val bodyTypeface = when (config.fontStyle) {
            WrappedFontStyle.MONO -> Typeface.MONOSPACE
            else -> Typeface.SANS_SERIF
        }

        val pad = w * 0.085f
        val innerW = w - pad * 2f

        val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = palette.accent
            textSize = 13f * density
            this.typeface = typeface
            letterSpacing = 0.08f
        }
        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = palette.primaryText
            textSize = 30f * density
            this.typeface = typeface
        }
        val heroPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = palette.primaryText
            textSize = 42f * density
            this.typeface = typeface
        }
        val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = palette.primaryText
            textSize = 16f * density
            this.typeface = Typeface.create(bodyTypeface, Typeface.BOLD)
        }
        val subPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = palette.secondaryText
            textSize = 12.5f * density
            this.typeface = Typeface.create(bodyTypeface, Typeface.NORMAL)
        }
        val cardPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = ColorUtils.setAlphaComponent(palette.cardBg, 232)
        }

        var y = h * 0.09f
        canvas.drawText("MUSIC WRAPPED • ${summary.periodLabel.uppercase()}", pad, y, labelPaint)
        y += 38f * density

        val heading = when (slide) {
            WrappedSlideType.TOP_TRACKS -> "Your Top Tracks"
            WrappedSlideType.TOP_ARTISTS -> "Artists on Repeat"
            WrappedSlideType.TOP_ALBUMS_GENRES -> "Albums & Genres"
            WrappedSlideType.AUDIOPHILE_FORMAT -> "Audio Quality Profile"
            WrappedSlideType.TIME_STREAKS -> "Peak Hour & Streaks"
            WrappedSlideType.LOYALTY_DISCOVERY -> "Loyalty & Discovery"
            else -> "Your Listening\nSnapshot"
        }
        heading.split("\n").forEach { line ->
            canvas.drawText(line, pad, y, titlePaint)
            y += 35f * density
        }
        y += 14f * density

        fun maskedCount(text: String): String = if (config.privacyBlurCounts) "•••" else text

        fun drawCardBox(top: Float, height: Float) {
            val rect = RectF(pad, top, w - pad, top + height)
            val rad = 20f * density
            canvas.drawRoundRect(rect, rad, rad, cardPaint)
        }

        when (slide) {
            WrappedSlideType.TOP_TRACKS -> {
                val items = summary.topTracks.take(5)
                val rowH = 56f * density
                drawCardBox(y, (items.size.coerceAtLeast(1) * rowH) + 28f * density)
                var ry = y + 36f * density
                items.forEachIndexed { idx, item ->
                    canvas.drawText("${idx + 1}", pad + 16f * density, ry, labelPaint)
                    canvas.drawText(
                        ellipsize(maskIfInitials(item.title, config.privacyInitialsOnly), innerW * 0.62f, bodyPaint),
                        pad + 42f * density,
                        ry,
                        bodyPaint
                    )
                    canvas.drawText(
                        "${ellipsize(maskIfInitials(item.subtitle, config.privacyInitialsOnly), innerW * 0.45f, subPaint)} · ${maskedCount("${item.playCount} plays")}",
                        pad + 42f * density,
                        ry + 18f * density,
                        subPaint
                    )
                    ry += rowH
                }
            }

            WrappedSlideType.TOP_ARTISTS -> {
                val items = summary.topArtists.take(5)
                val rowH = 56f * density
                drawCardBox(y, (items.size.coerceAtLeast(1) * rowH) + 28f * density)
                var ry = y + 36f * density
                items.forEachIndexed { idx, item ->
                    canvas.drawText("#${idx + 1}", pad + 14f * density, ry, labelPaint)
                    canvas.drawText(
                        ellipsize(maskIfInitials(item.title, config.privacyInitialsOnly), innerW * 0.62f, bodyPaint),
                        pad + 48f * density,
                        ry,
                        bodyPaint
                    )
                    canvas.drawText(
                        "${maskedCount(formatDurationHms(item.totalMs))} · ${maskedCount("${item.playCount} plays")}",
                        pad + 48f * density,
                        ry + 18f * density,
                        subPaint
                    )
                    ry += rowH
                }
            }

            WrappedSlideType.AUDIOPHILE_FORMAT -> {
                drawCardBox(y, 180f * density)
                canvas.drawText(String.format("%.0f%% Lossless", summary.losslessSharePct), pad + 20f * density, y + 52f * density, heroPaint)
                canvas.drawText("Average bitrate: ${if (summary.avgBitrateKbps > 0) "${summary.avgBitrateKbps} kbps" else "—"}", pad + 20f * density, y + 84f * density, subPaint)
                canvas.drawText("Top output: ${summary.topOutputRoute}", pad + 20f * density, y + 112f * density, bodyPaint)
                val topFormats = summary.formatBreakdown.take(3).joinToString("  •  ") { "${it.label} ${it.percentage.toInt()}%" }
                canvas.drawText(topFormats.ifBlank { "No format data yet" }, pad + 20f * density, y + 146f * density, subPaint)
            }

            WrappedSlideType.TIME_STREAKS -> {
                drawCardBox(y, 200f * density)
                canvas.drawText(formatShortHour(summary.peakHour), pad + 20f * density, y + 52f * density, heroPaint)
                canvas.drawText("Peak listening hour of the day", pad + 20f * density, y + 80f * density, subPaint)
                canvas.drawText("${summary.longestStreakDays} day streak  •  ${summary.activeDays} active days", pad + 20f * density, y + 116f * density, bodyPaint)
                drawMiniHistogram(canvas, summary.hourlyMs, pad + 20f * density, y + 138f * density, innerW - 40f * density, 46f * density, palette.accent)
            }

            else -> {
                // Hero Summary card (used for HERO_TIME, LOYALTY_DISCOVERY, or overall snapshot)
                val topArt = loadDownsampledBitmap(context, summary.topArtUri, maxPx = 384)
                if (topArt != null && h >= 1200) {
                    val artSize = (innerW * 0.42f).coerceAtMost(280f * density)
                    val artRect = RectF(pad, y, pad + artSize, y + artSize)
                    val artPath = Path().apply { addRoundRect(artRect, 20f * density, 20f * density, Path.Direction.CW) }
                    canvas.save()
                    canvas.clipPath(artPath)
                    canvas.drawBitmap(topArt, null, artRect, Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG))
                    canvas.restore()
                    topArt.recycle()
                    y += artSize + 24f * density
                }

                drawCardBox(y, 126f * density)
                canvas.drawText(
                    maskedCount(formatDurationHms(summary.totalMs)),
                    pad + 20f * density,
                    y + 56f * density,
                    heroPaint
                )
                val deltaStr = summary.deltaPercent?.let { d ->
                    val sign = if (d >= 0) "+" else ""
                    "$sign$d% vs previous period"
                } ?: "${summary.activeDays} active days"
                canvas.drawText(
                    "${maskedCount("${summary.totalPlays} plays")}  •  $deltaStr",
                    pad + 20f * density,
                    y + 92f * density,
                    subPaint
                )
                y += 146f * density

                val topTrack = summary.topTracks.firstOrNull()
                val topArtist = summary.topArtists.firstOrNull()
                drawCardBox(y, 146f * density)
                canvas.drawText("TOP TRACK", pad + 20f * density, y + 28f * density, labelPaint)
                canvas.drawText(
                    ellipsize(maskIfInitials(topTrack?.title ?: "Keep listening to unlock", config.privacyInitialsOnly), innerW - 40f * density, bodyPaint),
                    pad + 20f * density,
                    y + 54f * density,
                    bodyPaint
                )
                canvas.drawText("TOP ARTIST", pad + 20f * density, y + 90f * density, labelPaint)
                canvas.drawText(
                    ellipsize(maskIfInitials(topArtist?.title ?: "—", config.privacyInitialsOnly), innerW - 40f * density, bodyPaint),
                    pad + 20f * density,
                    y + 116f * density,
                    bodyPaint
                )
                y += 166f * density

                if (y + 84f * density < h - 80f * density) {
                    drawCardBox(y, 76f * density)
                    canvas.drawText(
                        "${summary.longestStreakDays}d streak  •  ${summary.losslessSharePct.toInt()}% lossless  •  ${summary.topOutputRoute}",
                        pad + 20f * density,
                        y + 45f * density,
                        bodyPaint.apply { textSize = 13.5f * density }
                    )
                }
            }
        }

        if (includeWatermark) {
            val wmPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = palette.secondaryText
                textSize = 11.5f * density
                this.typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
                textAlign = Paint.Align.CENTER
            }
            canvas.drawText("DARK-PLAYER • 100% Offline Listening Insights", w / 2f, h - 32f * density, wmPaint)
        }

        canvas.restore()
        bmp
    }

    suspend fun saveToPictures(
        context: Context,
        bitmap: Bitmap,
        format: WrappedExportFormat,
        baseName: String
    ): Result<Uri> = withContext(Dispatchers.IO) {
        runCatching {
            val safeName = "${baseName.replace(Regex("[^a-zA-Z0-9_-]"), "_")}.${format.ext}"
            val compressFmt = compressFormatFor(format)
            val resolver = context.contentResolver
            val values = ContentValues().apply {
                put(MediaStore.Images.Media.DISPLAY_NAME, safeName)
                put(MediaStore.Images.Media.MIME_TYPE, format.mimeType)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    put(MediaStore.Images.Media.RELATIVE_PATH, "${Environment.DIRECTORY_PICTURES}/MusicWrapped")
                    put(MediaStore.Images.Media.IS_PENDING, 1)
                }
            }
            val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
                ?: error("Could not create MediaStore entry")
            resolver.openOutputStream(uri)?.use { out ->
                if (!bitmap.compress(compressFmt, 92, out)) error("Failed to encode image")
            } ?: error("Could not open output stream")
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                values.clear()
                values.put(MediaStore.Images.Media.IS_PENDING, 0)
                resolver.update(uri, values, null, null)
            }
            uri
        }
    }

    suspend fun writeTempShareUri(
        context: Context,
        bitmap: Bitmap,
        format: WrappedExportFormat,
        baseName: String
    ): Result<Uri> = withContext(Dispatchers.IO) {
        runCatching {
            val dir = File(context.cacheDir, "wrapped_shares").apply { mkdirs() }
            val safeName = "${baseName.replace(Regex("[^a-zA-Z0-9_-]"), "_")}.${format.ext}"
            val file = File(dir, safeName)
            FileOutputStream(file).use { out ->
                if (!bitmap.compress(compressFormatFor(format), 92, out)) error("Failed to encode image")
            }
            FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        }
    }

    fun launchShareSheet(context: Context, uri: Uri, mimeType: String, title: String) {
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = mimeType
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, title)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        val chooser = Intent.createChooser(intent, "Share Music Wrapped Card").apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(chooser)
    }

    private fun compressFormatFor(format: WrappedExportFormat): Bitmap.CompressFormat = when (format) {
        WrappedExportFormat.PNG -> Bitmap.CompressFormat.PNG
        WrappedExportFormat.WEBP -> if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            Bitmap.CompressFormat.WEBP_LOSSY
        } else {
            @Suppress("DEPRECATION")
            Bitmap.CompressFormat.WEBP
        }
    }

    private suspend fun loadDownsampledBitmap(context: Context, uriStr: String?, maxPx: Int): Bitmap? {
        if (uriStr.isNullOrBlank()) return null
        return runCatching {
            val req = ImageRequest.Builder(context)
                .data(Uri.parse(uriStr))
                .size(maxPx)
                .allowHardware(false)
                .build()
            val res = context.imageLoader.execute(req)
            if (res is SuccessResult) res.drawable.toBitmap(config = Bitmap.Config.ARGB_8888) else null
        }.getOrNull()
    }

    private fun ellipsize(text: String, maxWidth: Float, paint: Paint): String {
        if (paint.measureText(text) <= maxWidth) return text
        var end = text.length
        while (end > 1 && paint.measureText(text.substring(0, end) + "…") > maxWidth) {
            end--
        }
        return text.substring(0, end.coerceAtLeast(1)) + "…"
    }

    private fun drawMiniHistogram(
        canvas: Canvas,
        hourlyMs: List<Long>,
        left: Float,
        top: Float,
        width: Float,
        height: Float,
        accent: Int
    ) {
        val maxVal = (hourlyMs.maxOrNull() ?: 0L).coerceAtLeast(1L)
        val count = hourlyMs.size.coerceAtLeast(1)
        val step = width / count
        val barW = (step * 0.65f).coerceAtLeast(2f)
        val barPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = accent }
        val basePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = ColorUtils.setAlphaComponent(accent, 45) }
        hourlyMs.forEachIndexed { i, v ->
            val frac = (v.toFloat() / maxVal.toFloat()).coerceIn(0f, 1f)
            val bh = (height * frac).coerceAtLeast(4f)
            val x = left + i * step
            canvas.drawRoundRect(RectF(x, top, x + barW, top + height), 3f, 3f, basePaint)
            canvas.drawRoundRect(RectF(x, top + height - bh, x + barW, top + height), 3f, 3f, barPaint)
        }
    }
}
