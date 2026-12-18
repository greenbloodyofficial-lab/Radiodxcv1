package com.example.alarm

import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import com.example.HelaWaveApp
import com.example.MainActivity
import com.example.R
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class ScheduledRecordingReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val schedId = intent.getIntExtra(EXTRA_SCHED_ID, -1)
        val stationId = intent.getStringExtra(EXTRA_STATION_ID) ?: "rangiri_sl"
        val durationMin = intent.getIntExtra(EXTRA_DURATION_MIN, 30).coerceIn(1, 240)
        val label = intent.getStringExtra(EXTRA_LABEL) ?: "Scheduled Recording"

        val pendingResult = goAsync()
        val app = context.applicationContext as? HelaWaveApp

        CoroutineScope(Dispatchers.IO).launch {
            try {
                if (app != null) {
                    app.radioRepository.ensureSeeded()
                    val station = app.radioRepository.getStationById(stationId)
                    if (station != null) {
                        app.streamRecorderManager.startRecording(
                            station = station,
                            autoStopDurationMinutes = durationMin,
                            customLabel = "$label (${station.nameSinhala})"
                        )
                        postRecordingNotification(context, station.nameSinhala, durationMin)
                    }

                    if (schedId > 0) {
                        val item = app.radioRepository.getScheduledRecordingById(schedId)
                        if (item != null) {
                            if (item.repeatDaysMask == 0) {
                                app.radioRepository.setScheduledRecordingEnabled(schedId, false)
                            } else {
                                ScheduledRecordingScheduler.schedule(context, item)
                            }
                        }
                    }
                }
            } finally {
                pendingResult.finish()
            }
        }
    }

    private fun postRecordingNotification(context: Context, stationName: String, durationMin: Int) {
        val nm = context.getSystemService(NotificationManager::class.java) ?: return
        val openPi = PendingIntent.getActivity(
            context,
            998,
            Intent(context, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, HelaWaveApp.CHANNEL_RECORDING)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle("Auto-Recording Started • DXCRADIO")
            .setContentText("Recording $stationName for $durationMin min to Downloads/Radio")
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setAutoCancel(true)
            .setContentIntent(openPi)
            .build()

        nm.notify(REC_NOTIFICATION_ID, notification)
    }

    companion object {
        const val EXTRA_SCHED_ID = "extra_sched_id"
        const val EXTRA_STATION_ID = "extra_station_id"
        const val EXTRA_DURATION_MIN = "extra_duration_min"
        const val EXTRA_LABEL = "extra_label"
        private const val REC_NOTIFICATION_ID = 4105
    }
}
