package com.example.audio

import android.media.audiofx.DynamicsProcessing
import android.media.audiofx.LoudnessEnhancer
import android.os.Build
import com.example.domain.model.VolumeBoostStatus
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlin.math.log10
import kotlin.math.roundToInt

/**
 * Distortion-free Volume Booster engine supporting 100%–500% gain using Android's
 * [LoudnessEnhancer] paired with an API 28+ [DynamicsProcessing] soft-knee compressor
 * and brickwall limiter. Never attaches legacy Equalizer, BassBoost, or Virtualizer
 * effects so it remains safe alongside the custom 64-bit DSP AudioProcessor pipeline.
 */
class VolumeBoosterEngine {

    private val _status = MutableStateFlow(VolumeBoostStatus())
    val status: StateFlow<VolumeBoostStatus> = _status.asStateFlow()

    private var loudnessEnhancer: LoudnessEnhancer? = null
    private var dynamicsProcessing: DynamicsProcessing? = null
    private var attachedSessionId: Int = INVALID_SESSION

    @Synchronized
    fun apply(
        playerSessionId: Int,
        enabled: Boolean,
        boostPercent: Int,
        globalMode: Boolean,
        softKneeLimiter: Boolean,
        pureDirectBypass: Boolean
    ) {
        val clampedPercent = boostPercent.coerceIn(MIN_PERCENT, MAX_PERCENT)
        val shouldBypassForPureDirect = pureDirectBypass && !globalMode

        if (!enabled || clampedPercent <= MIN_PERCENT || shouldBypassForPureDirect) {
            setEffectsEnabled(false)
            val note = if (shouldBypassForPureDirect && enabled) {
                "Paused while Pure Direct Bypass is active"
            } else null
            _status.value = VolumeBoostStatus(
                active = false,
                appliedGainDb = 0f,
                boostPercent = clampedPercent,
                globalModeActive = false,
                limiterEngineLabel = if (shouldBypassForPureDirect) "Pure Direct Bypass" else "Standby",
                sessionLabel = if (globalMode) "Global (Standby)" else "Player Session",
                fallbackNote = note
            )
            return
        }

        val linearGain = clampedPercent / 100.0
        val targetGainDb = (20.0 * log10(linearGain)).toFloat().coerceIn(0f, MAX_GAIN_DB)
        val targetGainMb = (targetGainDb * 100f).roundToInt()

        var fallbackNote: String? = null
        var usingGlobalSession = false
        val desiredSession = when {
            globalMode -> GLOBAL_SESSION_ID
            playerSessionId > 0 -> playerSessionId
            else -> INVALID_SESSION
        }

        if (desiredSession == INVALID_SESSION) {
            _status.value = VolumeBoostStatus(
                active = false,
                appliedGainDb = targetGainDb,
                boostPercent = clampedPercent,
                globalModeActive = false,
                limiterEngineLabel = "Waiting for playback",
                sessionLabel = "No active audio session",
                fallbackNote = "Start a track or enable Global Mode to engage boost"
            )
            return
        }

        var attachOk = ensureEffectsAttached(desiredSession)
        if (attachOk && desiredSession == GLOBAL_SESSION_ID) {
            usingGlobalSession = true
        } else if (!attachOk && globalMode && playerSessionId > 0) {
            // OEM blocked global session 0; fall back transparently to player session
            fallbackNote = "Global session 0 restricted on this device; boosting player session instead"
            attachOk = ensureEffectsAttached(playerSessionId)
            usingGlobalSession = false
        } else if (!attachOk) {
            fallbackNote = "Hardware audio effect unavailable on this output route"
        }

        var gainApplied = false
        loudnessEnhancer?.let { enhancer ->
            runCatching {
                enhancer.setTargetGain(targetGainMb)
                enhancer.enabled = true
                gainApplied = true
            }.onFailure {
                fallbackNote = fallbackNote ?: "LoudnessEnhancer rejected gain update"
            }
        }

        var limiterLabel = "Gain Only"
        if (softKneeLimiter) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                val dp = dynamicsProcessing
                if (dp != null) {
                    val configured = configureSoftKneeLimiter(dp, clampedPercent)
                    limiterLabel = if (configured) {
                        "3-Band Soft-Knee + Limiter"
                    } else {
                        "Limiter Fallback"
                    }
                } else {
                    limiterLabel = "Software Headroom"
                    fallbackNote = fallbackNote ?: "DynamicsProcessing unavailable on this device"
                }
            } else {
                limiterLabel = "Software Headroom (API < 28)"
                fallbackNote = fallbackNote ?: "Soft-knee limiter requires Android 9+"
            }
        } else {
            runCatching { dynamicsProcessing?.enabled = false }
            limiterLabel = "Limiter Off (Manual)"
        }

        _status.value = VolumeBoostStatus(
            active = attachOk && gainApplied,
            appliedGainDb = if (gainApplied) targetGainDb else 0f,
            boostPercent = clampedPercent,
            globalModeActive = usingGlobalSession && gainApplied,
            limiterEngineLabel = limiterLabel,
            sessionLabel = if (usingGlobalSession) "Global System Audio (Session 0)" else "Player Session #$attachedSessionId",
            fallbackNote = fallbackNote
        )
    }

    @Synchronized
    private fun ensureEffectsAttached(sessionId: Int): Boolean {
        if (attachedSessionId == sessionId && loudnessEnhancer != null) {
            return true
        }
        releaseEffectsInternal()
        var enhancerOk = false
        runCatching {
            loudnessEnhancer = LoudnessEnhancer(sessionId)
            enhancerOk = true
        }.onFailure {
            loudnessEnhancer = null
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P && enhancerOk) {
            runCatching {
                val config = buildDynamicsConfig()
                dynamicsProcessing = DynamicsProcessing(0, sessionId, config)
            }.onFailure {
                dynamicsProcessing = null
            }
        }
        attachedSessionId = if (enhancerOk) sessionId else INVALID_SESSION
        return enhancerOk
    }

    private fun buildDynamicsConfig(): DynamicsProcessing.Config {
        return DynamicsProcessing.Config.Builder(
            DynamicsProcessing.VARIANT_FAVOR_FREQUENCY_RESOLUTION,
            /* channelCount = */ 2,
            /* preEqInUse = */ false,
            /* preEqBandCount = */ 0,
            /* mbcInUse = */ true,
            /* mbcBandCount = */ 3,
            /* postEqInUse = */ false,
            /* postEqBandCount = */ 0,
            /* limiterInUse = */ true
        ).build()
    }

    private fun configureSoftKneeLimiter(dp: DynamicsProcessing, boostPercent: Int): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.P) return false
        return runCatching {
            val intensity = ((boostPercent - 100f) / 400f).coerceIn(0f, 1f)
            val thresholdBase = -5.5f - (intensity * 8.0f) // -5.5 dB -> -13.5 dB
            val ratioBase = 2.0f + (intensity * 2.2f)       // 2.0:1 -> 4.2:1

            val cutoffs = floatArrayOf(180f, 3_200f, 20_000f)
            val attackMs = floatArrayOf(6f, 4f, 2.5f)
            val releaseMs = floatArrayOf(110f, 80f, 55f)
            val bandOffsets = floatArrayOf(-1.0f, 0.0f, -0.5f)

            for (ch in 0 until 2) {
                for (b in 0 until 3) {
                    val band = DynamicsProcessing.MbcBand(
                        /* enabled = */ true,
                        /* cutoffFrequency = */ cutoffs[b],
                        /* attackTime = */ attackMs[b],
                        /* releaseTime = */ releaseMs[b],
                        /* ratio = */ ratioBase,
                        /* threshold = */ thresholdBase + bandOffsets[b],
                        /* kneeWidth = */ 6.0f,
                        /* noiseGateThreshold = */ -72.0f,
                        /* expanderRatio = */ 1.0f,
                        /* preGain = */ 0.0f,
                        /* postGain = */ 0.0f
                    )
                    dp.setMbcBandByChannelIndex(ch, b, band)
                }
                val limiter = DynamicsProcessing.Limiter(
                    /* inUse = */ true,
                    /* enabled = */ true,
                    /* linkGroup = */ 0,
                    /* attackTime = */ 1.0f,
                    /* releaseTime = */ 65.0f,
                    /* ratio = */ 12.0f,
                    /* threshold = */ -1.0f,
                    /* postGain = */ 0.0f
                )
                dp.setLimiterByChannelIndex(ch, limiter)
            }
            dp.enabled = true
            true
        }.getOrDefault(false)
    }

    private fun setEffectsEnabled(enabled: Boolean) {
        runCatching { loudnessEnhancer?.enabled = enabled }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            runCatching { dynamicsProcessing?.enabled = enabled }
        }
    }

    @Synchronized
    fun release() {
        releaseEffectsInternal()
        _status.value = VolumeBoostStatus()
    }

    private fun releaseEffectsInternal() {
        runCatching { loudnessEnhancer?.release() }
        loudnessEnhancer = null
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            runCatching { dynamicsProcessing?.release() }
        }
        dynamicsProcessing = null
        attachedSessionId = INVALID_SESSION
    }

    companion object {
        const val MIN_PERCENT = 100
        const val MAX_PERCENT = 500
        private const val MAX_GAIN_DB = 14.0f
        private const val GLOBAL_SESSION_ID = 0
        private const val INVALID_SESSION = -1
    }
}
