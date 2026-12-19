package com.example.audio

import android.content.Context
import android.media.AudioDeviceCallback
import android.media.AudioDeviceInfo
import android.media.AudioManager
import android.os.Build
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class UsbDacStatus(
    val connected: Boolean = false,
    val deviceName: String = "",
    val maxSampleRateHz: Int = 48000,
    val bitPerfectNote: String = "No USB-C DAC attached • using internal mixer"
)

/**
 * Real Android AudioDeviceCallback monitor detecting external USB audio DACs
 * and reporting supported high-resolution rates with transparent fallback status.
 */
class UsbDacMonitor(context: Context) {
    private val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
    private val _status = MutableStateFlow(scanConnectedDac())
    val status: StateFlow<UsbDacStatus> = _status.asStateFlow()

    private val callback = object : AudioDeviceCallback() {
        override fun onAudioDevicesAdded(addedDevices: Array<out AudioDeviceInfo>?) {
            _status.value = scanConnectedDac()
        }
        override fun onAudioDevicesRemoved(removedDevices: Array<out AudioDeviceInfo>?) {
            _status.value = scanConnectedDac()
        }
    }

    fun start() {
        runCatching { audioManager.registerAudioDeviceCallback(callback, null) }
        _status.value = scanConnectedDac()
    }

    fun stop() {
        runCatching { audioManager.unregisterAudioDeviceCallback(callback) }
    }

    private fun scanConnectedDac(): UsbDacStatus {
        val outputs = runCatching { audioManager.getDevices(AudioManager.GET_DEVICES_OUTPUTS) }.getOrNull()
            ?: return UsbDacStatus()
        val usb = outputs.firstOrNull { dev ->
            dev.type == AudioDeviceInfo.TYPE_USB_DEVICE ||
                dev.type == AudioDeviceInfo.TYPE_USB_HEADSET ||
                (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && dev.type == AudioDeviceInfo.TYPE_USB_ACCESSORY)
        } ?: return UsbDacStatus()

        val maxSr = usb.sampleRates.maxOrNull() ?: 48000
        val name = usb.productName?.toString().orEmpty().ifBlank { "USB Audio DAC" }
        return UsbDacStatus(
            connected = true,
            deviceName = name,
            maxSampleRateHz = maxSr,
            bitPerfectNote = "USB DAC ready: $name (up to ${maxSr / 1000} kHz)"
        )
    }
}
