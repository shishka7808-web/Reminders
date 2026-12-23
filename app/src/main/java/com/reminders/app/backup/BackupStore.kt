package com.reminders.app.backup

import android.content.Context
import android.os.Environment
import com.reminders.app.data.Reminder
import java.io.File
import java.io.FileOutputStream
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale

internal object BackupStore {
    private const val DIR = "Reminders_Backups"
    private const val AUTO = "Reminders_Auto_Backup.json"
    private val formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd_HH-mm", Locale.ROOT)
    private val lock = Any()

    fun save(context: Context, reminders: List<Reminder>, automatic: Boolean): String = synchronized(lock) {
        val directory = directory(context)
        val timestamp = LocalDateTime.now().format(formatter)
        var target = File(directory, if (automatic) AUTO else "Reminders_Manual_Backup_$timestamp.json")
        var suffix = 1
        if (!automatic) while (target.exists()) target = File(directory, "Reminders_Manual_Backup_$timestamp-${suffix++}.json")
        val temporary = File(directory, ".${target.name}.tmp-${Thread.currentThread().id}")
        try {
            FileOutputStream(temporary).use { stream ->
                stream.write(BackupManager.buildJson(reminders).toByteArray(Charsets.UTF_8))
                stream.fd.sync()
            }
            if (!temporary.renameTo(target)) throw IllegalStateException("Cannot replace backup")
            target.absolutePath
        } finally { if (temporary.exists()) temporary.delete() }
    }

    private fun directory(context: Context): File {
        val base = context.getExternalFilesDir(Environment.DIRECTORY_DOCUMENTS) ?: context.filesDir
        val directory = File(base, DIR)
        if (!directory.exists() && !directory.mkdirs() && !directory.isDirectory) throw IllegalStateException("Cannot create backup directory")
        if (!directory.isDirectory) throw IllegalStateException("Backup path is not a directory")
        return directory
    }
}
