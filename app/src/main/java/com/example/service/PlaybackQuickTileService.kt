package com.example.service

import android.content.Intent
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import android.view.KeyEvent
import com.example.MainActivity

/**
 * Quick Settings tile providing instant one-tap access to toggle playback
 * or open DARK-PLAYER without leaving the notification shade.
 */
class PlaybackQuickTileService : TileService() {

    override fun onStartListening() {
        super.onStartListening()
        qsTile?.apply {
            state = Tile.STATE_INACTIVE
            label = "DARK-PLAYER"
            updateTile()
        }
    }

    override fun onClick() {
        super.onClick()
        // Dispatch a standard media play/pause key event if a session is active,
        // otherwise open the player cleanly.
        val dispatched = runCatching {
            val down = Intent(Intent.ACTION_MEDIA_BUTTON).apply {
                setPackage(packageName)
                putExtra(Intent.EXTRA_KEY_EVENT, KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE))
            }
            val up = Intent(Intent.ACTION_MEDIA_BUTTON).apply {
                setPackage(packageName)
                putExtra(Intent.EXTRA_KEY_EVENT, KeyEvent(KeyEvent.ACTION_UP, KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE))
            }
            sendBroadcast(down)
            sendBroadcast(up)
        }.isSuccess

        if (!dispatched) {
            val openIntent = Intent(this, MainActivity::class.java).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
            }
            startActivityAndCollapse(openIntent)
        } else {
            qsTile?.apply {
                state = if (state == Tile.STATE_ACTIVE) Tile.STATE_INACTIVE else Tile.STATE_ACTIVE
                updateTile()
            }
        }
    }
}
