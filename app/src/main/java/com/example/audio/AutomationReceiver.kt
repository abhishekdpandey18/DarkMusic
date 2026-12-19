package com.example.audio

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.view.KeyEvent
import com.example.MainActivity

/**
 * Safe internal BroadcastReceiver enabling Tasker / MacroDroid-style automation actions
 * without exposing unrestricted global system controls.
 */
class AutomationReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val keyCode = when (intent.action) {
            ACTION_PLAY_PAUSE -> KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE
            ACTION_NEXT -> KeyEvent.KEYCODE_MEDIA_NEXT
            ACTION_PREV -> KeyEvent.KEYCODE_MEDIA_PREVIOUS
            ACTION_OPEN_WRAPPED -> {
                val launch = Intent(context, MainActivity::class.java).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
                    putExtra(EXTRA_LAUNCH_TARGET, "wrapped")
                }
                context.startActivity(launch)
                return
            }
            else -> return
        }

        val down = Intent(Intent.ACTION_MEDIA_BUTTON).apply {
            setPackage(context.packageName)
            putExtra(Intent.EXTRA_KEY_EVENT, KeyEvent(KeyEvent.ACTION_DOWN, keyCode))
        }
        val up = Intent(Intent.ACTION_MEDIA_BUTTON).apply {
            setPackage(context.packageName)
            putExtra(Intent.EXTRA_KEY_EVENT, KeyEvent(KeyEvent.ACTION_UP, keyCode))
        }
        context.sendBroadcast(down)
        context.sendBroadcast(up)
    }

    companion object {
        const val ACTION_PLAY_PAUSE = "com.aistudio.darkplayer.vxkmtp.AUTOMATION_PLAY_PAUSE"
        const val ACTION_NEXT = "com.aistudio.darkplayer.vxkmtp.AUTOMATION_NEXT"
        const val ACTION_PREV = "com.aistudio.darkplayer.vxkmtp.AUTOMATION_PREV"
        const val ACTION_OPEN_WRAPPED = "com.aistudio.darkplayer.vxkmtp.AUTOMATION_OPEN_WRAPPED"
        const val EXTRA_LAUNCH_TARGET = "extra_launch_target"
    }
}
