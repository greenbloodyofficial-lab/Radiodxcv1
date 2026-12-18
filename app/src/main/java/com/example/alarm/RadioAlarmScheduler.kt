package com.example.alarm

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import com.example.MainActivity
import com.example.data.model.RadioAlarmEntity
import java.util.Calendar

object RadioAlarmScheduler {

    fun schedule(context: Context, alarm: RadioAlarmEntity) {
        if (!alarm.isEnabled) {
            cancel(context, alarm.id)
            return
        }
        val alarmManager = context.getSystemService(AlarmManager::class.java) ?: return
        val triggerMs = computeNextTriggerTimeMillis(alarm.hour, alarm.minute, alarm.repeatDaysMask)

        val receiverIntent = Intent(context, RadioAlarmReceiver::class.java).apply {
            putExtra(RadioAlarmReceiver.EXTRA_ALARM_ID, alarm.id)
            putExtra(RadioAlarmReceiver.EXTRA_STATION_ID, alarm.stationId)
            putExtra(RadioAlarmReceiver.EXTRA_STATION_NAME, alarm.stationName)
        }

        val pendingIntent = PendingIntent.getBroadcast(
            context,
            alarm.id,
            receiverIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val showIntent = PendingIntent.getActivity(
            context,
            alarm.id + 10000,
            Intent(context, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val canUseExact = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            alarmManager.canScheduleExactAlarms()
        } else {
            true
        }

        if (canUseExact) {
            val info = AlarmManager.AlarmClockInfo(triggerMs, showIntent)
            alarmManager.setAlarmClock(info, pendingIntent)
        } else {
            alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerMs, pendingIntent)
        }
    }

    fun cancel(context: Context, alarmId: Int) {
        val alarmManager = context.getSystemService(AlarmManager::class.java) ?: return
        val intent = Intent(context, RadioAlarmReceiver::class.java)
        val pi = PendingIntent.getBroadcast(
            context,
            alarmId,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        alarmManager.cancel(pi)
    }

    fun computeNextTriggerTimeMillis(hour: Int, minute: Int, repeatDaysMask: Int): Long {
        val now = Calendar.getInstance()
        val candidate = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, hour)
            set(Calendar.MINUTE, minute)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }

        if (repeatDaysMask == 0) {
            if (candidate.timeInMillis <= now.timeInMillis) {
                candidate.add(Calendar.DAY_OF_YEAR, 1)
            }
            return candidate.timeInMillis
        }

        for (offset in 0..7) {
            val test = (candidate.clone() as Calendar).apply {
                add(Calendar.DAY_OF_YEAR, offset)
            }
            if (test.timeInMillis <= now.timeInMillis) continue

            // Calendar.DAY_OF_WEEK: Sun=1, Mon=2 .. Sat=7 -> map Mon=0 .. Sun=6
            val bitIndex = when (test.get(Calendar.DAY_OF_WEEK)) {
                Calendar.MONDAY -> 0
                Calendar.TUESDAY -> 1
                Calendar.WEDNESDAY -> 2
                Calendar.THURSDAY -> 3
                Calendar.FRIDAY -> 4
                Calendar.SATURDAY -> 5
                Calendar.SUNDAY -> 6
                else -> 0
            }
            if ((repeatDaysMask and (1 shl bitIndex)) != 0) {
                return test.timeInMillis
            }
        }

        if (candidate.timeInMillis <= now.timeInMillis) {
            candidate.add(Calendar.DAY_OF_YEAR, 1)
        }
        return candidate.timeInMillis
    }
}
