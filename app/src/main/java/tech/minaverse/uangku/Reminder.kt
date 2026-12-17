package tech.minaverse.uangku

import android.Manifest
import android.app.AlarmManager
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import java.util.Calendar

/**
 * Daily reminder to record transactions. Fully offline: a local inexact
 * repeating alarm + a local notification, no network involved.
 *
 * Settings live in the meta table (read via [Store.getMeta]):
 *  - "reminder_enabled": "1"/"true" when on
 *  - "reminder_hour": 0..23 (default [DEFAULT_HOUR])
 *  - "reminder_minute": 0..59 (default [DEFAULT_MINUTE])
 *  - "language": "en" for English, anything else Indonesian
 */
object ReminderScheduler {

    const val CHANNEL_ID = "uangku_reminder"
    const val DEFAULT_HOUR = 20
    const val DEFAULT_MINUTE = 0

    private const val REQUEST_CODE = 2001
    private const val NOTIFICATION_ID = 1001

    /** Schedule (or cancel) from the values stored in the meta table. */
    fun schedule(context: Context) {
        val store = Store(context.applicationContext)
        try {
            val enabled = isTruthy(
                store.getMeta("reminder_enabled") ?: store.getMeta("reminderEnabled")
            )
            val hour = (store.getMeta("reminder_hour") ?: store.getMeta("reminderHour"))
                ?.toIntOrNull() ?: DEFAULT_HOUR
            val minute = (store.getMeta("reminder_minute") ?: store.getMeta("reminderMinute"))
                ?.toIntOrNull() ?: DEFAULT_MINUTE
            schedule(context, enabled, hour, minute)
        } finally {
            store.close()
        }
    }

    /** Schedule (or cancel) with explicit values, e.g. right after a settings change. */
    fun schedule(context: Context, enabled: Boolean, hour: Int, minute: Int) {
        if (!enabled) {
            cancel(context)
            return
        }
        val alarmManager =
            context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val triggerAt = nextOccurrenceMillis(
            hour.coerceIn(0, 23),
            minute.coerceIn(0, 59)
        )
        alarmManager.setInexactRepeating(
            AlarmManager.RTC_WAKEUP,
            triggerAt,
            AlarmManager.INTERVAL_DAY,
            pendingIntent(context)
        )
    }

    fun cancel(context: Context) {
        val alarmManager =
            context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        alarmManager.cancel(pendingIntent(context))
    }

    /**
     * True when the UI still needs to request POST_NOTIFICATIONS (API 33+).
     * The actual permission request is handled by the UI layer.
     */
    fun needsPermission(context: Context): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return false
        return context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) !=
            PackageManager.PERMISSION_GRANTED
    }

    internal fun notificationId(): Int = NOTIFICATION_ID

    private fun isTruthy(value: String?): Boolean =
        value == "1" || value.equals("true", ignoreCase = true)

    private fun pendingIntent(context: Context): PendingIntent {
        val intent = Intent(context, ReminderReceiver::class.java)
        return PendingIntent.getBroadcast(
            context,
            REQUEST_CODE,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    /** Next local time today at [hour]:[minute], or tomorrow if already past. */
    private fun nextOccurrenceMillis(hour: Int, minute: Int): Long {
        val calendar = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, hour)
            set(Calendar.MINUTE, minute)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        if (calendar.timeInMillis <= System.currentTimeMillis()) {
            calendar.add(Calendar.DAY_OF_YEAR, 1)
        }
        return calendar.timeInMillis
    }
}

/** Fired by the daily alarm; posts the reminder notification. */
class ReminderReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent?) {
        val english = readLanguageIsEnglish(context)
        val title: String
        val body: String
        if (english) {
            title = "Record today's transactions"
            body = "Don't forget to record your income and expenses in UangKu."
        } else {
            title = "Catat transaksi hari ini"
            body = "Jangan lupa catat pemasukan dan pengeluaranmu di UangKu."
        }

        val notificationManager =
            context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
                ?: return

        // Channel (required on API 26+; minSdk is 34 so always created).
        val channel = NotificationChannel(
            ReminderScheduler.CHANNEL_ID,
            if (english) "Daily reminder" else "Pengingat harian",
            NotificationManager.IMPORTANCE_DEFAULT
        ).apply {
            description = if (english) {
                "Daily reminder to record transactions"
            } else {
                "Pengingat harian untuk mencatat transaksi"
            }
        }
        notificationManager.createNotificationChannel(channel)

        // POST_NOTIFICATIONS is a runtime permission on API 33+.
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) !=
            PackageManager.PERMISSION_GRANTED
        ) {
            return
        }

        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        }
        val contentIntent = PendingIntent.getActivity(
            context,
            0,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = Notification.Builder(context, ReminderScheduler.CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(Notification.BigTextStyle().bigText(body))
            .setContentIntent(contentIntent)
            .setAutoCancel(true)
            .build()

        notificationManager.notify(ReminderScheduler.notificationId(), notification)
    }

    private fun readLanguageIsEnglish(context: Context): Boolean {
        val store = Store(context.applicationContext)
        return try {
            store.getMeta("language") == "en"
        } catch (e: Exception) {
            false
        } finally {
            store.close()
        }
    }
}

/** Alarms do not survive a reboot, so reschedule (and refresh widgets) on boot. */
class BootReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent?) {
        if (intent?.action == Intent.ACTION_BOOT_COMPLETED) {
            ReminderScheduler.schedule(context)
            UangKuWidgetProvider.updateAll(context)
        }
    }
}
