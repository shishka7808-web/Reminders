package com.reminders.app.backup

import android.content.Context
import android.util.Log
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.reminders.app.RemindersApplication
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class AutomaticBackupWorker(context: Context, params: WorkerParameters) :
    CoroutineWorker(context, params) {
    override suspend fun doWork(): Result = withContext(Dispatchers.IO) {
        val app = RemindersApplication.from(applicationContext)
        try {
            BackupStore.save(app, app.reminderRepository.getAll(), automatic = true)
            Result.success()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w("AutomaticBackup", "Backup failed", e)
            if (runAttemptCount < 3) Result.retry() else Result.failure()
        }
    }
}

