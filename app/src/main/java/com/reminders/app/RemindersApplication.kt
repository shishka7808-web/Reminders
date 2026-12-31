package com.reminders.app

import android.app.Application
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import com.reminders.app.alarm.NotificationHelper
import com.reminders.app.backup.AutomaticBackupScheduler
import com.reminders.app.data.ReminderRepository
import com.reminders.app.data.ReminderListRepository
import com.reminders.app.data.ReminderLists
import com.reminders.app.data.SettingsRepository
import com.reminders.app.data.db.RemindersDatabase
import com.reminders.app.widget.RemindersWidgetProvider
import com.reminders.app.widget.RemindersWidgetService
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.launch

/**
 * Application entry point. Owns the singletons shared by activities, receivers
 * and the widget: the database, repositories, and widget refresh logic.
 */
class RemindersApplication : Application() {

    val applicationScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    /**
     * Single-shot signals delivered when the widget's "+" button is tapped while
     * the activity is already running. [MainActivity.onNewIntent] emits into it;
     * [com.reminders.app.ui.AppRoot] collects to open the create sheet.
     */
    val createRequestChannel = Channel<Unit>(Channel.BUFFERED)
    val editRequestChannel = Channel<String>(Channel.BUFFERED)

    val reminderRepository: ReminderRepository by lazy {
        ReminderRepository(
            dao = RemindersDatabase.getInstance(this).reminderDao(),
            onDataChanged = { refreshWidget() }
        )
    }

    val reminderListRepository: ReminderListRepository by lazy {
        ReminderListRepository(
            listDao = RemindersDatabase.getInstance(this).reminderListDao(),
            reminderDao = RemindersDatabase.getInstance(this).reminderDao(),
            onDataChanged = { refreshWidget() }
        )
    }

    val settingsRepository: SettingsRepository by lazy {
        SettingsRepository(this)
    }

    override fun onCreate() {
        super.onCreate()
        NotificationHelper(this).createChannel()
        AutomaticBackupScheduler.schedule(this)
        // Idempotent startup repair: create the protected main list on a fresh
        // install and point the selected list back to it if the stored one no
        // longer exists (e.g. after restoring an old backup). Neither step ever
        // duplicates the system list.
        applicationScope.launch {
            runCatching {
                reminderListRepository.ensureSystemList()
                val selected = settingsRepository.getSelectedListIdSnapshot()
                if (reminderListRepository.getById(selected) == null) {
                    settingsRepository.setSelectedListId(ReminderLists.SYSTEM_ID)
                }
            }
        }
    }

    /** Updates all instances of the app widget. Safe to call from any thread. */
    fun refreshWidget() {
        applicationScope.launch {
            try {
                val manager = AppWidgetManager.getInstance(this@RemindersApplication)
                val component = ComponentName(this@RemindersApplication, RemindersWidgetProvider::class.java)
                val ids = manager.getAppWidgetIds(component)
                if (ids.isNotEmpty()) {
                    RemindersWidgetProvider.updateAll(this@RemindersApplication)
                    RemindersWidgetService.requestRefresh(this@RemindersApplication)
                }
            } catch (_: Exception) {
                // Widget may not be placed; nothing to update.
            }
        }
    }

    companion object {
        fun from(context: Context): RemindersApplication =
            context.applicationContext as RemindersApplication
    }
}
