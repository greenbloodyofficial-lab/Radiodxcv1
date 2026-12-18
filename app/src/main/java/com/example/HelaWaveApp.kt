package com.example

import android.app.Application
import android.app.NotificationChannel
import android.app.NotificationManager
import android.os.Build
import com.example.data.local.HelaWaveDatabase
import com.example.data.local.PreferencesRepository
import com.example.data.remote.RadioBrowserApi
import com.example.data.repository.RadioRepository
import com.example.player.AudioEffectsManager
import com.example.player.ClipPlayerManager
import com.example.player.PlaybackStateBus
import com.example.player.SleepTimerController
import com.example.player.StreamRecorderManager
import com.example.widget.RadioAppWidgetProvider

class HelaWaveApp : Application() {

    lateinit var database: HelaWaveDatabase
        private set
    lateinit var preferencesRepository: PreferencesRepository
        private set
    lateinit var radioRepository: RadioRepository
        private set
    lateinit var audioEffectsManager: AudioEffectsManager
        private set
    lateinit var sleepTimerController: SleepTimerController
        private set
    lateinit var streamRecorderManager: StreamRecorderManager
        private set
    lateinit var clipPlayerManager: ClipPlayerManager
        private set

    override fun onCreate() {
        super.onCreate()
        database = HelaWaveDatabase.getInstance(this)
        preferencesRepository = PreferencesRepository(this)
        radioRepository = RadioRepository(
            dao = database.radioDao(),
            prefs = preferencesRepository,
            api = RadioBrowserApi.create()
        )
        audioEffectsManager = AudioEffectsManager()
        sleepTimerController = SleepTimerController()
        streamRecorderManager = StreamRecorderManager(this, radioRepository)
        clipPlayerManager = ClipPlayerManager(this)
        PlaybackStateBus.init(this)
        PlaybackStateBus.onStopClipRequested = { clipPlayerManager.stopClip() }
        PlaybackStateBus.onWidgetUpdateRequested = { RadioAppWidgetProvider.updateAllWidgets(this) }
        createNotificationChannels()
    }

    private fun createNotificationChannels() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val nm = getSystemService(NotificationManager::class.java) ?: return

            val playbackChannel = NotificationChannel(
                CHANNEL_PLAYBACK,
                getString(R.string.notification_channel_playback),
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = getString(R.string.notification_channel_playback_desc)
                setShowBadge(false)
            }

            val alarmChannel = NotificationChannel(
                CHANNEL_ALARM,
                getString(R.string.notification_channel_alarm),
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = getString(R.string.notification_channel_alarm_desc)
                enableVibration(true)
            }

            val recordingChannel = NotificationChannel(
                CHANNEL_RECORDING,
                getString(R.string.notification_channel_recording),
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = getString(R.string.notification_channel_recording_desc)
            }

            nm.createNotificationChannels(listOf(playbackChannel, alarmChannel, recordingChannel))
        }
    }

    companion object {
        const val CHANNEL_PLAYBACK = "dxcradio_playback"
        const val CHANNEL_ALARM = "dxcradio_alarm"
        const val CHANNEL_RECORDING = "dxcradio_recording"
    }
}
