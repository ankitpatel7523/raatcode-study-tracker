package com.example.alarm

import android.Manifest
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.example.data.FunnySound

class StudyAlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        StudyAlarmScheduler.ensureNotificationChannel(context)

        if (intent?.action == StudyAlarmScheduler.ACTION_EVENT_REMINDER) {
            val eventName = intent.getStringExtra(StudyAlarmScheduler.EXTRA_EVENT_NAME) ?: "Hackathon"
            val eventDate = intent.getStringExtra(StudyAlarmScheduler.EXTRA_EVENT_DATE).orEmpty()
            val daysLeft = intent.getIntExtra(StudyAlarmScheduler.EXTRA_EVENT_DAYS_LEFT, 1)
            val openIntent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
            }
            val pi = PendingIntent.getActivity(
                context,
                30050 + daysLeft,
                openIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            val title = if (daysLeft == 1) "Kal Hai: $eventName!" else "$daysLeft Din Baaki: $eventName"
            val body = "Taiyaari poori rakho! Date: $eventDate"
            val notif = NotificationCompat.Builder(context, StudyAlarmScheduler.CHANNEL_ID)
                .setSmallIcon(R.mipmap.ic_launcher)
                .setContentTitle(title)
                .setContentText(body)
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setAutoCancel(true)
                .setContentIntent(pi)
                .build()
            val hasPerm = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.POST_NOTIFICATIONS
                ) == PackageManager.PERMISSION_GRANTED
            } else {
                true
            }
            if (hasPerm) {
                runCatching {
                    NotificationManagerCompat.from(context).notify((eventName.hashCode() and 0x7FFF) + daysLeft, notif)
                }
            }
            return
        }

        val sound = FunnySound.fromRaw(intent?.getStringExtra(StudyAlarmScheduler.EXTRA_SOUND_NAME))
        val hour = intent?.getIntExtra(StudyAlarmScheduler.EXTRA_ALARM_HOUR, -1) ?: -1
        val minute = intent?.getIntExtra(StudyAlarmScheduler.EXTRA_ALARM_MINUTE, -1) ?: -1

        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
            putExtra(StudyAlarmScheduler.EXTRA_OPEN_ALARM_QUIZ, true)
            putExtra(StudyAlarmScheduler.EXTRA_SOUND_NAME, sound.name)
        }

        val pendingIntent = PendingIntent.getActivity(
            context,
            20022,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, StudyAlarmScheduler.CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle("Padhai ka Time Ho Gaya!")
            .setContentText("Python quiz solve karke alarm band karo (${sound.displayName} mode)")
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .setFullScreenIntent(pendingIntent, true)
            .build()

        val hasNotifPerm = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }

        if (hasNotifPerm) {
            runCatching {
                NotificationManagerCompat.from(context).notify(9022, notification)
            }
        }

        // Play the selected funny sound immediately via MediaPlayer as wake-up alert
        SoundEffectManager.playAlarmOnce(context, sound)

        // Reschedule next day's alarm automatically if hour/minute provided
        if (hour in 0..23 && minute in 0..59) {
            StudyAlarmScheduler.scheduleDailyAlarm(context, hour, minute, sound)
        }
    }
}
