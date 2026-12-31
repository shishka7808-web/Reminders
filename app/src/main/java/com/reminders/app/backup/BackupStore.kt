package com.reminders.app.backup

import android.content.ContentValues
import android.content.Context
import android.net.Uri
import android.os.Environment
import android.provider.MediaStore
import com.reminders.app.data.Reminder
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale

/**
 * Writes backup files into the single public folder used by both the automatic
 * daily backup and the manual export:
 *
 *     Internal storage → Documents → Напоминания   (Documents/Напоминания)
 *
 * The folder is created on demand through MediaStore with RELATIVE_PATH, which is
 * the Scoped Storage way of writing into a public directory: no runtime or
 * "all files" permission is required, the folder is auto-created, and the files
 * are visible to the user in any regular file manager. Android/data is never
 * used for user backups.
 */
object BackupStore {

    /** Public folder for all backups (relative to the primary shared storage). */
    val RELATIVE_PATH = "${Environment.DIRECTORY_DOCUMENTS}/Напоминания"

    private val formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd_HH-mm-ss", Locale.ROOT)
    private val lock = Any()

    /** Where a saved backup ended up. */
    data class SavedBackup(
        val fileName: String,
        val relativePath: String,
        val uri: Uri
    )

    /**
     * Saves [json] as a new uniquely named file in [RELATIVE_PATH]. Automatic and
     * manual backups get distinguishable names (Reminders_Auto_... /
     * Reminders_Manual_...) with the creation date and time; existing files are
     * never overwritten. Old backups are never deleted.
     */
    fun save(context: Context, json: String, automatic: Boolean): SavedBackup = synchronized(lock) {
        val kind = if (automatic) "Auto" else "Manual"
        val stamp = LocalDateTime.now().format(formatter)
        val fileName = uniqueFileName(context, "Reminders_${kind}_$stamp.json")

        val values = ContentValues().apply {
            put(MediaStore.MediaColumns.DISPLAY_NAME, fileName)
            put(MediaStore.MediaColumns.MIME_TYPE, "application/json")
            put(MediaStore.MediaColumns.RELATIVE_PATH, RELATIVE_PATH)
            put(MediaStore.MediaColumns.IS_PENDING, 1)
        }
        val collection = MediaStore.Files.getContentUri("external")
        val uri = context.contentResolver.insert(collection, values)
            ?: throw IllegalStateException("MediaStore rejected the backup file")
        try {
            context.contentResolver.openOutputStream(uri)?.use { stream ->
                stream.write(json.toByteArray(Charsets.UTF_8))
                stream.flush()
            } ?: throw IllegalStateException("Cannot open the backup file for writing")
            values.clear()
            values.put(MediaStore.MediaColumns.IS_PENDING, 0)
            context.contentResolver.update(uri, values, null, null)
        } catch (e: Exception) {
            // Never leave a half-written pending file behind.
            runCatching { context.contentResolver.delete(uri, null, null) }
            throw e
        }
        SavedBackup(fileName = fileName, relativePath = RELATIVE_PATH, uri = uri)
    }

    /** Returns a name that does not collide with an existing backup in the folder. */
    private fun uniqueFileName(context: Context, name: String): String {
        var candidate = name
        var suffix = 1
        while (fileExists(context, candidate)) {
            candidate = name.removeSuffix(".json") + "-${suffix++}.json"
        }
        return candidate
    }

    private fun fileExists(context: Context, fileName: String): Boolean {
        val collection = MediaStore.Files.getContentUri("external")
        val selection = "${MediaStore.MediaColumns.RELATIVE_PATH} = ? AND ${MediaStore.MediaColumns.DISPLAY_NAME} = ?"
        return runCatching {
            context.contentResolver.query(
                collection,
                arrayOf(MediaStore.MediaColumns._ID),
                selection,
                arrayOf(RELATIVE_PATH, fileName),
                null
            )?.use { cursor -> cursor.count > 0 } ?: false
        }.getOrDefault(false)
    }
}