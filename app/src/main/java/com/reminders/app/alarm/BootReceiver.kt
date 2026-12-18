package com.reminders.app.alarm

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.reminders.app.RemindersApplication
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/**
 * Restores the alarm schedule after device reboot, app update, time change or
 * timezone change or exact-alarm access grant. Overdue occurrences are restored
 * too, so AlarmManager can deliver them as soon as possible.
 */
class BootReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val allowed = when (intent.action) {
            Intent.ACTION_BOOT_COMPLETED,
            Intent.ACTION_MY_PACKAGE_REPLACED,
            Intent.ACTION_TIME_CHANGED,
            Intent.ACTION_TIMEZONE_CHANGED,
            "android.app.action.SCHEDULE_EXACT_ALARM_PERMISSION_STATE_CHANGED" -> true
            else -> false
        }
        if (!allowed) return

        val app = context.applicationContext as RemindersApplication
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
        val result = goAsync()
        scope.launch {
            try {
                app.reminderRepository.getAll()
                    .forEach { ReminderScheduler.schedule(context, it) }
            } finally {
                result.finish()
            }
        }
    }
}
