package com.example.service

import android.app.Notification
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Rect
import android.os.Build
import android.os.Bundle
import android.view.View
import android.widget.RemoteViews
import androidx.annotation.OptIn
import androidx.core.app.NotificationCompat
import androidx.core.graphics.ColorUtils
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.session.CommandButton
import androidx.media3.session.MediaNotification
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaStyleNotificationHelper
import com.example.DarkPlayerApplication
import com.example.MainActivity
import com.example.R
import com.example.domain.model.AppPreferences
import com.example.domain.model.NotificationActionType
import com.example.domain.model.NotificationBgStyle
import com.example.domain.model.NotificationRenderMode
import com.example.domain.model.NotificationTimeFormat
import com.google.common.collect.ImmutableList
import java.util.concurrent.TimeUnit
import kotlin.math.max

/**
 * Ultimate customizable MediaNotification.Provider supporting both native Android 13+
 * MediaStyle controls and Samsung One UI custom RemoteViews layouts (blur/AMOLED/Material You,
 * reorderable actions, optional seekbar, timestamp formats, compact vs expanded view).
 */
@OptIn(UnstableApi::class)
class NotificationPlayerManager(
    private val context: Context,
    private val prefsProvider: () -> AppPreferences,
    private val favoritesProvider: () -> Set<Long>,
    private val boostActiveProvider: () -> Boolean
) : MediaNotification.Provider {

    private var cachedArtUri: String? = null
    private var cachedArtBitmap: Bitmap? = null
    private var cachedBlurredBitmap: Bitmap? = null
    private var cachedTintColor: Int = Color.parseColor("#FF1C1C1E")

    override fun createNotification(
        mediaSession: MediaSession,
        mediaButtonPreferences: ImmutableList<CommandButton>,
        actionFactory: MediaNotification.ActionFactory,
        onNotificationChangedCallback: MediaNotification.Provider.Callback
    ): MediaNotification {
        val player = mediaSession.player
        val prefs = prefsProvider()
        val studio = prefs.studio
        val skin = prefs.skin
        val useCustomRemoteViews = when (studio.notifRenderMode) {
            NotificationRenderMode.SYSTEM_MEDIA -> false
            NotificationRenderMode.CUSTOM_ONE_UI -> true
            NotificationRenderMode.HYBRID -> Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU || studio.notifCompactView
        }

        val currentId = player.currentMediaItem?.mediaId?.toLongOrNull()
        val isFav = currentId != null && currentId in favoritesProvider()
        val isPlaying = player.isPlaying
        val isShuffle = player.shuffleModeEnabled
        val isBoostActive = boostActiveProvider()

        val meta = player.currentMediaItem?.mediaMetadata
        val title = meta?.title?.toString()?.takeIf { it.isNotBlank() } ?: "DARK-PLAYER"
        val artist = meta?.artist?.toString()?.takeIf { it.isNotBlank() } ?: "One UI Audio Studio"
        val artUriStr = meta?.artworkUri?.toString()

        // Ensure cached bitmap matches current media item (lightweight async-safe decoding)
        if (artUriStr != cachedArtUri) {
            cachedArtUri = artUriStr
            cachedArtBitmap = decodeTinyArt(meta?.artworkData)
            cachedBlurredBitmap = cachedArtBitmap?.let { createSoftBlurredBg(it) }
            cachedTintColor = cachedArtBitmap?.let { extractDominantDarkTint(it) }
                ?: Color.parseColor("#FF1C1C1E")
        }

        val contentIntent = PendingIntent.getActivity(
            context,
            100,
            Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            },
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        val orderedActions = studio.notifActionOrder
            .filter { it in studio.notifVisibleActions }
            .ifEmpty { listOf(NotificationActionType.PREVIOUS, NotificationActionType.PLAY_PAUSE, NotificationActionType.NEXT) }

        val notification = if (useCustomRemoteViews) {
            buildCustomRemoteViewsNotification(
                mediaSession = mediaSession,
                player = player,
                title = title,
                artist = artist,
                isPlaying = isPlaying,
                isFav = isFav,
                isShuffle = isShuffle,
                isBoostActive = isBoostActive,
                orderedActions = orderedActions,
                contentIntent = contentIntent,
                bgStyle = studio.notifBgStyle,
                timeFormat = studio.notifTimeFormat,
                showSeekbar = skin.notifShowSeekbar,
                compactOnly = studio.notifCompactView,
                boostPercent = if (studio.volumeBoostEnabled) studio.volumeBoostPercent else 100
            )
        } else {
            buildSystemMediaStyleNotification(
                mediaSession = mediaSession,
                title = title,
                artist = artist,
                isPlaying = isPlaying,
                isFav = isFav,
                isShuffle = isShuffle,
                isBoostActive = isBoostActive,
                orderedActions = orderedActions,
                contentIntent = contentIntent
            )
        }

        return MediaNotification(NOTIFICATION_ID, notification)
    }

    override fun handleCustomCommand(
        session: MediaSession,
        action: String,
        extras: Bundle
    ): Boolean = false

    override fun getNotificationChannelInfo(): MediaNotification.Provider.NotificationChannelInfo =
        MediaNotification.Provider.NotificationChannelInfo(
            DarkPlayerApplication.PLAYBACK_CHANNEL_ID,
            context.getString(R.string.notification_channel_name)
        )

    private fun buildSystemMediaStyleNotification(
        mediaSession: MediaSession,
        title: String,
        artist: String,
        isPlaying: Boolean,
        isFav: Boolean,
        isShuffle: Boolean,
        isBoostActive: Boolean,
        orderedActions: List<NotificationActionType>,
        contentIntent: PendingIntent
    ): Notification {
        val builder = NotificationCompat.Builder(context, DarkPlayerApplication.PLAYBACK_CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notif_play)
            .setContentTitle(title)
            .setContentText(artist)
            .setContentIntent(contentIntent)
            .setOnlyAlertOnce(true)
            .setOngoing(isPlaying)
            .setShowWhen(false)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setColor(cachedTintColor)

        cachedArtBitmap?.let { builder.setLargeIcon(it) }

        val limited = orderedActions.take(5)
        limited.forEachIndexed { idx, action ->
            builder.addAction(
                NotificationCompat.Action.Builder(
                    iconForAction(action, isPlaying, isFav),
                    labelForAction(action, isPlaying, isFav, isShuffle, isBoostActive),
                    pendingIntentForAction(action, 200 + idx)
                ).build()
            )
        }

        val compactIndices = when {
            limited.size >= 3 -> {
                val playIdx = limited.indexOf(NotificationActionType.PLAY_PAUSE)
                if (playIdx > 0 && playIdx < limited.lastIndex) {
                    intArrayOf(playIdx - 1, playIdx, playIdx + 1)
                } else {
                    intArrayOf(0, 1, 2)
                }
            }
            limited.size == 2 -> intArrayOf(0, 1)
            limited.size == 1 -> intArrayOf(0)
            else -> intArrayOf()
        }

        val mediaStyle = MediaStyleNotificationHelper.MediaStyle(mediaSession)
            .setShowActionsInCompactView(*compactIndices)
        builder.setStyle(mediaStyle)
        return builder.build()
    }

    private fun buildCustomRemoteViewsNotification(
        mediaSession: MediaSession,
        player: Player,
        title: String,
        artist: String,
        isPlaying: Boolean,
        isFav: Boolean,
        isShuffle: Boolean,
        isBoostActive: Boolean,
        orderedActions: List<NotificationActionType>,
        contentIntent: PendingIntent,
        bgStyle: NotificationBgStyle,
        timeFormat: NotificationTimeFormat,
        showSeekbar: Boolean,
        compactOnly: Boolean,
        boostPercent: Int
    ): Notification {
        val posMs = player.currentPosition.coerceAtLeast(0L)
        val durMs = player.duration.takeIf { it > 0L } ?: 0L
        val progress = if (durMs > 0L) ((posMs * 1000L) / durMs).toInt().coerceIn(0, 1000) else 0
        val timeText = formatTimestamp(posMs, durMs, timeFormat)

        val compactRv = RemoteViews(context.packageName, R.layout.notification_player_compact)
        applyBackgroundStyle(compactRv, R.id.notif_root, R.id.notif_bg_image, bgStyle)
        compactRv.setTextViewText(R.id.notif_title, title)
        compactRv.setTextViewText(R.id.notif_artist, artist)
        if (timeText != null) {
            compactRv.setViewVisibility(R.id.notif_time_compact, View.VISIBLE)
            compactRv.setTextViewText(R.id.notif_time_compact, timeText)
        } else {
            compactRv.setViewVisibility(R.id.notif_time_compact, View.GONE)
        }
        if (cachedArtBitmap != null) {
            compactRv.setImageViewBitmap(R.id.notif_art, cachedArtBitmap)
        } else {
            compactRv.setImageViewResource(R.id.notif_art, R.mipmap.ic_launcher)
        }

        val compactSlots = intArrayOf(R.id.notif_btn_1, R.id.notif_btn_2, R.id.notif_btn_3)
        val compactActions = pickCompactThree(orderedActions)
        compactSlots.forEachIndexed { idx, viewId ->
            val act = compactActions.getOrNull(idx)
            if (act != null) {
                compactRv.setViewVisibility(viewId, View.VISIBLE)
                compactRv.setImageViewResource(viewId, iconForAction(act, isPlaying, isFav))
                compactRv.setInt(viewId, "setColorFilter", tintForAction(act, isShuffle, isFav, isBoostActive))
                compactRv.setOnClickPendingIntent(viewId, pendingIntentForAction(act, 300 + idx))
            } else {
                compactRv.setViewVisibility(viewId, View.GONE)
            }
        }

        val expandedRv = if (compactOnly) {
            compactRv
        } else {
            RemoteViews(context.packageName, R.layout.notification_player_expanded).also { exp ->
                applyBackgroundStyle(exp, R.id.notif_root_expanded, R.id.notif_bg_image_exp, bgStyle)
                exp.setTextViewText(R.id.notif_title_exp, title)
                exp.setTextViewText(R.id.notif_artist_exp, artist)
                if (cachedArtBitmap != null) {
                    exp.setImageViewBitmap(R.id.notif_art_exp, cachedArtBitmap)
                } else {
                    exp.setImageViewResource(R.id.notif_art_exp, R.mipmap.ic_launcher)
                }
                if (isBoostActive && boostPercent > 100) {
                    exp.setViewVisibility(R.id.notif_badge_exp, View.VISIBLE)
                    exp.setTextViewText(R.id.notif_badge_exp, "BOOST ${boostPercent}%")
                } else {
                    exp.setViewVisibility(R.id.notif_badge_exp, View.GONE)
                }
                if (timeText != null) {
                    exp.setViewVisibility(R.id.notif_time_exp, View.VISIBLE)
                    exp.setTextViewText(R.id.notif_time_exp, timeText)
                } else {
                    exp.setViewVisibility(R.id.notif_time_exp, View.GONE)
                }
                if (showSeekbar) {
                    exp.setViewVisibility(R.id.notif_progress_exp, View.VISIBLE)
                    exp.setProgressBar(R.id.notif_progress_exp, 1000, progress, false)
                } else {
                    exp.setViewVisibility(R.id.notif_progress_exp, View.GONE)
                }
                val expSlots = intArrayOf(
                    R.id.notif_exp_btn_1,
                    R.id.notif_exp_btn_2,
                    R.id.notif_exp_btn_3,
                    R.id.notif_exp_btn_4,
                    R.id.notif_exp_btn_5,
                    R.id.notif_exp_btn_6,
                    R.id.notif_exp_btn_7
                )
                expSlots.forEachIndexed { idx, viewId ->
                    val act = orderedActions.getOrNull(idx)
                    if (act != null) {
                        exp.setViewVisibility(viewId, View.VISIBLE)
                        exp.setImageViewResource(viewId, iconForAction(act, isPlaying, isFav))
                        exp.setInt(viewId, "setColorFilter", tintForAction(act, isShuffle, isFav, isBoostActive))
                        exp.setOnClickPendingIntent(viewId, pendingIntentForAction(act, 400 + idx))
                    } else {
                        exp.setViewVisibility(viewId, View.GONE)
                    }
                }
            }
        }

        return NotificationCompat.Builder(context, DarkPlayerApplication.PLAYBACK_CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notif_play)
            .setContentTitle(title)
            .setContentText(artist)
            .setContentIntent(contentIntent)
            .setCustomContentView(compactRv)
            .setCustomBigContentView(expandedRv)
            .setStyle(MediaStyleNotificationHelper.DecoratedMediaCustomViewStyle(mediaSession))
            .setOnlyAlertOnce(true)
            .setOngoing(isPlaying)
            .setShowWhen(false)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setColor(cachedTintColor)
            .build()
    }

    private fun applyBackgroundStyle(
        rv: RemoteViews,
        rootId: Int,
        bgImageId: Int,
        style: NotificationBgStyle
    ) {
        when (style) {
            NotificationBgStyle.AMOLED_BLACK -> {
                rv.setInt(rootId, "setBackgroundColor", Color.BLACK)
                rv.setViewVisibility(bgImageId, View.GONE)
            }
            NotificationBgStyle.MATERIAL_YOU -> {
                val dynamicTint = ColorUtils.blendARGB(cachedTintColor, Color.parseColor("#FF1C1C1E"), 0.35f)
                rv.setInt(rootId, "setBackgroundColor", dynamicTint)
                rv.setViewVisibility(bgImageId, View.GONE)
            }
            NotificationBgStyle.ALBUM_ART_BLUR -> {
                rv.setInt(rootId, "setBackgroundColor", Color.parseColor("#FF111115"))
                val blur = cachedBlurredBitmap
                if (blur != null) {
                    rv.setViewVisibility(bgImageId, View.VISIBLE)
                    rv.setImageViewBitmap(bgImageId, blur)
                } else {
                    rv.setViewVisibility(bgImageId, View.GONE)
                }
            }
        }
    }

    private fun pickCompactThree(actions: List<NotificationActionType>): List<NotificationActionType> {
        if (actions.size <= 3) return actions
        val playIdx = actions.indexOf(NotificationActionType.PLAY_PAUSE)
        if (playIdx > 0 && playIdx < actions.lastIndex) {
            return listOf(actions[playIdx - 1], actions[playIdx], actions[playIdx + 1])
        }
        return actions.take(3)
    }

    private fun iconForAction(action: NotificationActionType, isPlaying: Boolean, isFav: Boolean): Int =
        when (action) {
            NotificationActionType.SHUFFLE -> R.drawable.ic_notif_shuffle
            NotificationActionType.PREVIOUS -> R.drawable.ic_notif_prev
            NotificationActionType.PLAY_PAUSE -> if (isPlaying) R.drawable.ic_notif_pause else R.drawable.ic_notif_play
            NotificationActionType.NEXT -> R.drawable.ic_notif_next
            NotificationActionType.FAVORITE -> if (isFav) R.drawable.ic_notif_fav_on else R.drawable.ic_notif_fav_off
            NotificationActionType.VOLUME_BOOST -> R.drawable.ic_notif_boost
            NotificationActionType.CLOSE -> R.drawable.ic_notif_close
        }

    private fun tintForAction(
        action: NotificationActionType,
        isShuffle: Boolean,
        isFav: Boolean,
        isBoostActive: Boolean
    ): Int = when (action) {
        NotificationActionType.FAVORITE -> if (isFav) Color.parseColor("#FFFF5A79") else Color.WHITE
        NotificationActionType.SHUFFLE -> if (isShuffle) Color.parseColor("#FF00E5FF") else Color.parseColor("#B8FFFFFF")
        NotificationActionType.VOLUME_BOOST -> if (isBoostActive) Color.parseColor("#FFFFB74D") else Color.WHITE
        else -> Color.WHITE
    }

    private fun labelForAction(
        action: NotificationActionType,
        isPlaying: Boolean,
        isFav: Boolean,
        isShuffle: Boolean,
        isBoostActive: Boolean
    ): String = when (action) {
        NotificationActionType.SHUFFLE -> if (isShuffle) "Shuffle On" else "Shuffle"
        NotificationActionType.PREVIOUS -> "Previous"
        NotificationActionType.PLAY_PAUSE -> if (isPlaying) "Pause" else "Play"
        NotificationActionType.NEXT -> "Next"
        NotificationActionType.FAVORITE -> if (isFav) "Unfavorite" else "Favorite"
        NotificationActionType.VOLUME_BOOST -> if (isBoostActive) "Boost On" else "Boost"
        NotificationActionType.CLOSE -> "Close"
    }

    private fun pendingIntentForAction(action: NotificationActionType, requestCode: Int): PendingIntent {
        val intentAction = when (action) {
            NotificationActionType.SHUFFLE -> DarkPlayerMediaService.ACTION_NOTIF_SHUFFLE
            NotificationActionType.PREVIOUS -> DarkPlayerMediaService.ACTION_WIDGET_PREV
            NotificationActionType.PLAY_PAUSE -> DarkPlayerMediaService.ACTION_WIDGET_PLAY_PAUSE
            NotificationActionType.NEXT -> DarkPlayerMediaService.ACTION_WIDGET_NEXT
            NotificationActionType.FAVORITE -> DarkPlayerMediaService.ACTION_NOTIF_FAVORITE
            NotificationActionType.VOLUME_BOOST -> DarkPlayerMediaService.ACTION_NOTIF_BOOST
            NotificationActionType.CLOSE -> DarkPlayerMediaService.ACTION_NOTIF_CLOSE
        }
        val intent = Intent(context, DarkPlayerMediaService::class.java).apply {
            this.action = intentAction
        }
        return PendingIntent.getService(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
    }

    private fun formatTimestamp(posMs: Long, durMs: Long, format: NotificationTimeFormat): String? {
        if (format == NotificationTimeFormat.HIDDEN || durMs <= 0L) return null
        return when (format) {
            NotificationTimeFormat.ELAPSED_TOTAL -> "${fmtMs(posMs)} / ${fmtMs(durMs)}"
            NotificationTimeFormat.ELAPSED_REMAINING -> {
                val rem = max(0L, durMs - posMs)
                "${fmtMs(posMs)} / -${fmtMs(rem)}"
            }
            NotificationTimeFormat.HIDDEN -> null
        }
    }

    private fun fmtMs(ms: Long): String {
        val totalSec = TimeUnit.MILLISECONDS.toSeconds(ms)
        val m = totalSec / 60
        val s = totalSec % 60
        return "%d:%02d".format(m, s)
    }

    private fun decodeTinyArt(bytes: ByteArray?): Bitmap? {
        if (bytes == null || bytes.isEmpty()) return null
        return runCatching {
            val bounds = android.graphics.BitmapFactory.Options().apply { inJustDecodeBounds = true }
            android.graphics.BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
            val sample = max(1, max(bounds.outWidth, bounds.outHeight) / 160)
            val opts = android.graphics.BitmapFactory.Options().apply {
                inSampleSize = sample
                inPreferredConfig = Bitmap.Config.RGB_565
            }
            android.graphics.BitmapFactory.decodeByteArray(bytes, 0, bytes.size, opts)
        }.getOrNull()
    }

    private fun createSoftBlurredBg(src: Bitmap): Bitmap {
        // Low-RAM friendly downsample-upsample blur simulation for RemoteViews
        val tiny = Bitmap.createScaledBitmap(src, 14, 14, true)
        val result = Bitmap.createBitmap(160, 80, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(result)
        val paint = Paint(Paint.FILTER_BITMAP_FLAG)
        canvas.drawBitmap(tiny, null, Rect(0, 0, 160, 80), paint)
        canvas.drawColor(Color.parseColor("#8C08080C"))
        tiny.recycle()
        return result
    }

    private fun extractDominantDarkTint(src: Bitmap): Int {
        val pixel = runCatching { src.getPixel(src.width / 2, src.height / 2) }.getOrDefault(Color.DKGRAY)
        return ColorUtils.blendARGB(pixel, Color.BLACK, 0.58f)
    }

    companion object {
        const val NOTIFICATION_ID = 1001
    }
}
