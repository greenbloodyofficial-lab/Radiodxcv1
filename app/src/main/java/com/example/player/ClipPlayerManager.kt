package com.example.player

import android.content.Context
import android.net.Uri
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import com.example.data.model.LocalAudioTrackEntity
import com.example.data.model.RecordedClipEntity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.io.File

data class ClipPlaybackState(
    val activeClipId: Int? = null,
    val activeTrackId: Int? = null,
    val isLocalTrack: Boolean = false,
    val title: String? = null,
    val stationName: String? = null,
    val isPlaying: Boolean = false,
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
    val errorMessage: String? = null
)

/**
 * Independent local ExoPlayer for:
 * 1) Live recordings saved in Downloads/Radio
 * 2) Local MP3 / Pirith / Bana audio files picked by the user
 * Playing offline audio pauses live radio cleanly without clearing the active station.
 */
class ClipPlayerManager(private val context: Context) {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var player: ExoPlayer? = null
    private var progressJob: Job? = null
    private var localPlaylist: List<LocalAudioTrackEntity> = emptyList()

    private val _state = MutableStateFlow(ClipPlaybackState())
    val state: StateFlow<ClipPlaybackState> = _state.asStateFlow()

    private fun getOrCreatePlayer(): ExoPlayer {
        player?.let { return it }
        val audioAttributes = AudioAttributes.Builder()
            .setUsage(C.USAGE_MEDIA)
            .setContentType(C.AUDIO_CONTENT_TYPE_MUSIC)
            .build()

        return ExoPlayer.Builder(context)
            .setAudioAttributes(audioAttributes, true)
            .setHandleAudioBecomingNoisy(true)
            .build().also { exo ->
                exo.addListener(object : Player.Listener {
                    override fun onIsPlayingChanged(isPlaying: Boolean) {
                        _state.value = _state.value.copy(
                            isPlaying = isPlaying,
                            durationMs = exo.duration.coerceAtLeast(_state.value.durationMs)
                        )
                        if (isPlaying) startProgressLoop() else stopProgressLoop()
                    }

                    override fun onPlaybackStateChanged(playbackState: Int) {
                        if (playbackState == Player.STATE_READY) {
                            _state.value = _state.value.copy(
                                durationMs = exo.duration.coerceAtLeast(_state.value.durationMs),
                                errorMessage = null
                            )
                        } else if (playbackState == Player.STATE_ENDED) {
                            if (_state.value.isLocalTrack && localPlaylist.size > 1) {
                                playNextLocalTrack()
                            } else {
                                _state.value = _state.value.copy(
                                    isPlaying = false,
                                    positionMs = 0L
                                )
                                exo.seekTo(0L)
                                exo.pause()
                            }
                        }
                    }

                    override fun onPlayerError(error: PlaybackException) {
                        _state.value = _state.value.copy(
                            isPlaying = false,
                            errorMessage = "Unable to play this audio file."
                        )
                    }
                })
                player = exo
            }
    }

    fun playClip(clip: RecordedClipEntity) {
        PlaybackStateBus.onPauseRequested?.invoke()

        val exo = getOrCreatePlayer()
        val uri = if (clip.filePath.startsWith("content://") || clip.filePath.startsWith("file://")) {
            Uri.parse(clip.filePath)
        } else {
            Uri.fromFile(File(clip.filePath))
        }

        _state.value = ClipPlaybackState(
            activeClipId = clip.id,
            activeTrackId = null,
            isLocalTrack = false,
            title = clip.title,
            stationName = clip.stationName,
            isPlaying = false,
            positionMs = 0L,
            durationMs = clip.durationMs.coerceAtLeast(0L)
        )

        exo.setMediaItem(MediaItem.fromUri(uri))
        exo.prepare()
        exo.play()
    }

    fun playLocalTrack(track: LocalAudioTrackEntity, playlist: List<LocalAudioTrackEntity>) {
        PlaybackStateBus.onPauseRequested?.invoke()
        localPlaylist = playlist

        val exo = getOrCreatePlayer()
        val uri = Uri.parse(track.contentUri)

        _state.value = ClipPlaybackState(
            activeClipId = null,
            activeTrackId = track.id,
            isLocalTrack = true,
            title = track.title,
            stationName = track.artist,
            isPlaying = false,
            positionMs = 0L,
            durationMs = track.durationMs.coerceAtLeast(0L)
        )

        exo.setMediaItem(MediaItem.fromUri(uri))
        exo.prepare()
        exo.play()
    }

    fun playNextLocalTrack() {
        val currentId = _state.value.activeTrackId ?: return
        if (localPlaylist.isEmpty()) return
        val idx = localPlaylist.indexOfFirst { it.id == currentId }
        val next = localPlaylist[(idx + 1).mod(localPlaylist.size)]
        playLocalTrack(next, localPlaylist)
    }

    fun playPreviousLocalTrack() {
        val currentId = _state.value.activeTrackId ?: return
        if (localPlaylist.isEmpty()) return
        val idx = localPlaylist.indexOfFirst { it.id == currentId }
        val prev = localPlaylist[(idx - 1).mod(localPlaylist.size)]
        playLocalTrack(prev, localPlaylist)
    }

    fun togglePlayPause() {
        val exo = player ?: return
        if (exo.isPlaying) {
            exo.pause()
        } else {
            PlaybackStateBus.onPauseRequested?.invoke()
            exo.play()
        }
    }

    fun seekTo(positionMs: Long) {
        val exo = player ?: return
        val maxDur = exo.duration.coerceAtLeast(_state.value.durationMs).coerceAtLeast(0L)
        val clamped = positionMs.coerceIn(0L, maxDur)
        exo.seekTo(clamped)
        _state.value = _state.value.copy(positionMs = clamped)
    }

    fun seekBy(deltaMs: Long) {
        val exo = player ?: return
        seekTo(exo.currentPosition + deltaMs)
    }

    fun stopClip() {
        stopProgressLoop()
        player?.pause()
        _state.value = ClipPlaybackState()
    }

    private fun startProgressLoop() {
        progressJob?.cancel()
        progressJob = scope.launch {
            while (isActive) {
                val exo = player
                if (exo != null) {
                    _state.value = _state.value.copy(
                        positionMs = exo.currentPosition.coerceAtLeast(0L),
                        durationMs = exo.duration.coerceAtLeast(_state.value.durationMs)
                    )
                }
                delay(300L)
            }
        }
    }

    private fun stopProgressLoop() {
        progressJob?.cancel()
        progressJob = null
    }
}
