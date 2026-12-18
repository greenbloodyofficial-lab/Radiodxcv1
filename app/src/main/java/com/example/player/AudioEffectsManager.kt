package com.example.player

import android.media.audiofx.BassBoost
import android.media.audiofx.Equalizer
import android.media.audiofx.LoudnessEnhancer
import com.example.data.local.UserAudioPreferences

class AudioEffectsManager {

    private var equalizer: Equalizer? = null
    private var bassBoost: BassBoost? = null
    private var loudnessEnhancer: LoudnessEnhancer? = null
    private var currentSessionId: Int = 0
    private var minEqLevelMb: Short = -1500
    private var maxEqLevelMb: Short = 1500

    fun attachToSession(sessionId: Int, prefs: UserAudioPreferences) {
        if (sessionId == 0) return
        if (sessionId != currentSessionId) {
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
            runCatching {
                bassBoost = BassBoost(0, sessionId)
            }
            runCatching {
                loudnessEnhancer = LoudnessEnhancer(sessionId)
            }
        }
        applyPreferences(prefs)
    }

    fun applyPreferences(prefs: UserAudioPreferences) {
        runCatching {
            equalizer?.let { eq ->
                eq.enabled = prefs.eqEnabled
                val bands = eq.numberOfBands.toInt().coerceAtMost(5)
                for (band in 0 until bands) {
                    val db = prefs.eqBandsDb.getOrElse(band) { 0 }
                    val mb = (db * 100).coerceIn(minEqLevelMb.toInt(), maxEqLevelMb.toInt()).toShort()
                    eq.setBandLevel(band.toShort(), mb)
                }
            }
        }

        runCatching {
            bassBoost?.let { bb ->
                bb.enabled = prefs.eqEnabled && prefs.bassBoostStrength > 0
                if (bb.strengthSupported) {
                    bb.setStrength(prefs.bassBoostStrength.coerceIn(0, 1000).toShort())
                }
            }
        }

        runCatching {
            loudnessEnhancer?.let { le ->
                le.enabled = prefs.eqEnabled && prefs.loudnessGainMb > 0
                le.setTargetGain(prefs.loudnessGainMb.coerceIn(0, 1200))
            }
        }
    }

    fun release() {
        runCatching { equalizer?.release() }
        runCatching { bassBoost?.release() }
        runCatching { loudnessEnhancer?.release() }
        equalizer = null
        bassBoost = null
        loudnessEnhancer = null
        currentSessionId = 0
    }
}
