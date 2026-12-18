package com.example.player

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.annotation.OptIn
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.DefaultRenderersFactory
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.audio.AudioSink
import androidx.media3.exoplayer.audio.DefaultAudioSink
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaSessionService
import com.example.HelaWaveApp
import com.example.MainActivity
import com.example.data.local.UserAudioPreferences
import com.example.data.model.PlaybackStatus
import com.example.data.model.StationEntity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.io.File

@OptIn(UnstableApi::class)
class RadioPlaybackService : MediaSessionService() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private lateinit var player: ExoPlayer
    private var mediaSession: MediaSession? = null
    private lateinit var visualizerProcessor: PcmVisualizerAudioProcessor

    private var currentStation: StationEntity? = null
    private var triedFallback = false
    private var latestPrefs = UserAudioPreferences()

    override fun onCreate() {
        super.onCreate()
        val app = application as HelaWaveApp
        visualizerProcessor = PcmVisualizerAudioProcessor()

        val renderersFactory = object : DefaultRenderersFactory(this) {
            override fun buildAudioSink(
                context: Context,
                enableFloatOutput: Boolean,
                enableAudioTrackPlaybackParams: Boolean
            ): AudioSink {
                return DefaultAudioSink.Builder(context)
                    .setEnableFloatOutput(enableFloatOutput)
                    .setEnableAudioTrackPlaybackParams(enableAudioTrackPlaybackParams)
                    .setAudioProcessors(arrayOf(visualizerProcessor))
                    .build()
            }
        }

        val audioAttributes = AudioAttributes.Builder()
            .setUsage(C.USAGE_MEDIA)
            .setContentType(C.AUDIO_CONTENT_TYPE_MUSIC)
            .build()

        player = ExoPlayer.Builder(this, renderersFactory)
            .setAudioAttributes(audioAttributes, true)
            .setHandleAudioBecomingNoisy(true)
            .setWakeMode(C.WAKE_MODE_NETWORK)
            .build()

        val launchIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val sessionActivityPi = PendingIntent.getActivity(
            this,
            0,
            launchIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        mediaSession = MediaSession.Builder(this, player)
            .setSessionActivity(sessionActivityPi)
            .build()

        PlaybackStateBus.onVolumeFadeRequested = { volume ->
            player.volume = volume.coerceIn(0f, 1f)
        }
        PlaybackStateBus.onPauseRequested = {
            player.pause()
        }

        player.addListener(object : Player.Listener {
            override fun onPlaybackStateChanged(playbackState: Int) {
                syncPlaybackSnapshot()
            }

            override fun onIsPlayingChanged(isPlaying: Boolean) {
                syncPlaybackSnapshot()
                if (isPlaying) {
                    app.audioEffectsManager.attachToSession(player.audioSessionId, latestPrefs)
                } else {
                    PlaybackStateBus.resetSpectrum()
                }
            }

            override fun onAudioSessionIdChanged(audioSessionId: Int) {
                PlaybackStateBus.updateSnapshot { it.copy(audioSessionId = audioSessionId) }
                app.audioEffectsManager.attachToSession(audioSessionId, latestPrefs)
            }

            override fun onMediaMetadataChanged(mediaMetadata: MediaMetadata) {
                val icyTitle = listOfNotNull(
                    mediaMetadata.title?.toString()?.takeIf { it.isNotBlank() },
                    mediaMetadata.artist?.toString()?.takeIf { it.isNotBlank() }
                ).joinToString(" • ").takeIf { it.isNotBlank() }

                val stationTitle = currentStation?.nameSinhala
                if (icyTitle != null && icyTitle != stationTitle) {
                    PlaybackStateBus.updateSnapshot { it.copy(icyMetadata = icyTitle) }
                }
            }

            override fun onPlayerError(error: PlaybackException) {
                val station = currentStation
                val fallback = station?.fallbackUrl
                if (station != null && !triedFallback && !fallback.isNullOrBlank() && fallback != station.streamUrl) {
                    triedFallback = true
                    prepareAndPlayUrl(
                        url = fallback,
                        title = station.nameSinhala,
                        subtitle = station.subtitleSinhala
                    )
                } else {
                    PlaybackStateBus.resetSpectrum()
                    PlaybackStateBus.updateSnapshot {
                        it.copy(
                            status = PlaybackStatus.ERROR,
                            errorMessage = "නාලිකාවට සම්බන්ධ වීමට නොහැකි විය. අන්තර්ජාල සම්බන්ධතාව පරීක්ෂා කරන්න."
                        )
                    }
                }
            }
        })

        serviceScope.launch {
            app.preferencesRepository.preferencesFlow.collect { prefs ->
                latestPrefs = prefs
                if (player.audioSessionId != 0) {
                    app.audioEffectsManager.attachToSession(player.audioSessionId, prefs)
                }
            }
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val result = super.onStartCommand(intent, flags, startId)
        val action = intent?.action ?: return result
        val app = application as HelaWaveApp

        when (action) {
            ACTION_PLAY_STATION -> {
                val stationId = intent.getStringExtra(EXTRA_STATION_ID) ?: return result
                serviceScope.launch {
                    app.radioRepository.ensureSeeded()
                    val station = app.radioRepository.getStationById(stationId)
                    if (station != null) {
                        playStation(station, app)
                    }
                }
            }
            ACTION_PLAY_CLIP -> {
                val path = intent.getStringExtra(EXTRA_CLIP_PATH) ?: return result
                val title = intent.getStringExtra(EXTRA_CLIP_TITLE) ?: "පටිගත කළ ගොනුව"
                playRecordedClip(path, title)
            }
            ACTION_TOGGLE_PLAY_PAUSE -> {
                if (player.isPlaying) {
                    player.pause()
                } else if (player.mediaItemCount > 0) {
                    player.play()
                } else {
                    serviceScope.launch {
                        app.radioRepository.ensureSeeded()
                        val lastId = app.preferencesRepository.preferencesFlow.first().lastStationId
                        val station = app.radioRepository.getStationById(lastId)
                            ?: app.radioRepository.getStationById("rangiri_sl")
                        if (station != null) playStation(station, app)
                    }
                }
            }
            ACTION_PAUSE -> player.pause()
        }
        return result
    }

    private fun playStation(station: StationEntity, app: HelaWaveApp) {
        currentStation = station
        triedFallback = false
        player.volume = 1.0f

        PlaybackStateBus.updateSnapshot {
            it.copy(
                activeStation = station,
                playingClipTitle = null,
                isPlayingClip = false,
                status = PlaybackStatus.BUFFERING,
                icyMetadata = null,
                bitrateInfo = "${station.bitrateKbps} kbps • ${station.codec}",
                errorMessage = null
            )
        }

        prepareAndPlayUrl(
            url = station.streamUrl,
            title = station.nameSinhala,
            subtitle = "${station.frequency} • ${station.category.sinhalaLabel}"
        )

        serviceScope.launch {
            app.radioRepository.markPlayed(station.id)
        }
    }

    private fun playRecordedClip(filePath: String, title: String) {
        currentStation = null
        triedFallback = true
        player.volume = 1.0f

        val file = File(filePath)
        if (!file.exists()) {
            PlaybackStateBus.updateSnapshot {
                it.copy(
                    status = PlaybackStatus.ERROR,
                    errorMessage = "පටිගත කළ ගොනුව හමු නොවීය."
                )
            }
            return
        }

        PlaybackStateBus.updateSnapshot {
            it.copy(
                playingClipTitle = title,
                isPlayingClip = true,
                status = PlaybackStatus.BUFFERING,
                icyMetadata = "පටිගත කළ විකාශනය",
                bitrateInfo = "MP3 • දේශීය ගොනුව",
                errorMessage = null
            )
        }

        val item = MediaItem.Builder()
            .setUri(Uri.fromFile(file))
            .setMediaMetadata(
                MediaMetadata.Builder()
                    .setTitle(title)
                    .setArtist("හෙළවේව් FM • පටිගත කිරීම්")
                    .build()
            )
            .build()

        player.setMediaItem(item)
        player.prepare()
        player.play()
    }

    private fun prepareAndPlayUrl(url: String, title: String, subtitle: String) {
        val item = MediaItem.Builder()
            .setUri(url)
            .setMediaMetadata(
                MediaMetadata.Builder()
                    .setTitle(title)
                    .setArtist(subtitle)
                    .build()
            )
            .build()
        player.setMediaItem(item)
        player.prepare()
        player.play()
    }

    private fun syncPlaybackSnapshot() {
        val status = when {
            player.playerError != null -> PlaybackStatus.ERROR
            player.playbackState == Player.STATE_BUFFERING -> PlaybackStatus.BUFFERING
            player.isPlaying -> PlaybackStatus.PLAYING
            player.mediaItemCount > 0 -> PlaybackStatus.PAUSED
            else -> PlaybackStatus.IDLE
        }
        PlaybackStateBus.updateSnapshot { it.copy(status = status) }
    }

    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaSession? {
        return mediaSession
    }

    override fun onTaskRemoved(rootIntent: Intent?) {
        if (!player.playWhenReady || player.mediaItemCount == 0) {
            stopSelf()
        }
    }

    override fun onDestroy() {
        PlaybackStateBus.onVolumeFadeRequested = null
        PlaybackStateBus.onPauseRequested = null
        (application as? HelaWaveApp)?.audioEffectsManager?.release()
        mediaSession?.run {
            player.release()
            release()
            mediaSession = null
        }
        serviceScope.cancel()
        super.onDestroy()
    }

    companion object {
        const val ACTION_PLAY_STATION = "com.example.action.PLAY_STATION"
        const val ACTION_PLAY_CLIP = "com.example.action.PLAY_CLIP"
        const val ACTION_TOGGLE_PLAY_PAUSE = "com.example.action.TOGGLE_PLAY_PAUSE"
        const val ACTION_PAUSE = "com.example.action.PAUSE"

        const val EXTRA_STATION_ID = "extra_station_id"
        const val EXTRA_CLIP_PATH = "extra_clip_path"
        const val EXTRA_CLIP_TITLE = "extra_clip_title"

        fun playStation(context: Context, stationId: String) {
            val intent = Intent(context, RadioPlaybackService::class.java).apply {
                action = ACTION_PLAY_STATION
                putExtra(EXTRA_STATION_ID, stationId)
            }
            androidx.core.content.ContextCompat.startForegroundService(context, intent)
        }

        fun playClip(context: Context, filePath: String, title: String) {
            val intent = Intent(context, RadioPlaybackService::class.java).apply {
                action = ACTION_PLAY_CLIP
                putExtra(EXTRA_CLIP_PATH, filePath)
                putExtra(EXTRA_CLIP_TITLE, title)
            }
            androidx.core.content.ContextCompat.startForegroundService(context, intent)
        }

        fun togglePlayPause(context: Context) {
            val intent = Intent(context, RadioPlaybackService::class.java).apply {
                action = ACTION_TOGGLE_PLAY_PAUSE
            }
            androidx.core.content.ContextCompat.startForegroundService(context, intent)
        }
    }
}
