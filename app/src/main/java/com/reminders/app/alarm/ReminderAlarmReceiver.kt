package com.reminders.app.alarm

import android.app.NotificationManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log
import com.reminders.app.RemindersApplication
import com.reminders.app.R
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/**
 * Fired by AlarmManager when a reminder is due. Shows the notification for the
 * specific reminder occurrence. If the reminder was deleted, advanced, or
 * modified in the meantime, the alarm is ignored (no notification is shown).
 *
 * The delivery chain is fully independent of any Activity, ViewModel, or the
 * app's UI coroutine scope: the receiver keeps itself alive with [goAsync] until
 * the Room read and [NotificationManager.notify] complete, so a reminder fires
 * even when the screen is off, the device is in Doze, or the process was started
 * cold by the alarm itself.
 */
class ReminderAlarmReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val id = intent.getStringExtra(ReminderScheduler.EXTRA_REMINDER_ID) ?: return
        val occurrenceAt = intent.getLongExtra(ReminderScheduler.EXTRA_OCCURRENCE_AT, 0L)
        val app = context.applicationContext as RemindersApplication
        val result = goAsync()
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

        scope.launch {
            try {
                val reminder = app.reminderRepository.getById(id)
                if (reminder == null) return@launch

                // Guard against stale alarms: the current occurrence must still match
                // the one that was scheduled (i.e. the reminder wasn't completed,
                // advanced, or edited to a different time in the meantime).
                val scheduled = reminder.triggerAtEpoch
                if (scheduled != occurrenceAt) return@launch

                // Do NOT drop a delayed alarm. In Doze / with an inexact fallback the
                // alarm can fire minutes or even hours after the requested time, and
                // the user must still get the notification. Only a fire that happens
                // *before* the scheduled time is impossible and can be ignored.
                val now = System.currentTimeMillis()
                if (scheduled > now + TOLERANCE_MS) {
                    return@launch
                }

                val soundUri = app.settingsRepository.getSoundSnapshot()
                    .takeIf { it.isNotBlank() }
                    ?.let { android.net.Uri.parse(it) }

                val helper = NotificationHelper(context)
                val notification = helper.buildNotification(
                    title = reminder.title,
                    body = context.getString(R.string.notification_body),
                    reminderId = reminder.id,
                    occurrenceAt = scheduled,
                    soundUri = soundUri
                )

                val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
                nm.notify(id, 0, notification)
            } catch (t: Throwable) {
                // Never let an unexpected failure (e.g. a malformed sound URI) kill
                // the receiver silently; log it so the delivery chain can be traced.
                Log.e(TAG, "Failed to deliver reminder notification", t)
            } finally {
                result.finish()
            }
        }
    }

    companion object {
        private const val TAG = "ReminderAlarmReceiver"
        private const val TOLERANCE_MS = 60_000L
    }
}
