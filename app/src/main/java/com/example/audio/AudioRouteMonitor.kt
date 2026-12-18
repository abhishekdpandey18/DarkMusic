package com.example.audio

import android.content.Context
import android.media.AudioDeviceCallback
import android.media.AudioDeviceInfo
import android.media.AudioManager
import android.os.Handler
import android.os.Looper
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class OutputRoute(
    val name: String = "Phone Speaker",
    val type: String = "SPEAKER" // BLUETOOTH, WIRED, USB, AUTO, SPEAKER
)

class AudioRouteMonitor(context: Context) {
    private val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
    private val _currentRoute = MutableStateFlow(resolveActiveRoute())
    val currentRoute: StateFlow<OutputRoute> = _currentRoute.asStateFlow()

    private val callback = object : AudioDeviceCallback() {
        override fun onAudioDevicesAdded(addedDevices: Array<out AudioDeviceInfo>?) {
            _currentRoute.value = resolveActiveRoute()
        }

        override fun onAudioDevicesRemoved(removedDevices: Array<out AudioDeviceInfo>?) {
            _currentRoute.value = resolveActiveRoute()
        }
    }

    fun start() {
        runCatching {
            audioManager.registerAudioDeviceCallback(callback, Handler(Looper.getMainLooper()))
            _currentRoute.value = resolveActiveRoute()
        }
    }

    fun stop() {
        runCatching { audioManager.unregisterAudioDeviceCallback(callback) }
    }

    fun resolveActiveRoute(): OutputRoute {
        val outputs = runCatching { audioManager.getDevices(AudioManager.GET_DEVICES_OUTPUTS) }.getOrNull()
            ?: return OutputRoute()

        outputs.firstOrNull {
            it.type == AudioDeviceInfo.TYPE_BLUETOOTH_A2DP ||
                it.type == AudioDeviceInfo.TYPE_BLE_HEADSET ||
                it.type == AudioDeviceInfo.TYPE_BLE_SPEAKER
        }?.let { dev ->
            return OutputRoute(
                name = dev.productName?.toString()?.takeIf { it.isNotBlank() } ?: "Bluetooth Audio",
                type = "BLUETOOTH"
            )
        }

        outputs.firstOrNull {
            it.type == AudioDeviceInfo.TYPE_WIRED_HEADPHONES ||
                it.type == AudioDeviceInfo.TYPE_WIRED_HEADSET
        }?.let {
            return OutputRoute(name = "Wired Headset", type = "WIRED")
        }

        outputs.firstOrNull {
            it.type == AudioDeviceInfo.TYPE_USB_HEADSET ||
                it.type == AudioDeviceInfo.TYPE_USB_DEVICE
        }?.let { dev ->
            return OutputRoute(
                name = dev.productName?.toString()?.takeIf { it.isNotBlank() } ?: "USB DAC",
                type = "USB"
            )
        }

        return OutputRoute(name = "Phone Speaker", type = "SPEAKER")
    }
}
