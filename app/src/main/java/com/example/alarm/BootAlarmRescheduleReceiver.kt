package com.example.alarm

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.example.HelaWaveApp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class BootAlarmRescheduleReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Intent.ACTION_BOOT_COMPLETED) return
        val pendingResult = goAsync()
        val app = context.applicationContext as? HelaWaveApp
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val alarms = app?.radioRepository?.getEnabledAlarms().orEmpty()
                alarms.forEach { RadioAlarmScheduler.schedule(context, it) }

                val scheduledRecs = app?.radioRepository?.getEnabledScheduledRecordings().orEmpty()
                scheduledRecs.forEach { ScheduledRecordingScheduler.schedule(context, it) }
            } finally {
                pendingResult.finish()
            }
        }
    }
}
