package com.example.notifications

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.example.data.model.PriorityLevel

object NotificationHelper {
    const val CHANNEL_REMINDERS_ID = "napomni_reminders"
    const val CHANNEL_BIRTHDAYS_ID = "napomni_birthdays"

    fun ensureChannels(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

        val remindersChannel = NotificationChannel(
            CHANNEL_REMINDERS_ID,
            "Напоминания",
            NotificationManager.IMPORTANCE_HIGH,
        ).apply {
            description = "Уведомления о важных делах и запланированных напоминаниях"
            enableVibration(true)
        }

        val birthdaysChannel = NotificationChannel(
            CHANNEL_BIRTHDAYS_ID,
            "Дни рождения",
            NotificationManager.IMPORTANCE_HIGH,
        ).apply {
            description = "Напоминания о приближающихся днях рождения"
            enableVibration(true)
        }

        manager.createNotificationChannel(remindersChannel)
        manager.createNotificationChannel(birthdaysChannel)
    }

    fun hasNotificationPermission(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    fun showReminderNotification(
        context: Context,
        notificationId: Int,
        title: String,
        notes: String,
        priority: PriorityLevel,
    ) {
        if (!hasNotificationPermission(context)) return
        ensureChannels(context)

        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val contentIntent = PendingIntent.getActivity(
            context,
            notificationId,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val prefix = when (priority) {
            PriorityLevel.CRITICAL -> "🔴 СРОЧНО: "
            PriorityLevel.HIGH -> "🟠 Важно: "
            PriorityLevel.MEDIUM -> "🔵 Напоминание: "
            PriorityLevel.LOW -> "🟢 "
        }

        val body = notes.ifBlank { "Уровень важности: ${priority.labelRu}" }

        val notification = NotificationCompat.Builder(context, CHANNEL_REMINDERS_ID)
            .setSmallIcon(R.drawable.ic_notification_bell)
            .setContentTitle(prefix + title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(
                if (priority == PriorityLevel.CRITICAL || priority == PriorityLevel.HIGH) {
                    NotificationCompat.PRIORITY_HIGH
                } else {
                    NotificationCompat.PRIORITY_DEFAULT
                }
            )
            .setAutoCancel(true)
            .setContentIntent(contentIntent)
            .build()

        NotificationManagerCompat.from(context).notify(notificationId, notification)
    }

    fun showBirthdayNotification(
        context: Context,
        notificationId: Int,
        personName: String,
        daysBefore: Int,
        giftIdeas: String,
    ) {
        if (!hasNotificationPermission(context)) return
        ensureChannels(context)

        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val contentIntent = PendingIntent.getActivity(
            context,
            notificationId,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val title = when (daysBefore) {
            0 -> "🎂 Сегодня день рождения: $personName!"
            1 -> "🎈 Завтра день рождения: $personName"
            else -> "🎁 Скоро день рождения ($daysBefore дн.): $personName"
        }
        val body = if (giftIdeas.isNotBlank()) {
            "Идея подарка: $giftIdeas"
        } else {
            "Не забудьте поздравить!"
        }

        val notification = NotificationCompat.Builder(context, CHANNEL_BIRTHDAYS_ID)
            .setSmallIcon(R.drawable.ic_notification_bell)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(contentIntent)
            .build()

        NotificationManagerCompat.from(context).notify(notificationId, notification)
    }
}
