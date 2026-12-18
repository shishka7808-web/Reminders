package com.reminders.app.widget

import com.reminders.app.RemindersApplication
import com.reminders.app.alarm.ReminderScheduler
import com.reminders.app.data.Reminder
import com.reminders.app.data.ReminderRepository

/**
 * Mutations triggered from widget actions. These run in the app process and
 * reuse the app's existing completion/favorite logic so the result is identical
 * to completing in the app or from a notification.
 */
object WidgetMutator {

    /** Completes the current occurrence; returns the reminder to re-schedule, if any. */
    suspend fun complete(app: RemindersApplication, id: String, occurrenceAt: Long): Reminder? {
        val action = app.reminderRepository.complete(id, occurrenceAt)
        if (action is ReminderRepository.ActionResult.Completed) {
            val nm = app.getSystemService(android.content.Context.NOTIFICATION_SERVICE) as android.app.NotificationManager
            nm.cancel(id, 0)
            val next = action.nextReminder
            if (next != null) {
                ReminderScheduler.schedule(app, next)
            } else {
                ReminderScheduler.cancel(app, id)
            }
            return next
        }
        return null
    }

    /** Toggles the favorite state of a reminder. */
    suspend fun toggleFavorite(app: RemindersApplication, id: String) {
        val r = app.reminderRepository.getById(id) ?: return
        app.reminderRepository.setFavorite(id, !r.isFavorite)
    }
}
