package com.example.domain.model

import android.app.ActivityManager
import android.content.Context
import android.provider.Settings
import androidx.compose.runtime.Immutable

@Immutable
sealed interface OnboardingState {
    data object Loading : OnboardingState
    data object ShowOnboarding : OnboardingState
    data object Completed : OnboardingState
}

@Immutable
enum class DeviceRamTier(
    val label: String,
    val subtitle: String,
    val coilMemoryPercent: Double,
    val coilDiskCacheMb: Long,
    val waveformLruMax: Int,
    val paletteLruMax: Int,
    val largeArtRgb565: Boolean,
    val allowRealTimeBlur: Boolean,
    val allowAmbientAnimations: Boolean,
    val vizIntervalSamples: Int,
    val positionPollMs: Long,
    val defaultLightweight: Boolean
) {
    LOW_2_3_GB(
        label = "2–3 GB RAM",
        subtitle = "Lightweight mode · RGB_565 · crisp gradients · minimal RAM",
        coilMemoryPercent = 0.10,
        coilDiskCacheMb = 24L,
        waveformLruMax = 12,
        paletteLruMax = 16,
        largeArtRgb565 = true,
        allowRealTimeBlur = false,
        allowAmbientAnimations = false,
        vizIntervalSamples = 3072,
        positionPollMs = 450L,
        defaultLightweight = true
    ),
    MID_4_6_GB(
        label = "4–6 GB RAM",
        subtitle = "Balanced · smooth 60/90Hz springs · smart caching",
        coilMemoryPercent = 0.15,
        coilDiskCacheMb = 40L,
        waveformLruMax = 24,
        paletteLruMax = 32,
        largeArtRgb565 = false,
        allowRealTimeBlur = false,
        allowAmbientAnimations = true,
        vizIntervalSamples = 2048,
        positionPollMs = 280L,
        defaultLightweight = false
    ),
    HIGH_8_PLUS_GB(
        label = "8+ GB RAM",
        subtitle = "Full 120Hz · dynamic blur · largest LRU caches",
        coilMemoryPercent = 0.22,
        coilDiskCacheMb = 64L,
        waveformLruMax = 48,
        paletteLruMax = 64,
        largeArtRgb565 = false,
        allowRealTimeBlur = true,
        allowAmbientAnimations = true,
        vizIntervalSamples = 1024,
        positionPollMs = 160L,
        defaultLightweight = false
    )
}

@Immutable
data class HardwareRamInfo(
    val totalRamGb: Float,
    val recommendedTier: DeviceRamTier,
    val isLowRamDevice: Boolean,
    val reducedSystemMotion: Boolean
)

fun detectHardwareRamInfo(context: Context): HardwareRamInfo {
    val am = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
    val memInfo = ActivityManager.MemoryInfo()
    am?.getMemoryInfo(memInfo)
    val totalGb = if (memInfo.totalMem > 0L) memInfo.totalMem / (1024f * 1024f * 1024f) else 4f
    val isLow = am?.isLowRamDevice == true
    val animScale = runCatching {
        Settings.Global.getFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f)
    }.getOrDefault(1f)
    val tier = when {
        isLow || totalGb <= 3.6f -> DeviceRamTier.LOW_2_3_GB
        totalGb <= 6.8f -> DeviceRamTier.MID_4_6_GB
        else -> DeviceRamTier.HIGH_8_PLUS_GB
    }
    return HardwareRamInfo(
        totalRamGb = totalGb,
        recommendedTier = tier,
        isLowRamDevice = isLow,
        reducedSystemMotion = animScale == 0f
    )
}

@Immutable
data class DspTelemetry(
    val processedBuffers: Long = 0L,
    val peakFrameMicros: Long = 0L,
    val slowFrameCount: Long = 0L,
    val activeFilterCount: Int = 0,
    val sampleRateHz: Int = 0,
    val bufferMs: Int = 500,
    val bufferUnderrunCount: Long = 0L,
    val autoHeadroomDb: Float = 0f,
    val limiterGainReductionDb: Float = 0f,
    val limiterOverloadCount: Long = 0L,
    val internalPrecisionLabel: String = "64-bit Float",
    val outputEncodingLabel: String = "PCM 16-bit",
    val pureDirectActive: Boolean = false,
    val nanGuardCount: Long = 0L,
    val activeNodesSummary: String = "Flat"
)

@Immutable
data class DiagnosticsSnapshot(
    val usedHeapMb: Float = 0f,
    val maxHeapMb: Float = 0f,
    val coilMemMb: Float = 0f,
    val coilMemMaxMb: Float = 0f,
    val waveformCount: Int = 0,
    val waveformMax: Int = 24,
    val paletteCount: Int = 0,
    val paletteMax: Int = 32,
    val cachedTrackCount: Int = 0,
    val dspTelemetry: DspTelemetry = DspTelemetry(),
    val currentCodec: String = "—",
    val bitDepth: Int = 16,
    val outputDevice: String = "Phone Speaker"
)
