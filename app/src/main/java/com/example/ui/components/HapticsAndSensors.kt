package com.example.ui.components

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import kotlinx.coroutines.flow.StateFlow

data class TiltOffset(val pitchDeg: Float = 0f, val rollDeg: Float = 0f)

/**
 * Subtle gyroscope/gravity-driven 3D tilt for the Now Playing album card.
 * Clamped to ±7 degrees so artwork stays legible and calm.
 */
@Composable
fun rememberGyroParallaxTilt(enabled: Boolean): State<TiltOffset> {
    val context = LocalContext.current
    val state = remember { mutableStateOf(TiltOffset()) }
    DisposableEffect(enabled, context) {
        if (!enabled) {
            state.value = TiltOffset()
            return@DisposableEffect onDispose {}
        }
        val sm = context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
        val sensor = sm?.getDefaultSensor(Sensor.TYPE_GRAVITY)
            ?: sm?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
        if (sm == null || sensor == null) {
            return@DisposableEffect onDispose {}
        }
        val listener = object : SensorEventListener {
            private var smoothX = 0f
            private var smoothY = 0f
            override fun onSensorChanged(event: SensorEvent) {
                smoothX = smoothX * 0.85f + event.values[0] * 0.15f
                smoothY = smoothY * 0.85f + (event.values[1] - 5f) * 0.15f
                state.value = TiltOffset(
                    pitchDeg = (-smoothY * 1.1f).coerceIn(-7f, 7f),
                    rollDeg = (smoothX * 1.1f).coerceIn(-7f, 7f)
                )
            }
            override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
        }
        sm.registerListener(listener, sensor, SensorManager.SENSOR_DELAY_UI)
        onDispose { sm.unregisterListener(listener) }
    }
    return state
}

/**
 * Proximity-sensor pocket guard that blocks accidental skips or scrubs
 * when the phone is covered inside a pocket or bag.
 */
@Composable
fun rememberPocketGuardBlocked(enabled: Boolean): State<Boolean> {
    val context = LocalContext.current
    val blocked = remember { mutableStateOf(false) }
    DisposableEffect(enabled, context) {
        if (!enabled) {
            blocked.value = false
            return@DisposableEffect onDispose {}
        }
        val sm = context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
        val prox = sm?.getDefaultSensor(Sensor.TYPE_PROXIMITY)
        if (sm == null || prox == null) {
            blocked.value = false
            return@DisposableEffect onDispose {}
        }
        val maxRange = prox.maximumRange.coerceAtLeast(1f)
        val listener = object : SensorEventListener {
            override fun onSensorChanged(event: SensorEvent) {
                val dist = event.values.firstOrNull() ?: maxRange
                blocked.value = dist < minOf(4f, maxRange * 0.7f)
            }
            override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
        }
        sm.registerListener(listener, prox, SensorManager.SENSOR_DELAY_NORMAL)
        onDispose {
            sm.unregisterListener(listener)
            blocked.value = false
        }
    }
    return blocked
}

/**
 * Triggers ultra-light micro-haptic pulses synced to sub-80 Hz bass peaks.
 */
@Composable
fun BeatPulseHapticEffect(beatPulseSeq: StateFlow<Long>, enabled: Boolean) {
    val haptic = LocalHapticFeedback.current
    LaunchedEffect(beatPulseSeq, enabled) {
        if (!enabled) return@LaunchedEffect
        var lastSeq = beatPulseSeq.value
        beatPulseSeq.collect { seq ->
            if (seq != lastSeq) {
                lastSeq = seq
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            }
        }
    }
}
