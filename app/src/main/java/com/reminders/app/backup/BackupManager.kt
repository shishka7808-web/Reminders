package com.reminders.app.backup

import android.content.ContentValues
import android.content.Context
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import com.reminders.app.data.Reminder
import com.reminders.app.data.RepeatType
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

/**
 * Versioned JSON backup format.
 *
 * Structure:
 * {
 *   "formatVersion": 1,
 *   "exportedAt": <epoch millis>,
 *   "reminders": [ { id, title, triggerAt, isFavorite, repeatType, repeatCount, repeatLeft, createdAt } ]
 * }
 */
object BackupManager {

    const val FORMAT_VERSION = 1
    private const val FILE_PREFIX = "Reminders_Backup_"

    fun buildJson(reminders: List<Reminder>): String {
        val root = JSONObject()
        root.put("formatVersion", FORMAT_VERSION)
        root.put("exportedAt", System.currentTimeMillis())
        val arr = JSONArray()
        for (r in reminders) {
            val o = JSONObject()
            o.put("id", r.id)
            o.put("title", r.title)
            o.put("triggerAt", r.triggerAtEpoch)
            o.put("isFavorite", r.isFavorite)
            o.put("repeatIntervalHours", r.repeatIntervalHours)
            o.put("repeatCount", r.repeatCount)
            o.put("repeatLeft", r.repeatLeft)
            o.put("createdAt", r.createdAtEpoch)
            arr.put(o)
        }
        root.put("reminders", arr)
        return root.toString(2)
    }

    /**
     * Parses and validates a backup JSON string.
     * Throws [BackupParseException] when the format or required fields are invalid.
     */
    fun parse(json: String): List<Reminder> {
        val root = try {
            JSONObject(json)
        } catch (e: Exception) {
            throw BackupParseException("Not a JSON object")
        }
        val version = root.optInt("formatVersion", -1)
        if (version <= 0 || version > FORMAT_VERSION) {
            throw BackupParseException("Unsupported format version: $version")
        }
        val arr = root.optJSONArray("reminders") ?: throw BackupParseException("Missing 'reminders' array")
        val result = mutableListOf<Reminder>()
        for (i in 0 until arr.length()) {
            val o = arr.optJSONObject(i) ?: throw BackupParseException("Invalid reminder entry")
            val id = o.optString("id")
            val title = o.optString("title")
            if (id.isBlank() || title.isBlank()) {
                throw BackupParseException("Reminder missing id or title")
            }
            // Accept both the new "repeatIntervalHours" field and the legacy
            // "repeatType" field ("DAILY" -> 24 hours).
            val interval = if (o.has("repeatIntervalHours")) {
                o.optInt("repeatIntervalHours", 0)
            } else {
                when (runCatching { RepeatType.valueOf(o.optString("repeatType", "NONE")) }.getOrDefault(RepeatType.NONE)) {
                    RepeatType.DAILY -> 24
                    RepeatType.NONE -> 0
                }
            }
            val trigger = o.optLong("triggerAt", 0L)
            val count = o.optInt("repeatCount", 0)
            val left = o.optInt("repeatLeft", 0)
            if (trigger <= 0 || interval < 0 || count < 0 ||
                left < 0 || left > count || (interval == 0 && (count != 0 || left != 0))) {
                throw BackupParseException("Invalid reminder schedule")
            }
            result.add(
                Reminder(
                    id = id,
                    title = title,
                    triggerAtEpoch = trigger,
                    isFavorite = o.optBoolean("isFavorite", false),
                    repeatIntervalHours = interval,
                    repeatCount = count,
                    repeatLeft = left,
                    createdAtEpoch = o.optLong("createdAt", System.currentTimeMillis())
                )
            )
        }
        return result
    }

    /**
     * Exports reminders as a JSON file into the system Downloads folder using
     * MediaStore (no broad storage permission needed on API 29+).
     * Returns the display name of the created file.
     */
    fun exportToDownloads(context: Context, reminders: List<Reminder>): String {
        val json = buildJson(reminders)
        val fileName = "$FILE_PREFIX${java.time.LocalDate.now()}.json"

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val values = ContentValues().apply {
                put(MediaStore.Downloads.DISPLAY_NAME, fileName)
                put(MediaStore.Downloads.MIME_TYPE, "application/json")
                put(MediaStore.Downloads.IS_PENDING, 1)
            }
            val resolver = context.contentResolver
            val collection = MediaStore.Downloads.EXTERNAL_CONTENT_URI
            val uri = resolver.insert(collection, values)
                ?: throw IllegalStateException("Failed to create Downloads entry")
            resolver.openOutputStream(uri)?.use { it.write(json.toByteArray(Charsets.UTF_8)) }
                ?: throw IllegalStateException("Failed to open output stream")
            values.clear()
            values.put(MediaStore.Downloads.IS_PENDING, 0)
            resolver.update(uri, values, null, null)
        } else {
            @Suppress("DEPRECATION")
            val dir = android.os.Environment.getExternalStoragePublicDirectory(
                android.os.Environment.DIRECTORY_DOWNLOADS
            )
            val file = File(dir, fileName)
            file.writeText(json, Charsets.UTF_8)
        }
        return fileName
    }

    class BackupParseException(message: String) : Exception(message)
}
