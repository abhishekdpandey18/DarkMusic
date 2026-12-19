package com.example.audio

import android.app.AlarmManager
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import com.example.DarkPlayerApplication
import com.example.MainActivity
import com.example.R
import java.util.Calendar

/**
 * Fires gentle wake-up music alarm notifications without requiring intrusive exact-alarm permissions.
 */
class MusicAlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val label = intent.getStringExtra(EXTRA_LABEL) ?: "Morning Music"
        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
            putExtra(EXTRA_START_PLAYBACK, true)
        }
        val pi = PendingIntent.getActivity(
            context,
            9021,
            openIntent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
        val notif = NotificationCompat.Builder(context, DarkPlayerApplication.PLAYBACK_CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle(label)
            .setContentText("Tap to begin gentle wake-up playback")
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(pi)
            .build()
        runCatching { nm.notify(9021, notif) }
    }

    companion object {
        const val EXTRA_LABEL = "alarm_label"
        const val EXTRA_START_PLAYBACK = "start_playback_from_alarm"
    }
}

object MusicAlarmScheduler {
    fun scheduleDaily(context: Context, hour: Int, minute: Int, label: String = "Morning Music"): Boolean {
        val am = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return false
        val intent = Intent(context, MusicAlarmReceiver::class.java).apply {
            putExtra(MusicAlarmReceiver.EXTRA_LABEL, label)
        }
        val pi = PendingIntent.getBroadcast(
            context,
            9020,
            intent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        val cal = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, hour.coerceIn(0, 23))
            set(Calendar.MINUTE, minute.coerceIn(0, 59))
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            if (timeInMillis <= System.currentTimeMillis()) add(Calendar.DAY_OF_YEAR, 1)
        }
        return runCatching {
            am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, cal.timeInMillis, pi)
            true
        }.getOrDefault(false)
    }

    fun cancel(context: Context) {
        val am = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val intent = Intent(context, MusicAlarmReceiver::class.java)
        val pi = PendingIntent.getBroadcast(
            context,
            9020,
            intent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_NO_CREATE
        ) ?: return
        runCatching { am.cancel(pi) }
    }
}
