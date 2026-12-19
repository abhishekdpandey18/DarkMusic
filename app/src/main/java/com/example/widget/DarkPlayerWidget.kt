package com.example.widget

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.action.actionStartActivity
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.action.actionSendBroadcast
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.padding
import androidx.glance.layout.size
import androidx.glance.layout.width
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import com.example.MainActivity
import com.example.R
import com.example.service.DarkPlayerMediaService

object WidgetStateStore {
    private const val PREF_NAME = "dark_player_widget_state"
    private const val KEY_TITLE = "title"
    private const val KEY_ARTIST = "artist"
    private const val KEY_PLAYING = "is_playing"
    private const val KEY_ART_URI = "art_uri"
    private const val KEY_THEME = "theme_name"
    private const val KEY_ALPHA = "alpha"
    private const val KEY_RADIUS = "corner_radius"
    private const val KEY_LAYOUT = "layout_name"
    private const val KEY_ACCENT_HEX = "accent_hex"

    data class WidgetState(
        val title: String,
        val artist: String,
        val isPlaying: Boolean,
        val artUri: String?,
        val themeName: String,
        val alpha: Float,
        val cornerRadiusDp: Float,
        val layoutName: String,
        val accentHex: String
    )

    fun save(
        context: Context,
        title: String,
        artist: String,
        isPlaying: Boolean,
        artUri: String?,
        themeName: String = "DARK",
        alpha: Float = 0.96f,
        cornerRadiusDp: Float = 24f,
        layoutName: String = "WIDE_CARD",
        accentHex: String = ""
    ) {
        context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE).edit()
            .putString(KEY_TITLE, title)
            .putString(KEY_ARTIST, artist)
            .putBoolean(KEY_PLAYING, isPlaying)
            .putString(KEY_ART_URI, artUri)
            .putString(KEY_THEME, themeName)
            .putFloat(KEY_ALPHA, alpha)
            .putFloat(KEY_RADIUS, cornerRadiusDp)
            .putString(KEY_LAYOUT, layoutName)
            .putString(KEY_ACCENT_HEX, accentHex)
            .apply()
    }

    fun load(context: Context): WidgetState {
        val sp = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
        return WidgetState(
            title = sp.getString(KEY_TITLE, "DARK-PLAYER").orEmpty(),
            artist = sp.getString(KEY_ARTIST, "Tap to play local music").orEmpty(),
            isPlaying = sp.getBoolean(KEY_PLAYING, false),
            artUri = sp.getString(KEY_ART_URI, null),
            themeName = sp.getString(KEY_THEME, "DARK").orEmpty(),
            alpha = sp.getFloat(KEY_ALPHA, 0.96f),
            cornerRadiusDp = sp.getFloat(KEY_RADIUS, 24f),
            layoutName = sp.getString(KEY_LAYOUT, "WIDE_CARD").orEmpty(),
            accentHex = sp.getString(KEY_ACCENT_HEX, "").orEmpty()
        )
    }
}

