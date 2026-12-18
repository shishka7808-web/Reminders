package com.reminders.app.alarm

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.reminders.app.RemindersApplication
import com.reminders.app.data.ReminderRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/**
 * Handles the "Complete" action pressed on a notification.
 *
 * Completes exactly the occurrence the notification refers to (guarded by its
 * timestamp), dismisses the notification, schedules the next occurrence if any,
 * and refreshes the widget. Idempotent: a second press for an already-advanced
 * or deleted reminder is ignored.
 */
class NotificationActionReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != NotificationHelper.ACTION_COMPLETE) return
        val id = intent.getStringExtra(NotificationHelper.EXTRA_REMINDER_ID) ?: return
        val occurrenceAt = intent.getLongExtra(NotificationHelper.EXTRA_OCCURRENCE_AT, 0L)

        val app = context.applicationContext as RemindersApplication
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
        val result = goAsync()

        scope.launch {
            try {
                val action = app.reminderRepository.complete(id, occurrenceAt)

                when (action) {
                    is ReminderRepository.ActionResult.NotFound,
                    is ReminderRepository.ActionResult.Stale -> {
                        // A newer occurrence may already be showing under this id.
                    }
                    is ReminderRepository.ActionResult.Completed -> {
                        val nm = app.getSystemService(Context.NOTIFICATION_SERVICE) as android.app.NotificationManager
                        nm.cancel(id, 0)
                        val next = action.nextReminder
                        if (next != null) {
                            ReminderScheduler.schedule(context, next)
                        } else {
                            // Series finished or one-shot: ensure no alarm remains.
                            ReminderScheduler.cancel(context, id)
                        }
                        app.refreshWidget()
                    }
                }
            } finally {
                result.finish()
            }
        }
    }
}
