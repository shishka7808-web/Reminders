package com.reminders.app.backup

import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.reminders.app.MainActivity
import com.reminders.app.R
import com.reminders.app.alarm.NotificationHelper
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Creates the automatic daily backup into Documents/Напоминания through the same
 * pipeline as the manual export. The schedule itself is a unique periodic
 * WorkManager task (KEEP policy), so it survives app and device restarts and is
 * never duplicated. When a backup cannot be created, the user gets a clear
 * notification instead of a silent failure.
 */
class AutomaticBackupWorker(context: Context, params: WorkerParameters) :
    CoroutineWorker(context, params) {

    override suspend fun doWork(): Result = withContext(Dispatchers.IO) {
        try {
            BackupExporter.export(applicationContext, automatic = true)
            Result.success()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(TAG, "Automatic backup failed", e)
            if (runAttemptCount < MAX_ATTEMPTS) {
                Result.retry()
            } else {
                // Retries exhausted: give the user a clear message.
                notifyBackupFailed()
                Result.failure()
            }
        }
    }

    private fun notifyBackupFailed() {
        val openApp = PendingIntent.getActivity(
            applicationContext,
            0,
            Intent(applicationContext, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val notification = NotificationCompat.Builder(applicationContext, NotificationHelper.CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(applicationContext.getString(R.string.backup_failed_title))
            .setContentText(applicationContext.getString(R.string.backup_failed_message))
            .setStyle(
                NotificationCompat.BigTextStyle()
                    .bigText(applicationContext.getString(R.string.backup_failed_message))
            )
            .setAutoCancel(true)
            .setContentIntent(openApp)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .build()
        val manager = applicationContext.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        manager.notify(FAILURE_NOTIFICATION_ID, notification)
    }

    companion object {
        private const val TAG = "AutomaticBackup"
        private const val MAX_ATTEMPTS = 3
        private const val FAILURE_NOTIFICATION_ID = 9910
    }
}