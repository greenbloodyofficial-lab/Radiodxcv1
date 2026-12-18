package com.example.alarm

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import com.example.data.model.ScheduledRecordingEntity

object ScheduledRecordingScheduler {

    private const val REC_REQUEST_OFFSET = 50_000

    fun schedule(context: Context, item: ScheduledRecordingEntity) {
        if (!item.isEnabled) {
            cancel(context, item.id)
            return
        }
        val alarmManager = context.getSystemService(AlarmManager::class.java) ?: return
        val triggerMs = RadioAlarmScheduler.computeNextTriggerTimeMillis(
            item.hour,
            item.minute,
            item.repeatDaysMask
        )

        val receiverIntent = Intent(context, ScheduledRecordingReceiver::class.java).apply {
            putExtra(ScheduledRecordingReceiver.EXTRA_SCHED_ID, item.id)
            putExtra(ScheduledRecordingReceiver.EXTRA_STATION_ID, item.stationId)
            putExtra(ScheduledRecordingReceiver.EXTRA_DURATION_MIN, item.durationMinutes)
            putExtra(ScheduledRecordingReceiver.EXTRA_LABEL, item.label)
        }

        val pendingIntent = PendingIntent.getBroadcast(
            context,
            REC_REQUEST_OFFSET + item.id,
            receiverIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val canUseExact = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            alarmManager.canScheduleExactAlarms()
        } else {
            true
        }

        if (canUseExact) {
            alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerMs, pendingIntent)
        } else {
            alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerMs, pendingIntent)
        }
    }

    fun cancel(context: Context, scheduledId: Int) {
        val alarmManager = context.getSystemService(AlarmManager::class.java) ?: return
        val intent = Intent(context, ScheduledRecordingReceiver::class.java)
        val pi = PendingIntent.getBroadcast(
            context,
            REC_REQUEST_OFFSET + scheduledId,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        alarmManager.cancel(pi)
    }
}
