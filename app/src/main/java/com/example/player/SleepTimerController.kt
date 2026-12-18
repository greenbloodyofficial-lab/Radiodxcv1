package com.example.player

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

class SleepTimerController {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var timerJob: Job? = null

    fun start(minutes: Int) {
        cancel()
        if (minutes <= 0) return

        val totalSeconds = minutes * 60
        PlaybackStateBus.onVolumeFadeRequested?.invoke(1.0f)
        PlaybackStateBus.updateSnapshot { it.copy(sleepTimerRemainingSec = totalSeconds) }

        timerJob = scope.launch {
            var remaining = totalSeconds
            while (remaining > 0) {
                delay(1000L)
                remaining--
                PlaybackStateBus.updateSnapshot { it.copy(sleepTimerRemainingSec = remaining) }

                // Gentle 30-second fade-out before pausing
                if (remaining in 1..30) {
                    val vol = (remaining / 30f).coerceIn(0.05f, 1.0f)
                    PlaybackStateBus.onVolumeFadeRequested?.invoke(vol)
                }
            }
            PlaybackStateBus.onPauseRequested?.invoke()
            PlaybackStateBus.onVolumeFadeRequested?.invoke(1.0f)
            PlaybackStateBus.updateSnapshot { it.copy(sleepTimerRemainingSec = null) }
        }
    }

    fun cancel() {
        timerJob?.cancel()
        timerJob = null
        PlaybackStateBus.onVolumeFadeRequested?.invoke(1.0f)
        PlaybackStateBus.updateSnapshot { it.copy(sleepTimerRemainingSec = null) }
    }
}
