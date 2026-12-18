package com.example.player

import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.ConnectivityManager
import android.net.Network
import android.net.TrafficStats
import android.os.Build
import android.os.Bundle
import android.os.Process
import androidx.annotation.OptIn
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.ForwardingPlayer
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
import androidx.media3.exoplayer.trackselection.DefaultTrackSelector
import androidx.media3.exoplayer.upstream.DefaultLoadErrorHandlingPolicy
import androidx.media3.session.DefaultMediaNotificationProvider
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaSessionService
import androidx.media3.session.SessionCommand
import androidx.media3.session.SessionResult
import com.example.HelaWaveApp
import com.example.MainActivity
import com.example.R
import com.example.data.local.UserAudioPreferences
import com.example.data.model.PlaybackStatus
import com.example.data.model.StationCategory
import com.example.data.model.StationEntity
import com.google.common.util.concurrent.Futures
import com.google.common.util.concurrent.ListenableFuture
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.io.ByteArrayOutputStream

@OptIn(UnstableApi::class)
class RadioPlaybackService : MediaSessionService() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private lateinit var player: ExoPlayer
    private lateinit var trackSelector: DefaultTrackSelector
    private var mediaSession: MediaSession? = null
    private lateinit var visualizerProcessor: PcmVisualizerAudioProcessor

    private var currentStation: StationEntity? = null
    private var triedFallback = false
    private var retryCount = 0
    @Volatile
    private var isUserPaused = false
    private var reconnectJob: Job? = null
    private var dataMonitorJob: Job? = null
    private var latestPrefs = UserAudioPreferences()
    private var lastRxBytes: Long = TrafficStats.getUidRxBytes(Process.myUid()).coerceAtLeast(0L)

    private var buddhistArtBytes: ByteArray? = null
    private var musicArtBytes: ByteArray? = null
    private var connectivityManager: ConnectivityManager? = null
    private var networkCallback: ConnectivityManager.NetworkCallback? = null

    private val mediaAudioAttributes = AudioAttributes.Builder()
        .setUsage(C.USAGE_MEDIA)
        .setContentType(C.AUDIO_CONTENT_TYPE_MUSIC)
        .build()

    override fun onCreate() {
        super.onCreate()
        val app = application as HelaWaveApp
        visualizerProcessor = PcmVisualizerAudioProcessor()

        serviceScope.launch(Dispatchers.IO) {
            buddhistArtBytes = decodeArtworkBytes(R.drawable.img_buddhist_cover)
            musicArtBytes = decodeArtworkBytes(R.drawable.img_sinhala_fm_cover)
        }

        setMediaNotificationProvider(
            DefaultMediaNotificationProvider.Builder(this)
                .setChannelId(HelaWaveApp.CHANNEL_PLAYBACK)
                .build()
        )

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

        val httpDataSourceFactory = DefaultHttpDataSource.Factory()
            .setUserAgent("Mozilla/5.0 (Linux; Android 14) AppleWebKit/537.36 DXCRADIO/1.0")
            .setConnectTimeoutMs(10_000)
            .setReadTimeoutMs(12_000)
            .setAllowCrossProtocolRedirects(true)
            .setKeepPostFor302Redirects(true)

        val loadControl = DefaultLoadControl.Builder()
            .setBufferDurationsMs(6_000, 24_000, 1_000, 2_000)
            .build()

        trackSelector = DefaultTrackSelector(this)

        val mediaSourceFactory = DefaultMediaSourceFactory(this)
            .setDataSourceFactory(httpDataSourceFactory)
            .setLoadErrorHandlingPolicy(DefaultLoadErrorHandlingPolicy(2))

        player = ExoPlayer.Builder(this, renderersFactory)
            .setTrackSelector(trackSelector)
            .setMediaSourceFactory(mediaSourceFactory)
            .setLoadControl(loadControl)
            .setAudioAttributes(mediaAudioAttributes, true)
            .setHandleAudioBecomingNoisy(true)
            .setWakeMode(C.WAKE_MODE_NETWORK)
            .build()

        val sessionPlayer = object : ForwardingPlayer(player) {
            override fun getAvailableCommands(): Player.Commands {
                return super.getAvailableCommands().buildUpon()
                    .add(Player.COMMAND_SEEK_TO_NEXT)
                    .add(Player.COMMAND_SEEK_TO_PREVIOUS)
                    .add(Player.COMMAND_SEEK_TO_NEXT_MEDIA_ITEM)
                    .add(Player.COMMAND_SEEK_TO_PREVIOUS_MEDIA_ITEM)
                    .build()
            }

            override fun isCommandAvailable(command: Int): Boolean {
                return when (command) {
                    Player.COMMAND_SEEK_TO_NEXT,
                    Player.COMMAND_SEEK_TO_PREVIOUS,
                    Player.COMMAND_SEEK_TO_NEXT_MEDIA_ITEM,
                    Player.COMMAND_SEEK_TO_PREVIOUS_MEDIA_ITEM -> true
                    else -> super.isCommandAvailable(command)
                }
            }

            override fun seekToNext() = skipStation(delta = 1)
            override fun seekToNextMediaItem() = skipStation(delta = 1)
            override fun seekToPrevious() = skipStation(delta = -1)
            override fun seekToPreviousMediaItem() = skipStation(delta = -1)
            override fun pause() = pausePlayback()
            override fun play() = resumePlayback(app)
            override fun setPlayWhenReady(playWhenReady: Boolean) {
                if (playWhenReady) resumePlayback(app) else pausePlayback()
            }
        }

        val launchIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val sessionActivityPi = PendingIntent.getActivity(
            this,
            0,
            launchIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val callback = object : MediaSession.Callback {
            override fun onConnect(
                session: MediaSession,
                controller: MediaSession.ControllerInfo
            ): MediaSession.ConnectionResult {
                val sessionCommands = MediaSession.ConnectionResult.DEFAULT_SESSION_COMMANDS.buildUpon()
                    .add(SessionCommand(CMD_PLAY_STATION, Bundle.EMPTY))
                    .add(SessionCommand(CMD_PAUSE, Bundle.EMPTY))
                    .add(SessionCommand(CMD_RESUME, Bundle.EMPTY))
                    .add(SessionCommand(CMD_RECONNECT, Bundle.EMPTY))
                    .build()
                val playerCommands = MediaSession.ConnectionResult.DEFAULT_PLAYER_COMMANDS.buildUpon()
                    .add(Player.COMMAND_SEEK_TO_NEXT)
                    .add(Player.COMMAND_SEEK_TO_PREVIOUS)
                    .add(Player.COMMAND_SEEK_TO_NEXT_MEDIA_ITEM)
                    .add(Player.COMMAND_SEEK_TO_PREVIOUS_MEDIA_ITEM)
                    .build()
                return MediaSession.ConnectionResult.AcceptedResultBuilder(session)
                    .setAvailableSessionCommands(sessionCommands)
                    .setAvailablePlayerCommands(playerCommands)
                    .build()
            }

            override fun onCustomCommand(
                session: MediaSession,
                controller: MediaSession.ControllerInfo,
                customCommand: SessionCommand,
                args: Bundle
            ): ListenableFuture<SessionResult> {
                when (customCommand.customAction) {
                    CMD_PLAY_STATION -> {
                        val stationId = args.getString(EXTRA_STATION_ID)
                        if (!stationId.isNullOrBlank()) {
                            serviceScope.launch {
                                app.radioRepository.ensureSeeded()
                                val station = app.radioRepository.getStationById(stationId)
                                if (station != null) playStation(station, app)
                            }
                        }
                    }
                    CMD_PAUSE -> pausePlayback()
                    CMD_RESUME -> resumePlayback(app)
                    CMD_RECONNECT -> attemptAutoReconnect(force = true)
                }
                return Futures.immediateFuture(SessionResult(SessionResult.RESULT_SUCCESS))
            }
        }

        mediaSession = MediaSession.Builder(this, sessionPlayer)
            .setSessionActivity(sessionActivityPi)
            .setCallback(callback)
            .build()

        PlaybackStateBus.onVolumeFadeRequested = { volume ->
            player.volume = volume.coerceIn(0f, 1f)
        }
        PlaybackStateBus.onPauseRequested = {
            pausePlayback()
        }

        registerNetworkGuard()
        startDataUsageMonitor(app)

        player.addListener(object : Player.Listener {
            override fun onPlaybackStateChanged(playbackState: Int) {
                if (playbackState == Player.STATE_READY) {
                    retryCount = 0
                }
                if (playbackState == Player.STATE_ENDED &&
                    !isUserPaused &&
                    player.playWhenReady &&
                    currentStation != null &&
                    latestPrefs.autoReconnect
                ) {
                    attemptAutoReconnect(force = false)
                }
                syncPlaybackSnapshot()
            }

            override fun onIsPlayingChanged(isPlaying: Boolean) {
                syncPlaybackSnapshot()
                if (isPlaying) {
                    retryCount = 0
                    getSystemService(NotificationManager::class.java)?.cancel(TEMP_FG_ID)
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
                if (isUserPaused || !player.playWhenReady) {
                    syncPlaybackSnapshot()
                    return
                }
                val station = currentStation
                if (!NetworkUsageHelper.isNetworkAvailable(this@RadioPlaybackService)) {
                    PlaybackStateBus.resetSpectrum()
                    PlaybackStateBus.updateSnapshot {
                        it.copy(
                            status = PlaybackStatus.ERROR,
                            errorMessage = "No internet connection. Check Wi-Fi or Mobile Data and tap Retry."
                        )
                    }
                    return
                }
                val fallback = station?.fallbackUrl
                if (latestPrefs.wifiOnlyStreaming && !NetworkUsageHelper.isWifiConnected(this@RadioPlaybackService)) {
                    pauseForWifiGuard()
                    return
                }
                if (station != null && !triedFallback && !fallback.isNullOrBlank() && fallback != station.streamUrl) {
                    triedFallback = true
                    retryCount = 0
                    prepareAndPlayStationUrl(station, fallback)
                } else if (station != null && latestPrefs.autoReconnect && retryCount < MAX_RECONNECT_ATTEMPTS) {
                    attemptAutoReconnect(force = false)
                } else {
                    PlaybackStateBus.resetSpectrum()
                    PlaybackStateBus.updateSnapshot {
                        it.copy(
                            status = PlaybackStatus.ERROR,
                            errorMessage = "Stream connection failed. Tap Retry or choose another channel."
                        )
                    }
                }
            }
        })

        serviceScope.launch {
            app.preferencesRepository.preferencesFlow.collect { prefs ->
                val prevNoisy = latestPrefs.autoPauseOnCallAndNoisy
                val prevWifiGuard = latestPrefs.wifiOnlyStreaming
                val prevLowData = latestPrefs.lowDataMode
                latestPrefs = prefs
                if (PlaybackStateBus.snapshot.value.sleepTimerRemainingSec == null) {
                    player.volume = prefs.playerVolume
                }
                if (prevNoisy != prefs.autoPauseOnCallAndNoisy) {
                    player.setHandleAudioBecomingNoisy(prefs.autoPauseOnCallAndNoisy)
                    player.setAudioAttributes(mediaAudioAttributes, prefs.autoPauseOnCallAndNoisy)
                }
                if (prevLowData != prefs.lowDataMode) {
                    applyLowDataTrackSelection(prefs.lowDataMode)
                }
                if (!prevWifiGuard && prefs.wifiOnlyStreaming && player.isPlaying && !NetworkUsageHelper.isWifiConnected(this@RadioPlaybackService)) {
                    pauseForWifiGuard()
                }
                if (prefs.dataLimitEnabled &&
                    prefs.dataLimitBytes > 0L &&
                    PlaybackStateBus.snapshot.value.sessionDataBytes >= prefs.dataLimitBytes &&
                    (player.isPlaying || player.playWhenReady)
                ) {
                    stopForDataLimit()
                }
                if (player.audioSessionId != 0) {
                    app.audioEffectsManager.attachToSession(player.audioSessionId, prefs)
                }
            }
        }
    }

    private fun registerNetworkGuard() {
        val cm = getSystemService(ConnectivityManager::class.java) ?: return
        connectivityManager = cm
        val cb = object : ConnectivityManager.NetworkCallback() {
            override fun onCapabilitiesChanged(network: Network, networkCapabilities: android.net.NetworkCapabilities) {
                if (latestPrefs.wifiOnlyStreaming && !NetworkUsageHelper.isWifiConnected(this@RadioPlaybackService)) {
                    serviceScope.launch {
                        if (player.isPlaying || player.playWhenReady) {
                            pauseForWifiGuard()
                        }
                    }
                }
            }

            override fun onLost(network: Network) {
                if (latestPrefs.wifiOnlyStreaming && !NetworkUsageHelper.isWifiConnected(this@RadioPlaybackService)) {
                    serviceScope.launch {
                        if (player.isPlaying || player.playWhenReady) {
                            pauseForWifiGuard()
                        }
                    }
                }
            }
        }
        networkCallback = cb
        runCatching { cm.registerDefaultNetworkCallback(cb) }
    }

    private fun pauseForWifiGuard() {
        isUserPaused = true
        reconnectJob?.cancel()
        player.playWhenReady = false
        player.pause()
        PlaybackStateBus.resetSpectrum()
        PlaybackStateBus.updateSnapshot {
            it.copy(
                status = PlaybackStatus.PAUSED,
                errorMessage = "Wi-Fi Only mode active. Connect to Wi-Fi or turn off Wi-Fi Guard in Settings."
            )
        }
    }

    private fun applyLowDataTrackSelection(lowData: Boolean) {
        if (!::trackSelector.isInitialized) return
        trackSelector.parameters = trackSelector.buildUponParameters()
            .setMaxAudioBitrate(if (lowData) 64_000 else Int.MAX_VALUE)
            .build()
    }

    private fun isDataLimitReached(): Boolean {
        val limitBytes = latestPrefs.dataLimitBytes
        return latestPrefs.dataLimitEnabled &&
            limitBytes > 0L &&
            PlaybackStateBus.snapshot.value.sessionDataBytes >= limitBytes
    }

    private fun stopForDataLimit() {
        isUserPaused = true
        reconnectJob?.cancel()
        player.playWhenReady = false
        player.pause()
        (application as? HelaWaveApp)?.streamRecorderManager?.stopRecording()
        val unitLabel = if (latestPrefs.dataLimitUnitMb) "MB" else "GB"
        PlaybackStateBus.resetSpectrum()
        PlaybackStateBus.updateSnapshot {
            it.copy(
                status = PlaybackStatus.PAUSED,
                errorMessage = "Data limit (${latestPrefs.dataLimitValue} $unitLabel) reached. Radio stopped."
            )
        }
    }

    private fun selectPreferredUrl(station: StationEntity): String {
        val primary = station.streamUrl
        val fallback = station.fallbackUrl
        if (latestPrefs.lowDataMode && !fallback.isNullOrBlank()) {
            val fLower = fallback.lowercase()
            val pLower = primary.lowercase()
            val fallbackLooksLighter = (fLower.contains("aac") && !pLower.contains("aac")) ||
                fLower.contains("32") || fLower.contains("48") || fLower.contains("64")
            if (fallbackLooksLighter) return fallback
        }
        return primary
    }

    private fun startDataUsageMonitor(app: HelaWaveApp) {
        dataMonitorJob?.cancel()
        dataMonitorJob = serviceScope.launch(Dispatchers.IO) {
            while (isActive) {
                delay(2000L)
                val nowRx = TrafficStats.getUidRxBytes(Process.myUid())
                val isPlayingNow = PlaybackStateBus.snapshot.value.status == PlaybackStatus.PLAYING
                val delta = if (nowRx > 0L) {
                    val diff = if (lastRxBytes > 0L) (nowRx - lastRxBytes).coerceAtLeast(0L) else 0L
                    lastRxBytes = nowRx
                    diff
                } else if (isPlayingNow) {
                    val kbps = if (latestPrefs.lowDataMode) {
                        (currentStation?.bitrateKbps ?: 64).coerceAtMost(64)
                    } else {
                        (currentStation?.bitrateKbps ?: 128).coerceAtLeast(32)
                    }
                    (kbps * 1000L / 8L) * 2L
                } else {
                    0L
                }

                if (delta > 0L && isPlayingNow) {
                    val newSessionTotal = PlaybackStateBus.snapshot.value.sessionDataBytes + delta
                    PlaybackStateBus.updateSnapshot {
                        it.copy(sessionDataBytes = newSessionTotal)
                    }
                    app.radioRepository.addDataBytesUsed(delta)

                    val limitBytes = latestPrefs.dataLimitBytes
                    if (latestPrefs.dataLimitEnabled && limitBytes > 0L && newSessionTotal >= limitBytes) {
                        serviceScope.launch(Dispatchers.Main.immediate) {
                            stopForDataLimit()
                        }
                    }
                }
            }
        }
    }

    private fun decodeArtworkBytes(drawableId: Int): ByteArray? {
        return runCatching {
            val bmp = BitmapFactory.decodeResource(resources, drawableId) ?: return null
            val scaled = Bitmap.createScaledBitmap(bmp, 320, 320, true)
            val stream = ByteArrayOutputStream()
            scaled.compress(Bitmap.CompressFormat.JPEG, 85, stream)
            stream.toByteArray()
        }.getOrNull()
    }

    private fun skipStation(delta: Int) {
        val app = application as HelaWaveApp
        serviceScope.launch {
            app.radioRepository.ensureSeeded()
            val stations = app.radioRepository.stationsFlow.first()
            if (stations.isEmpty()) return@launch
            val idx = stations.indexOfFirst { it.id == currentStation?.id }
            val nextIdx = if (idx == -1) 0 else (idx + delta).mod(stations.size)
            playStation(stations[nextIdx], app)
        }
    }

    private fun attemptAutoReconnect(force: Boolean) {
        val station = currentStation ?: return
        if (!force && isUserPaused) return
        isUserPaused = false
        if (!NetworkUsageHelper.isNetworkAvailable(this)) {
            PlaybackStateBus.resetSpectrum()
            PlaybackStateBus.updateSnapshot {
                it.copy(
                    status = PlaybackStatus.ERROR,
                    errorMessage = "No internet connection. Check Wi-Fi or Mobile Data and tap Retry."
                )
            }
            return
        }
        if (latestPrefs.wifiOnlyStreaming && !NetworkUsageHelper.isWifiConnected(this)) {
            pauseForWifiGuard()
            return
        }
        if (force) retryCount = 0 else retryCount++
        reconnectJob?.cancel()
        PlaybackStateBus.updateSnapshot {
            it.copy(status = PlaybackStatus.BUFFERING, errorMessage = null)
        }
        reconnectJob = serviceScope.launch {
            if (!force) delay(1200L)
            if (isUserPaused) return@launch
            val url = if (triedFallback && !station.fallbackUrl.isNullOrBlank()) {
                station.fallbackUrl
            } else {
                station.streamUrl
            }
            prepareAndPlayStationUrl(station, url)
        }
    }

    private fun ensureForegroundSafeguard() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val notif = NotificationCompat.Builder(this, HelaWaveApp.CHANNEL_PLAYBACK)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(currentStation?.nameSinhala ?: "DXCRADIO")
            .setContentText("Connecting live radio stream...")
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setOngoing(true)
            .build()
        runCatching {
            val fgType = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK
            } else {
                0
            }
            ServiceCompat.startForeground(this, TEMP_FG_ID, notif, fgType)
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val result = super.onStartCommand(intent, flags, startId)
        val action = intent?.action ?: return result
        val startedAsFg = intent.getBooleanExtra(EXTRA_STARTED_AS_FG, false) || action == ACTION_PLAY_STATION
        if (startedAsFg && !player.isPlaying) {
            ensureForegroundSafeguard()
        }
        val app = application as HelaWaveApp

        when (action) {
            ACTION_PLAY_STATION -> {
                val stationId = intent.getStringExtra(EXTRA_STATION_ID)
                if (stationId.isNullOrBlank()) {
                    if (startedAsFg && !player.isPlaying) {
                        ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)
                    }
                    return result
                }
                serviceScope.launch {
                    app.radioRepository.ensureSeeded()
                    val station = app.radioRepository.getStationById(stationId)
                    if (station != null) {
                        playStation(station, app)
                    } else if (startedAsFg && !player.isPlaying) {
                        ServiceCompat.stopForeground(this@RadioPlaybackService, ServiceCompat.STOP_FOREGROUND_REMOVE)
                    }
                }
            }
            ACTION_TOGGLE_PLAY_PAUSE -> {
                PlaybackStateBus.onStopClipRequested?.invoke()
                val shouldPause = player.isPlaying ||
                    (!isUserPaused && player.playWhenReady && player.playbackState == Player.STATE_BUFFERING)
                if (shouldPause) {
                    pausePlayback()
                } else {
                    resumePlayback(app)
                }
            }
            ACTION_NEXT_STATION -> skipStation(delta = 1)
            ACTION_PREV_STATION -> skipStation(delta = -1)
            ACTION_TOGGLE_FAVORITE -> {
                serviceScope.launch {
                    val targetId = currentStation?.id
                        ?: app.preferencesRepository.preferencesFlow.first().lastStationId
                    app.radioRepository.toggleFavorite(targetId)
                    val updated = app.radioRepository.getStationById(targetId)
                    if (updated != null) {
                        currentStation = updated
                        PlaybackStateBus.updateSnapshot { it.copy(activeStation = updated) }
                    }
                    if (startedAsFg && !player.isPlaying) {
                        ServiceCompat.stopForeground(this@RadioPlaybackService, ServiceCompat.STOP_FOREGROUND_DETACH)
                    }
                }
            }
            ACTION_PAUSE -> {
                pausePlayback()
                if (startedAsFg) {
                    ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_DETACH)
                }
            }
        }
        return result
    }

    private fun pausePlayback() {
        isUserPaused = true
        reconnectJob?.cancel()
        player.playWhenReady = false
        player.pause()
        PlaybackStateBus.resetSpectrum()
        PlaybackStateBus.updateSnapshot {
            it.copy(
                status = if (currentStation != null || player.mediaItemCount > 0) {
                    PlaybackStatus.PAUSED
                } else {
                    PlaybackStatus.IDLE
                },
                errorMessage = null
            )
        }
    }

    private fun resumePlayback(app: HelaWaveApp) {
        PlaybackStateBus.onStopClipRequested?.invoke()
        if (isDataLimitReached()) {
            stopForDataLimit()
            return
        }
        if (latestPrefs.wifiOnlyStreaming && !NetworkUsageHelper.isWifiConnected(this)) {
            pauseForWifiGuard()
            return
        }
        if (!NetworkUsageHelper.isNetworkAvailable(this)) {
            PlaybackStateBus.resetSpectrum()
            PlaybackStateBus.updateSnapshot {
                it.copy(
                    status = PlaybackStatus.ERROR,
                    errorMessage = "No internet connection. Check Wi-Fi or Mobile Data and tap Retry."
                )
            }
            return
        }
        isUserPaused = false
        val station = currentStation
        if (station != null && (player.mediaItemCount == 0 ||
                player.playbackState == Player.STATE_IDLE ||
                player.playbackState == Player.STATE_ENDED ||
                player.playerError != null)
        ) {
            triedFallback = false
            retryCount = 0
            PlaybackStateBus.updateSnapshot {
                it.copy(status = PlaybackStatus.BUFFERING, errorMessage = null)
            }
            prepareAndPlayStationUrl(station, selectPreferredUrl(station))
        } else if (player.mediaItemCount > 0) {
            player.playWhenReady = true
            player.play()
            syncPlaybackSnapshot()
        } else {
            serviceScope.launch {
                app.radioRepository.ensureSeeded()
                val lastId = app.preferencesRepository.preferencesFlow.first().lastStationId
                val target = app.radioRepository.getStationById(lastId)
                    ?: app.radioRepository.getStationById("rangiri_sl")
                if (target != null) playStation(target, app)
            }
        }
    }

    private fun playStation(station: StationEntity, app: HelaWaveApp) {
        PlaybackStateBus.onStopClipRequested?.invoke()
        reconnectJob?.cancel()
        currentStation = station
        if (isDataLimitReached()) {
            PlaybackStateBus.updateSnapshot {
                it.copy(
                    activeStation = station,
                    bitrateInfo = "${station.bitrateKbps} kbps • ${station.codec}"
                )
            }
            stopForDataLimit()
            return
        }
        isUserPaused = false
        triedFallback = false
        retryCount = 0
        player.volume = latestPrefs.playerVolume
        applyLowDataTrackSelection(latestPrefs.lowDataMode)

        if (!NetworkUsageHelper.isNetworkAvailable(this)) {
            PlaybackStateBus.resetSpectrum()
            PlaybackStateBus.updateSnapshot {
                it.copy(
                    activeStation = station,
                    status = PlaybackStatus.ERROR,
                    icyMetadata = null,
                    bitrateInfo = "${station.bitrateKbps} kbps • ${station.codec}",
                    errorMessage = "No internet connection. Check Wi-Fi or Mobile Data and tap Retry."
                )
            }
            return
        }

        if (latestPrefs.wifiOnlyStreaming && !NetworkUsageHelper.isWifiConnected(this)) {
            PlaybackStateBus.updateSnapshot {
                it.copy(
                    activeStation = station,
                    status = PlaybackStatus.PAUSED,
                    icyMetadata = null,
                    bitrateInfo = "${station.bitrateKbps} kbps • ${station.codec}",
                    errorMessage = "Wi-Fi Only mode active. Connect to Wi-Fi or turn off Wi-Fi Guard in Settings."
                )
            }
            return
        }

        PlaybackStateBus.updateSnapshot {
            it.copy(
                activeStation = station,
                status = PlaybackStatus.BUFFERING,
                icyMetadata = null,
                bitrateInfo = "${station.bitrateKbps} kbps • ${station.codec}",
                errorMessage = null
            )
        }

        prepareAndPlayStationUrl(station, station.streamUrl)

        serviceScope.launch {
            app.radioRepository.markPlayed(station.id)
        }
    }

    private fun prepareAndPlayStationUrl(station: StationEntity, url: String) {
        val artBytes = if (station.category == StationCategory.BUDDHIST) {
            buddhistArtBytes
        } else {
            musicArtBytes
        }

        val metadataBuilder = MediaMetadata.Builder()
            .setTitle(station.nameSinhala)
            .setArtist("${station.frequency} • DXCRADIO Live")
            .setSubtitle(station.subtitleSinhala)
            .setAlbumTitle("DXCRADIO • Sri Lanka")
            .setIsPlayable(true)
            .setMediaType(MediaMetadata.MEDIA_TYPE_RADIO_STATION)

        if (artBytes != null) {
            metadataBuilder.setArtworkData(artBytes, MediaMetadata.PICTURE_TYPE_FRONT_COVER)
        }

        val item = MediaItem.Builder()
            .setMediaId(station.id)
            .setUri(url)
            .setMediaMetadata(metadataBuilder.build())
            .build()

        isUserPaused = false
        player.setMediaItem(item)
        player.prepare()
        player.playWhenReady = true
        player.play()
    }

    private fun syncPlaybackSnapshot() {
        val status = when {
            isUserPaused || (!player.playWhenReady && player.playbackState != Player.STATE_IDLE && player.playerError == null) ->
                if (currentStation != null || player.mediaItemCount > 0) PlaybackStatus.PAUSED else PlaybackStatus.IDLE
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
        dataMonitorJob?.cancel()
        networkCallback?.let { cb -> runCatching { connectivityManager?.unregisterNetworkCallback(cb) } }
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
        private const val MAX_RECONNECT_ATTEMPTS = 3
        private const val TEMP_FG_ID = 4109

        const val CMD_PLAY_STATION = "com.dxc.radio.CMD_PLAY_STATION"
        const val CMD_PAUSE = "com.dxc.radio.CMD_PAUSE"
        const val CMD_RESUME = "com.dxc.radio.CMD_RESUME"
        const val CMD_RECONNECT = "com.dxc.radio.CMD_RECONNECT"

        const val ACTION_PLAY_STATION = "com.dxc.radio.ACTION_PLAY_STATION"
        const val ACTION_TOGGLE_PLAY_PAUSE = "com.dxc.radio.ACTION_TOGGLE_PLAY_PAUSE"
        const val ACTION_NEXT_STATION = "com.dxc.radio.ACTION_NEXT_STATION"
        const val ACTION_PREV_STATION = "com.dxc.radio.ACTION_PREV_STATION"
        const val ACTION_TOGGLE_FAVORITE = "com.dxc.radio.ACTION_TOGGLE_FAVORITE"
        const val ACTION_PAUSE = "com.dxc.radio.ACTION_PAUSE"

        const val EXTRA_STATION_ID = "extra_station_id"
        const val EXTRA_STARTED_AS_FG = "extra_started_as_fg"

        fun playStationFromBackground(context: Context, stationId: String) {
            val intent = Intent(context, RadioPlaybackService::class.java).apply {
                action = ACTION_PLAY_STATION
                putExtra(EXTRA_STATION_ID, stationId)
                putExtra(EXTRA_STARTED_AS_FG, true)
            }
            ContextCompat.startForegroundService(context, intent)
        }
    }
}
