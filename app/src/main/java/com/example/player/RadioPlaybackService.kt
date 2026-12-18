package com.example.player

import android.app.Notification
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.net.Uri
import android.os.Build
import androidx.annotation.OptIn
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.DefaultHttpDataSource
import androidx.media3.exoplayer.DefaultLoadControl
import androidx.media3.exoplayer.DefaultRenderersFactory
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.audio.AudioSink
import androidx.media3.exoplayer.audio.DefaultAudioSink
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.exoplayer.upstream.DefaultLoadErrorHandlingPolicy
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaSessionService
import com.example.HelaWaveApp
import com.example.MainActivity
import com.example.R
import com.example.data.local.UserAudioPreferences
import com.example.data.model.PlaybackStatus
import com.example.data.model.StationEntity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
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
    private var retryCount = 0
    private var reconnectJob: Job? = null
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

        // Allow cross-protocol HTTP <-> HTTPS redirects common on Sri Lankan Shoutcast/Icecast servers
        val httpDataSourceFactory = DefaultHttpDataSource.Factory()
            .setUserAgent("HelaWaveFM/1.0 (Android)")
            .setConnectTimeoutMs(15_000)
            .setReadTimeoutMs(15_000)
            .setAllowCrossProtocolRedirects(true)

        val loadControl = DefaultLoadControl.Builder()
            .setBufferDurationsMs(
                15_000, // minBufferMs
                45_000, // maxBufferMs
                2_500,  // bufferForPlaybackMs
                5_000   // bufferForPlaybackAfterRebufferMs
            )
            .build()

        val mediaSourceFactory = DefaultMediaSourceFactory(this)
            .setDataSourceFactory(httpDataSourceFactory)
            .setLoadErrorHandlingPolicy(DefaultLoadErrorHandlingPolicy(5))

        val audioAttributes = AudioAttributes.Builder()
            .setUsage(C.USAGE_MEDIA)
            .setContentType(C.AUDIO_CONTENT_TYPE_MUSIC)
            .build()

        player = ExoPlayer.Builder(this, renderersFactory)
            .setMediaSourceFactory(mediaSourceFactory)
            .setLoadControl(loadControl)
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
                if (playbackState == Player.STATE_READY) {
                    retryCount = 0
                }
                // Live radio streams can occasionally emit STATE_ENDED on socket drop; auto-reconnect
                if (playbackState == Player.STATE_ENDED && currentStation != null && !PlaybackStateBus.snapshot.value.isPlayingClip) {
                    attemptAutoReconnect()
                }
                syncPlaybackSnapshot()
            }

            override fun onIsPlayingChanged(isPlaying: Boolean) {
                syncPlaybackSnapshot()
                if (isPlaying) {
                    retryCount = 0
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
                    retryCount = 0
                    prepareAndPlayUrl(
                        url = fallback,
                        title = station.nameSinhala,
                        subtitle = "${station.frequency} • ${station.category.sinhalaLabel}"
                    )
                } else if (station != null && retryCount < MAX_RECONNECT_ATTEMPTS) {
                    attemptAutoReconnect()
                } else {
                    PlaybackStateBus.resetSpectrum()
                    PlaybackStateBus.updateSnapshot {
                        it.copy(
                            status = PlaybackStatus.ERROR,
                            errorMessage = "නාලිකාවට සම්බන්ධ වීමට නොහැකි විය. වෙනත් නාලිකාවක් උත්සාහ කරන්න."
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

    private fun attemptAutoReconnect() {
        val station = currentStation ?: return
        retryCount++
        reconnectJob?.cancel()
        PlaybackStateBus.updateSnapshot {
            it.copy(
                status = PlaybackStatus.BUFFERING,
                errorMessage = null
            )
        }
        reconnectJob = serviceScope.launch {
            delay(1500L)
            val url = if (triedFallback && !station.fallbackUrl.isNullOrBlank()) {
                station.fallbackUrl
            } else {
                station.streamUrl
            }
            prepareAndPlayUrl(
                url = url,
                title = station.nameSinhala,
                subtitle = "${station.frequency} • ${station.category.sinhalaLabel}"
            )
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        ensureForegroundStarted()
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
                    if (player.playerError != null) {
                        player.prepare()
                    }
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

    private fun ensureForegroundStarted() {
        runCatching {
            val openPi = PendingIntent.getActivity(
                this,
                0,
                Intent(this, MainActivity::class.java),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            val title = currentStation?.nameSinhala ?: "හෙළවේව් FM"
            val notification: Notification = NotificationCompat.Builder(this, HelaWaveApp.CHANNEL_PLAYBACK)
                .setSmallIcon(R.mipmap.ic_launcher)
                .setContentTitle(title)
                .setContentText("සජීවී ගුවන්විදුලි විකාශනය")
                .setOngoing(true)
                .setSilent(true)
                .setContentIntent(openPi)
                .build()

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                startForeground(
                    FOREGROUND_NOTIFICATION_ID,
                    notification,
                    ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK
                )
            } else {
                startForeground(FOREGROUND_NOTIFICATION_ID, notification)
            }
        }
    }

    private fun playStation(station: StationEntity, app: HelaWaveApp) {
        reconnectJob?.cancel()
        currentStation = station
        triedFallback = false
        retryCount = 0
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
        reconnectJob?.cancel()
        currentStation = null
        triedFallback = true
        retryCount = 0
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
            player.playerError != null && retryCount >= MAX_RECONNECT_ATTEMPTS -> PlaybackStatus.ERROR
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
        reconnectJob?.cancel()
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
        private const val FOREGROUND_NOTIFICATION_ID = 1001
        private const val MAX_RECONNECT_ATTEMPTS = 3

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
            ContextCompat.startForegroundService(context, intent)
        }

        fun playClip(context: Context, filePath: String, title: String) {
            val intent = Intent(context, RadioPlaybackService::class.java).apply {
                action = ACTION_PLAY_CLIP
                putExtra(EXTRA_CLIP_PATH, filePath)
                putExtra(EXTRA_CLIP_TITLE, title)
            }
            ContextCompat.startForegroundService(context, intent)
        }

        fun togglePlayPause(context: Context) {
            val intent = Intent(context, RadioPlaybackService::class.java).apply {
                action = ACTION_TOGGLE_PLAY_PAUSE
            }
            ContextCompat.startForegroundService(context, intent)
        }
    }
}