class DarkPlayerWidget : GlanceAppWidget() {
    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val state = WidgetStateStore.load(context)
        provideContent {
            WidgetContent(context, state)
        }
    }

    @Composable
    private fun WidgetContent(context: Context, state: WidgetStateStore.WidgetState) {
        val isLight = state.themeName == "LIGHT"
        val baseBg = when (state.themeName) {
            "AMOLED" -> Color(0xFF000000)
            "LIGHT" -> Color(0xFFFFFFFF)
            else -> Color(0xFF1C1C20)
        }
        val accentColor = runCatching {
            val cleaned = state.accentHex.trim().removePrefix("#")
            if (cleaned.length == 6) Color(android.graphics.Color.parseColor("#$cleaned"))
            else if (cleaned.length == 8) Color(android.graphics.Color.parseColor("#$cleaned"))
            else Color(0xFF2E7DFF)
        }.getOrDefault(Color(0xFF2E7DFF))

        val bgColor = baseBg.copy(alpha = state.alpha.coerceIn(0.2f, 1f))
        val onAccentColor = com.example.ui.theme.ensureReadableOn(accentColor, lightCandidate = Color(0xFFFFFFFF), darkCandidate = Color(0xFF111113))
        val titleColor = com.example.ui.theme.ensureReadableOn(baseBg, preferred = if (isLight) Color(0xFF121318) else Color(0xFFF4F5F8))
        val subtitleColor = com.example.ui.theme.ensureReadableOn(baseBg, preferred = if (isLight) Color(0xFF474C5A) else Color(0xFFB5BBC9))

        val prevIntent = Intent(context, WidgetActionReceiver::class.java).apply {
            action = DarkPlayerMediaService.ACTION_WIDGET_PREV
        }
        val playPauseIntent = Intent(context, WidgetActionReceiver::class.java).apply {
            action = DarkPlayerMediaService.ACTION_WIDGET_PLAY_PAUSE
        }
        val nextIntent = Intent(context, WidgetActionReceiver::class.java).apply {
            action = DarkPlayerMediaService.ACTION_WIDGET_NEXT
        }

        Box(
            modifier = GlanceModifier
                .fillMaxSize()
                .background(bgColor)
                .cornerRadius(state.cornerRadiusDp.dp)
                .padding(horizontal = 14.dp, vertical = 10.dp)
                .clickable(actionStartActivity<MainActivity>()),
            contentAlignment = Alignment.CenterStart
        ) {
            when (state.layoutName) {
                "CLASSIC_STACK" -> Column(
                    modifier = GlanceModifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = state.title,
                        maxLines = 1,
                        style = TextStyle(color = ColorProvider(titleColor), fontSize = 14.sp, fontWeight = FontWeight.Bold)
                    )
                    Text(
                        text = state.artist,
                        maxLines = 1,
                        style = TextStyle(color = ColorProvider(subtitleColor), fontSize = 11.sp)
                    )
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = GlanceModifier.padding(top = 6.dp)) {
                        Text(
                            text = "⏮",
                            modifier = GlanceModifier.padding(horizontal = 10.dp, vertical = 4.dp).clickable(actionSendBroadcast(prevIntent)),
                            style = TextStyle(color = ColorProvider(titleColor), fontSize = 16.sp)
                        )
                        Box(
                            modifier = GlanceModifier.size(36.dp).background(accentColor).cornerRadius(18.dp).clickable(actionSendBroadcast(playPauseIntent)),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = if (state.isPlaying) "⏸" else "▶",
                                style = TextStyle(color = ColorProvider(onAccentColor), fontSize = 14.sp, fontWeight = FontWeight.Bold)
                            )
                        }
                        Text(
                            text = "⏭",
                            modifier = GlanceModifier.padding(horizontal = 10.dp, vertical = 4.dp).clickable(actionSendBroadcast(nextIntent)),
                            style = TextStyle(color = ColorProvider(titleColor), fontSize = 16.sp)
                        )
                    }
                }
                else -> Row(
                    modifier = GlanceModifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val artSize = if (state.layoutName == "COMPACT_ROW") 40.dp else 48.dp
                    Image(
                        provider = ImageProvider(R.drawable.img_default_album_art),
                        contentDescription = "Album art",
                        modifier = GlanceModifier
                            .size(artSize)
                            .cornerRadius((state.cornerRadiusDp * 0.5f).coerceIn(4f, 18f).dp)
                    )
                    Spacer(modifier = GlanceModifier.width(12.dp))
                    Column(modifier = GlanceModifier.defaultWeight()) {
                        Text(
                            text = state.title,
                            maxLines = 1,
                            style = TextStyle(
                                color = ColorProvider(titleColor),
                                fontSize = if (state.layoutName == "COMPACT_ROW") 13.sp else 14.sp,
                                fontWeight = FontWeight.Bold
                            )
                        )
                        Text(
                            text = state.artist,
                            maxLines = 1,
                            style = TextStyle(
                                color = ColorProvider(subtitleColor),
                                fontSize = 12.sp
                            )
                        )
                    }
                    Spacer(modifier = GlanceModifier.width(8.dp))
                    if (state.layoutName != "COMPACT_ROW") {
                        Text(
                            text = "⏮",
                            modifier = GlanceModifier
                                .padding(horizontal = 6.dp, vertical = 6.dp)
                                .clickable(actionSendBroadcast(prevIntent)),
                            style = TextStyle(color = ColorProvider(titleColor), fontSize = 16.sp)
                        )
                    }
                    Box(
                        modifier = GlanceModifier
                            .size(38.dp)
                            .background(accentColor)
                            .cornerRadius(19.dp)
                            .clickable(actionSendBroadcast(playPauseIntent)),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = if (state.isPlaying) "⏸" else "▶",
                            style = TextStyle(
                                color = ColorProvider(onAccentColor),
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold
                            )
                        )
                    }
                    Text(
                        text = "⏭",
                        modifier = GlanceModifier
                            .padding(horizontal = 6.dp, vertical = 6.dp)
                            .clickable(actionSendBroadcast(nextIntent)),
                        style = TextStyle(color = ColorProvider(titleColor), fontSize = 16.sp)
                    )
                }
            }
        }
    }
}

class DarkPlayerWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = DarkPlayerWidget()
}

class WidgetActionReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val serviceIntent = Intent(context, DarkPlayerMediaService::class.java).apply {
            action = intent.action
        }
        runCatching {
            ContextCompat.startForegroundService(context, serviceIntent)
        }
    }
}
