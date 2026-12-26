package com.example.alarm

import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import com.example.data.FunnySound
import java.util.Calendar

object StudyAlarmScheduler {
    const val CHANNEL_ID = "raatcode_study_alarm"
    const val ACTION_STUDY_ALARM = "com.example.ACTION_STUDY_ALARM"
    const val ACTION_EVENT_REMINDER = "com.example.ACTION_EVENT_REMINDER"
    const val EXTRA_OPEN_ALARM_QUIZ = "extra_open_alarm_quiz"
    const val EXTRA_SOUND_NAME = "extra_sound_name"
    const val EXTRA_ALARM_HOUR = "extra_alarm_hour"
    const val EXTRA_ALARM_MINUTE = "extra_alarm_minute"
    const val EXTRA_EVENT_NAME = "extra_event_name"
    const val EXTRA_EVENT_DATE = "extra_event_date"
    const val EXTRA_EVENT_DAYS_LEFT = "extra_event_days_left"
    private const val REQUEST_CODE_DAILY = 10022
    private const val REQUEST_CODE_SNOOZE = 10025

    fun ensureNotificationChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = context.getSystemService(NotificationManager::class.java) ?: return
            val existing = manager.getNotificationChannel(CHANNEL_ID)
            if (existing == null) {
                val channel = NotificationChannel(
                    CHANNEL_ID,
                    "RaatCode Padhai Alarm",
                    NotificationManager.IMPORTANCE_HIGH
                ).apply {
                    description = "Daily night study alarm with Python quiz wake-up"
                    enableVibration(true)
                }
                manager.createNotificationChannel(channel)
            }
        }
    }

    fun scheduleDailyAlarm(
        context: Context,
        hour: Int,
        minute: Int,
        sound: FunnySound
    ) {
        ensureNotificationChannel(context)
        val alarmManager = context.getSystemService(AlarmManager::class.java) ?: return

        val triggerCal = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, hour.coerceIn(0, 23))
            set(Calendar.MINUTE, minute.coerceIn(0, 59))
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            if (timeInMillis <= System.currentTimeMillis() + 5_000L) {
                add(Calendar.DAY_OF_YEAR, 1)
            }
        }

        val intent = Intent(context, StudyAlarmReceiver::class.java).apply {
            action = ACTION_STUDY_ALARM
            putExtra(EXTRA_SOUND_NAME, sound.name)
            putExtra(EXTRA_ALARM_HOUR, hour)
            putExtra(EXTRA_ALARM_MINUTE, minute)
        }

        val pendingIntent = PendingIntent.getBroadcast(
            context,
            REQUEST_CODE_DAILY,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        scheduleSafely(alarmManager, triggerCal.timeInMillis, pendingIntent)
    }

    fun scheduleSnoozeAlarm(context: Context, sound: FunnySound, minutes: Int = 5) {
        ensureNotificationChannel(context)
        val alarmManager = context.getSystemService(AlarmManager::class.java) ?: return
        val triggerAt = System.currentTimeMillis() + minutes * 60_000L
        val intent = Intent(context, StudyAlarmReceiver::class.java).apply {
            action = ACTION_STUDY_ALARM
            putExtra(EXTRA_SOUND_NAME, sound.name)
        }
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            REQUEST_CODE_SNOOZE,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        scheduleSafely(alarmManager, triggerAt, pendingIntent)
    }

    fun scheduleEventPreReminders(
        context: Context,
        eventId: String,
        eventName: String,
        eventDateKey: String
    ) {
        if (eventId.isBlank() || eventDateKey.length != 10) return
        val parts = eventDateKey.split("-")
        if (parts.size != 3) return
        val year = parts[0].toIntOrNull() ?: return
        val month = (parts[1].toIntOrNull() ?: return) - 1
        val day = parts[2].toIntOrNull() ?: return

        ensureNotificationChannel(context)
        val alarmManager = context.getSystemService(AlarmManager::class.java) ?: return
        val now = System.currentTimeMillis()

        listOf(3, 1).forEach { daysBefore ->
            val cal = Calendar.getInstance().apply {
                set(year, month, day, 9, 0, 0)
                set(Calendar.MILLISECOND, 0)
                add(Calendar.DAY_OF_YEAR, -daysBefore)
            }
            if (cal.timeInMillis > now + 5_000L) {
                val reqCode = eventRequestCode(eventId, daysBefore)
                val intent = Intent(context, StudyAlarmReceiver::class.java).apply {
                    action = ACTION_EVENT_REMINDER
                    putExtra(EXTRA_EVENT_NAME, eventName)
                    putExtra(EXTRA_EVENT_DATE, eventDateKey)
                    putExtra(EXTRA_EVENT_DAYS_LEFT, daysBefore)
                }
                val pi = PendingIntent.getBroadcast(
                    context,
                    reqCode,
                    intent,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
                scheduleSafely(alarmManager, cal.timeInMillis, pi)
            }
        }
    }

    fun cancelEventPreReminders(context: Context, eventId: String) {
        if (eventId.isBlank()) return
        val alarmManager = context.getSystemService(AlarmManager::class.java) ?: return
        listOf(3, 1).forEach { daysBefore ->
            val intent = Intent(context, StudyAlarmReceiver::class.java).apply {
                action = ACTION_EVENT_REMINDER
            }
            val pi = PendingIntent.getBroadcast(
                context,
                eventRequestCode(eventId, daysBefore),
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            alarmManager.cancel(pi)
        }
    }

    private fun eventRequestCode(eventId: String, daysBefore: Int): Int {
        val base = (eventId.hashCode() and 0x0FFFFFFF) % 40_000
        return 40_000 + base * 2 + if (daysBefore == 3) 0 else 1
    }

    fun cancelDailyAlarm(context: Context) {
        val alarmManager = context.getSystemService(AlarmManager::class.java) ?: return
        val intent = Intent(context, StudyAlarmReceiver::class.java).apply {
            action = ACTION_STUDY_ALARM
        }
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            REQUEST_CODE_DAILY,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        alarmManager.cancel(pendingIntent)
    }

    private fun scheduleSafely(
        alarmManager: AlarmManager,
        triggerAtMillis: Long,
        pendingIntent: PendingIntent
    ) {
        val canExact = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            alarmManager.canScheduleExactAlarms()
        } else {
            true
        }
        if (canExact) {
            runCatching {
                alarmManager.setExactAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    triggerAtMillis,
                    pendingIntent
                )
            }.onFailure {
                alarmManager.setAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    triggerAtMillis,
                    pendingIntent
                )
            }
        } else {
            alarmManager.setAndAllowWhileIdle(
                AlarmManager.RTC_WAKEUP,
                triggerAtMillis,
                pendingIntent
            )
        }
    }
}
