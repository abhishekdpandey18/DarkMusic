package com.example.ui.components

import android.content.Context
import android.net.Uri
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.blur
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.ImageShader
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.graphics.drawable.toBitmap
import coil.compose.AsyncImage
import coil.imageLoader
import coil.request.ImageRequest
import coil.request.SuccessResult
import com.example.domain.model.BgCropMode
import com.example.domain.model.SkinConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

/**
 * Copies the user-picked gallery photo safely into app-internal storage so it remains
 * readable across reboots even when a photo provider omits persistable URI grants.
 */
suspend fun copyGalleryImageToInternal(context: Context, sourceUri: Uri): String? =
    withContext(Dispatchers.IO) {
        runCatching {
            val dest = File(context.filesDir, "custom_bg_${System.currentTimeMillis()}.jpg")
            // Clean up any previous custom background copies to keep storage bounded
            context.filesDir.listFiles { f -> f.name.startsWith("custom_bg_") && f.name != dest.name }
                ?.forEach { it.delete() }
            context.contentResolver.openInputStream(sourceUri)?.use { input ->
                dest.outputStream().use { output -> input.copyTo(output) }
            } ?: return@withContext null
            Uri.fromFile(dest).toString()
        }.getOrNull()
    }

suspend fun clearCustomGalleryBackground(context: Context) = withContext(Dispatchers.IO) {
    runCatching {
        context.filesDir.listFiles { f -> f.name.startsWith("custom_bg_") }?.forEach { it.delete() }
    }
}

/**
 * Renders the user's persisted custom gallery background image with live blur, opacity,
 * saturation, dimness, and Fill / Fit / Tile crop mode. Zero impact when customBgUri is blank.
 */
@Composable
fun CustomGalleryBackdropLayer(
    skin: SkinConfig,
    allowRealTimeBlur: Boolean,
    dimBaseColor: Color = Color.Black,
    modifier: Modifier = Modifier
) {
    if (skin.customBgUri.isBlank()) return
    val context = LocalContext.current
    val parsedUri = remember(skin.customBgUri) { Uri.parse(skin.customBgUri) }
    val colorFilter = remember(skin.bgSaturation, skin.bgContrast) {
        val sat = ColorMatrix().apply { setToSaturation(skin.bgSaturation.coerceIn(0f, 2f)) }
        val c = skin.bgContrast.coerceIn(0.6f, 1.8f)
        val t = (1f - c) * 127.5f
        val contrast = ColorMatrix(
            floatArrayOf(
                c, 0f, 0f, 0f, t,
                0f, c, 0f, 0f, t,
                0f, 0f, c, 0f, t,
                0f, 0f, 0f, 1f, 0f
            )
        )
        sat.timesAssign(contrast)
        ColorFilter.colorMatrix(sat)
    }
    val blurModifier = if (allowRealTimeBlur && skin.bgBlurDp > 0.5f) {
        Modifier.blur(skin.bgBlurDp.coerceIn(0f, 48f).dp)
    } else Modifier

    Box(modifier = modifier.fillMaxSize()) {
        when (skin.bgCropMode) {
            BgCropMode.TILE -> {
                var tileBitmap by remember(parsedUri) { mutableStateOf<ImageBitmap?>(null) }
                LaunchedEffect(parsedUri) {
                    val req = ImageRequest.Builder(context)
                        .data(parsedUri)
                        .size(384)
                        .allowHardware(false)
                        .build()
                    val res = context.imageLoader.execute(req)
                    if (res is SuccessResult) {
                        tileBitmap = res.drawable.toBitmap().asImageBitmap()
                    }
                }
                tileBitmap?.let { bmp ->
                    val brush = remember(bmp) {
                        ShaderBrush(ImageShader(bmp, TileMode.Repeated, TileMode.Repeated))
                    }
                    Canvas(
                        modifier = Modifier
                            .fillMaxSize()
                            .then(blurModifier)
                            .alpha(skin.bgOpacity.coerceIn(0.05f, 1f))
                    ) {
                        drawRect(brush = brush, colorFilter = colorFilter)
                    }
                }
            }
            BgCropMode.FILL, BgCropMode.FIT, BgCropMode.PAN_PARALLAX, BgCropMode.TOP_ALIGNED -> {
                val request = remember(context, parsedUri, allowRealTimeBlur) {
                    ImageRequest.Builder(context)
                        .data(parsedUri)
                        .size(if (allowRealTimeBlur) 960 else 720)
                        .crossfade(false)
                        .build()
                }
                val contentScale = when (skin.bgCropMode) {
                    BgCropMode.FIT -> ContentScale.Fit
                    else -> ContentScale.Crop
                }
                val alignment = if (skin.bgCropMode == BgCropMode.TOP_ALIGNED) {
                    androidx.compose.ui.Alignment.TopCenter
                } else {
                    androidx.compose.ui.Alignment.Center
                }
                AsyncImage(
                    model = request,
                    contentDescription = null,
                    colorFilter = colorFilter,
                    contentScale = contentScale,
                    alignment = alignment,
                    modifier = Modifier
                        .fillMaxSize()
                        .then(blurModifier)
                        .alpha(skin.bgOpacity.coerceIn(0.05f, 1f))
                )
            }
        }
        if (skin.bgDimness > 0.01f) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(dimBaseColor.copy(alpha = skin.bgDimness.coerceIn(0f, 0.9f)))
            )
        }
    }
}

/**
 * Samples a tiny 32x32 software bitmap of [uriString] off the main thread to estimate
 * average perceptual luminance (0.0 = pure black, 1.0 = pure white) for contrast-safe
 * text, scrims, and system status/navigation bar icon appearance.
 */
@Composable
fun rememberImageLuminance(uriString: String?): Float? {
    val context = LocalContext.current
    var luminance by remember(uriString) { mutableStateOf<Float?>(null) }

    LaunchedEffect(uriString) {
        if (uriString.isNullOrBlank()) {
            luminance = null
            return@LaunchedEffect
        }
        luminance = withContext(Dispatchers.IO) {
            runCatching {
                val req = ImageRequest.Builder(context)
                    .data(Uri.parse(uriString))
                    .size(32)
                    .allowHardware(false)
                    .build()
                val res = context.imageLoader.execute(req)
                if (res is SuccessResult) {
                    val bmp = res.drawable.toBitmap(32, 32)
                    var sum = 0.0
                    var count = 0
                    val step = 2
                    for (y in 0 until bmp.height step step) {
                        for (x in 0 until bmp.width step step) {
                            sum += androidx.core.graphics.ColorUtils.calculateLuminance(bmp.getPixel(x, y))
                            count++
                        }
                    }
                    if (count > 0) (sum / count).toFloat() else null
                } else null
            }.getOrNull()
        }
    }
    return luminance
}
