package com.reminders.app.backup

import android.content.Context
import com.reminders.app.RemindersApplication
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Single export pipeline shared by the manual export (settings screen) and the
 * automatic daily backup (WorkManager), so both produce identical data in the
 * identical format and save it into the same public folder
 * (Documents/Напоминания).
 */
object BackupExporter {

    suspend fun export(context: Context, automatic: Boolean): BackupStore.SavedBackup =
        withContext(Dispatchers.IO) {
            val app = RemindersApplication.from(context)
            val data = BackupManager.BackupData(
                lists = app.reminderListRepository.getAll(),
                reminders = app.reminderRepository.getAll(),
                completed = app.reminderRepository.getCompleted()
            )
            val json = BackupManager.buildJson(data)
            BackupStore.save(context, json, automatic)
        }
}