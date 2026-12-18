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
    val colorFilter = remember(skin.bgSaturation) {
        val matrix = ColorMatrix().apply { setToSaturation(skin.bgSaturation.coerceIn(0f, 2f)) }
        ColorFilter.colorMatrix(matrix)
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
            BgCropMode.FILL, BgCropMode.FIT -> {
                val request = remember(context, parsedUri, allowRealTimeBlur) {
                    ImageRequest.Builder(context)
                        .data(parsedUri)
                        .size(if (allowRealTimeBlur) 960 else 720)
                        .crossfade(false)
                        .build()
                }
                AsyncImage(
                    model = request,
                    contentDescription = null,
                    colorFilter = colorFilter,
                    contentScale = if (skin.bgCropMode == BgCropMode.FILL) ContentScale.Crop else ContentScale.Fit,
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
