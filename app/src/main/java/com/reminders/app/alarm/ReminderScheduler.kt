package com.reminders.app.alarm

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import android.net.Uri
import com.reminders.app.data.Reminder

/**
 * Schedules exact alarms for reminders using [AlarmManager].
 *
 * The [PendingIntent] request code is derived from the reminder id and is reused
 * for every occurrence, so scheduling a new occurrence automatically replaces the
 * previous one (with FLAG_UPDATE_CURRENT) and cancelling is always possible.
 * Each alarm intent also carries the specific occurrence timestamp so receivers
 * can guard against stale deliveries.
 */
object ReminderScheduler {

    private const val ACTION_FIRE = "com.reminders.app.action.FIRE_REMINDER"
    const val EXTRA_REMINDER_ID = "extra_reminder_id"
    const val EXTRA_OCCURRENCE_AT = "extra_occurrence_at"

    fun schedule(context: Context, reminder: Reminder) {
        val am = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        cancelLegacy(context, am, reminder.id)
        val pending = firePendingIntent(context, reminder.id, reminder.triggerAtEpoch)
        if (canScheduleExact(context)) {
            try {
                am.setExactAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    reminder.triggerAtEpoch,
                    pending
                )
                return
            } catch (_: SecurityException) {
                // Fall through to the inexact path below.
            }
        }
        am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, reminder.triggerAtEpoch, pending)
    }

    fun cancel(context: Context, id: String) {
        val am = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        cancelLegacy(context, am, id)
        am.cancel(firePendingIntent(context, id, 0L))
    }

    private fun cancelLegacy(context: Context, am: AlarmManager, id: String) {
        val intent = Intent(context, ReminderAlarmReceiver::class.java).apply { action = ACTION_FIRE }
        val pending = PendingIntent.getBroadcast(context, id.hashCode(), intent,
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE)
        if (pending != null) {
            am.cancel(pending)
            pending.cancel()
        }
    }

    /** True when the app can use exact alarms (special access granted or pre-Android 12). */
    fun canScheduleExact(context: Context): Boolean {
        val am = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            am.canScheduleExactAlarms()
        } else {
            true
        }
    }

    /** Cancels a previously shown notification for this reminder occurrence. */
    fun cancelNotification(context: Context, id: String) {
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as android.app.NotificationManager
        nm.cancel(id, 0)
        nm.cancel(notificationId(id)) // notification created by older versions
    }

    fun firePendingIntent(context: Context, id: String, occurrenceAt: Long): PendingIntent {
        val intent = Intent(context, ReminderAlarmReceiver::class.java).apply {
            action = ACTION_FIRE
            data = Uri.Builder().scheme("reminder").authority("alarm").appendPath(id).build()
            putExtra(EXTRA_REMINDER_ID, id)
            putExtra(EXTRA_OCCURRENCE_AT, occurrenceAt)
        }
        val requestCode = id.hashCode()
        return PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    /** Stable notification id derived from the reminder id (same id reused per occurrence). */
    fun notificationId(id: String): Int = id.hashCode()
}
