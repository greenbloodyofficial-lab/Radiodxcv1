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
import com.example.player.RadioPlaybackService
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class RadioAlarmReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val alarmId = intent.getIntExtra(EXTRA_ALARM_ID, -1)
        val stationId = intent.getStringExtra(EXTRA_STATION_ID) ?: "rangiri_sl"
        val stationName = intent.getStringExtra(EXTRA_STATION_NAME) ?: "Rangiri Sri Lanka"

        RadioPlaybackService.playStationFromBackground(context, stationId)
        postWakeupNotification(context, stationName)

        if (alarmId > 0) {
            val pendingResult = goAsync()
            val app = context.applicationContext as? HelaWaveApp
            CoroutineScope(Dispatchers.IO).launch {
                try {
                    val alarm = app?.radioRepository?.getAlarmById(alarmId)
                    if (alarm != null) {
                        if (alarm.repeatDaysMask == 0) {
                            app.radioRepository.setAlarmEnabled(alarmId, false)
                        } else {
                            RadioAlarmScheduler.schedule(context, alarm)
                        }
                    }
                } finally {
                    pendingResult.finish()
                }
            }
        }
    }

    private fun postWakeupNotification(context: Context, stationName: String) {
        val nm = context.getSystemService(NotificationManager::class.java) ?: return
        val openPi = PendingIntent.getActivity(
            context,
            999,
            Intent(context, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, HelaWaveApp.CHANNEL_ALARM)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle("Good Morning! • DXCRADIO")
            .setContentText("Now streaming $stationName live")
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(openPi)
            .build()

        nm.notify(ALARM_NOTIFICATION_ID, notification)
    }

    companion object {
        const val EXTRA_ALARM_ID = "extra_alarm_id"
        const val EXTRA_STATION_ID = "extra_station_id"
        const val EXTRA_STATION_NAME = "extra_station_name"
        private const val ALARM_NOTIFICATION_ID = 4102
    }
}
