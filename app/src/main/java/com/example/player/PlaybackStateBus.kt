package com.example.player

import android.content.Context
import com.example.data.model.PlaybackStatus
import com.example.data.model.StationEntity
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class LivePlaybackSnapshot(
    val activeStation: StationEntity? = null,
    val playingClipTitle: String? = null,
    val isPlayingClip: Boolean = false,
    val status: PlaybackStatus = PlaybackStatus.IDLE,
    val icyMetadata: String? = null,
    val bitrateInfo: String = "128 kbps • MP3",
    val errorMessage: String? = null,
    val audioSessionId: Int = 0,
    val sleepTimerRemainingSec: Int? = null,
    val isRecording: Boolean = false,
    val recordingSeconds: Int = 0,
    val recordingStationName: String? = null
)

object PlaybackStateBus {
    private val _snapshot = MutableStateFlow(LivePlaybackSnapshot())
    val snapshot: StateFlow<LivePlaybackSnapshot> = _snapshot.asStateFlow()

    private val _spectrumBars = MutableStateFlow(List(24) { 0.08f })
    val spectrumBars: StateFlow<List<Float>> = _spectrumBars.asStateFlow()

    var onVolumeFadeRequested: ((Float) -> Unit)? = null
    var onPauseRequested: (() -> Unit)? = null

    fun init(context: Context) {
        // Reserved for app-level bus initialization
        context.applicationContext
    }

    fun updateSnapshot(transform: (LivePlaybackSnapshot) -> LivePlaybackSnapshot) {
        _snapshot.value = transform(_snapshot.value)
    }

    fun updateSpectrum(bars: List<Float>) {
        _spectrumBars.value = bars
    }

    fun resetSpectrum() {
        _spectrumBars.value = List(24) { 0.08f }
    }
}
