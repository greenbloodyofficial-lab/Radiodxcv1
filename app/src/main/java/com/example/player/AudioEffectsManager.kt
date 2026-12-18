package com.example.player

import android.media.audiofx.BassBoost
import android.media.audiofx.Equalizer
import android.media.audiofx.LoudnessEnhancer
import android.media.audiofx.Virtualizer
import com.example.data.local.UserAudioPreferences

class AudioEffectsManager {

    private var equalizer: Equalizer? = null
    private var bassBoost: BassBoost? = null
    private var virtualizer: Virtualizer? = null
    private var loudnessEnhancer: LoudnessEnhancer? = null
    private var currentSessionId: Int = 0
    private var minEqLevelMb: Short = -1500
    private var maxEqLevelMb: Short = 1500
    private var lastAppliedPrefs: UserAudioPreferences? = null

    @Synchronized
    fun attachToSession(sessionId: Int, prefs: UserAudioPreferences) {
        if (sessionId <= 0) return

        val sessionChanged = sessionId != currentSessionId
        if (sessionChanged) {
            release()
            currentSessionId = sessionId
            runCatching {
                equalizer = Equalizer(0, sessionId).apply {
                    val range = bandLevelRange
                    if (range.size == 2) {
                        minEqLevelMb = range[0]
                        maxEqLevelMb = range[1]
                    }
                }
            }
            runCatching { bassBoost = BassBoost(0, sessionId) }
            runCatching { virtualizer = Virtualizer(0, sessionId) }
            runCatching { loudnessEnhancer = LoudnessEnhancer(sessionId) }
        }

        if (sessionChanged || lastAppliedPrefs != prefs) {
            applyPreferences(prefs)
            lastAppliedPrefs = prefs
        }
    }

    @Synchronized
    fun applyPreferences(prefs: UserAudioPreferences) {
        runCatching {
            equalizer?.let { eq ->
                if (eq.enabled != prefs.eqEnabled) {
                    eq.enabled = prefs.eqEnabled
                }
                if (prefs.eqEnabled) {
                    val bands = eq.numberOfBands.toInt().coerceAtMost(5)
                    for (band in 0 until bands) {
                        val db = prefs.eqBandsDb.getOrElse(band) { 0 }
                        val mb = (db * 100).coerceIn(minEqLevelMb.toInt(), maxEqLevelMb.toInt()).toShort()
                        eq.setBandLevel(band.toShort(), mb)
                    }
                }
            }
        }

        runCatching {
            bassBoost?.let { bb ->
                val shouldEnable = prefs.eqEnabled && prefs.bassBoostStrength > 0
                if (bb.enabled != shouldEnable) {
                    bb.enabled = shouldEnable
                }
                if (shouldEnable && bb.strengthSupported) {
                    bb.setStrength(prefs.bassBoostStrength.coerceIn(0, 1000).toShort())
                }
            }
        }

        runCatching {
            virtualizer?.let { virt ->
                val shouldEnable = prefs.eqEnabled && prefs.virtualizerStrength > 0
                if (virt.enabled != shouldEnable) {
                    virt.enabled = shouldEnable
                }
                if (shouldEnable && virt.strengthSupported) {
                    virt.setStrength(prefs.virtualizerStrength.coerceIn(0, 1000).toShort())
                }
            }
        }

        runCatching {
            loudnessEnhancer?.let { le ->
                val shouldEnable = prefs.eqEnabled && prefs.loudnessGainMb > 0
                if (le.enabled != shouldEnable) {
                    le.enabled = shouldEnable
                }
                if (shouldEnable) {
                    le.setTargetGain(prefs.loudnessGainMb.coerceIn(0, 1200))
                }
            }
        }
    }

    @Synchronized
    fun release() {
        runCatching { equalizer?.release() }
        runCatching { bassBoost?.release() }
        runCatching { virtualizer?.release() }
        runCatching { loudnessEnhancer?.release() }
        equalizer = null
        bassBoost = null
        virtualizer = null
        loudnessEnhancer = null
        currentSessionId = 0
        lastAppliedPrefs = null
    }
}
