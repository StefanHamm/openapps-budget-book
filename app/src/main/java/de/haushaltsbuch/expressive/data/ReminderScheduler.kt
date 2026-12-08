package de.haushaltsbuch.expressive.data

import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import de.haushaltsbuch.expressive.MainActivity
import de.haushaltsbuch.expressive.i18n.L10n
import de.haushaltsbuch.expressive.i18n.S
import java.util.Calendar

object ReminderScheduler {
    const val CHANNEL_ID = "haushaltsbuch_reminders"
    const val EXTRA_TITLE = "title"
    const val EXTRA_MESSAGE = "message"
    const val EXTRA_NOTIFICATION_ID = "notification_id"

    fun ensureChannel(context: Context) {
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val channel = NotificationChannel(
            CHANNEL_ID,
            L10n.get(S.AddReminder),
            NotificationManager.IMPORTANCE_DEFAULT
        ).apply {
            description = L10n.get(S.ReminderDefaultMessage)
        }
        nm.createNotificationChannel(channel)
    }

    fun scheduleOrCancel(context: Context, reminder: ReminderItem) {
        if (!reminder.enabled) {
            cancel(context, reminder)
            return
        }
        ensureChannel(context)
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val pi = buildPendingIntent(context, reminder)
        val parts = reminder.time.split(":")
        val hour = parts.getOrNull(0)?.toIntOrNull() ?: 20
        val minute = parts.getOrNull(1)?.toIntOrNull() ?: 0

        val cal = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, hour)
            set(Calendar.MINUTE, minute)
            set(Calendar.SECOND, 0)
            if (timeInMillis <= System.currentTimeMillis()) {
                add(Calendar.DAY_OF_YEAR, 1)
            }
        }
        val intervalMs = when (reminder.period) {
            RecurringPeriod.DAY -> AlarmManager.INTERVAL_DAY
            RecurringPeriod.WEEK -> AlarmManager.INTERVAL_DAY * 7
            RecurringPeriod.MONTH -> AlarmManager.INTERVAL_DAY * 30
            RecurringPeriod.YEAR -> AlarmManager.INTERVAL_DAY * 365
        }
        runCatching {
            alarmManager.setInexactRepeating(
                AlarmManager.RTC_WAKEUP,
                cal.timeInMillis,
                intervalMs,
                pi
            )
        }
    }

    fun cancel(context: Context, reminder: ReminderItem) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        alarmManager.cancel(buildPendingIntent(context, reminder))
    }

    private fun buildPendingIntent(context: Context, reminder: ReminderItem): PendingIntent {
        val intent = Intent(context, ReminderReceiver::class.java).apply {
            putExtra(EXTRA_TITLE, reminder.title)
            putExtra(EXTRA_MESSAGE, reminder.message)
            putExtra(EXTRA_NOTIFICATION_ID, reminder.uid.hashCode())
        }
        return PendingIntent.getBroadcast(
            context,
            reminder.uid.hashCode(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }
}

class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        ReminderScheduler.ensureChannel(context)
        val title = intent.getStringExtra(ReminderScheduler.EXTRA_TITLE) ?: L10n.get(S.ReminderDefaultTitle)
        val message = intent.getStringExtra(ReminderScheduler.EXTRA_MESSAGE)
            ?: L10n.get(S.ReminderDefaultMessage)
        val id = intent.getIntExtra(ReminderScheduler.EXTRA_NOTIFICATION_ID, 1001)

        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val contentPi = PendingIntent.getActivity(
            context,
            id,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, ReminderScheduler.CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_menu_my_calendar)
            .setContentTitle(title)
            .setContentText(message)
            .setAutoCancel(true)
            .setContentIntent(contentPi)
            .build()

        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        nm.notify(id, notification)
    }
}
