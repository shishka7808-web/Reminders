package com.reminders.app.backup

import com.reminders.app.data.CompletedReminder
import com.reminders.app.data.Reminder
import com.reminders.app.data.ReminderList
import com.reminders.app.data.ReminderLists
import com.reminders.app.data.RepeatUnit
import com.reminders.app.data.RepeatType
import org.json.JSONArray
import org.json.JSONObject

/**
 * Versioned JSON backup format.
 *
 * Version 2 structure:
 * {
 *   "formatVersion": 2,
 *   "exportedAt": <epoch millis>,
 *   "lists":     [ { id, name, nameColor, icon, isSystem, createdAt } ],
 *   "reminders": [ { id, title, triggerAt, isFavorite, repeatIntervalHours,
 *                    repeatCount, repeatLeft, createdAt, listId, repeatUnit,
 *                    repeatIntervalCount, repeatAnchorEpoch } ],
 *   "completed": [ { id, title, triggerAt, completedAt, isFavorite, createdAt, listId } ]
 * }
 *
 * Version 1 (legacy) contained only a "reminders" array without list links or
 * repeat units; such files are still accepted and their reminders are attached
 * to the main system list with the legacy interval mapped onto the current
 * unit model. Files written by intermediate builds (repeatMode field) are
 * accepted as well. The [FORMAT_VERSION] constant drives future migrations.
 */
object BackupManager {

    /** Current format version written by this app build. */
    const val FORMAT_VERSION = 2

    /** Everything stored in a backup file. */
    data class BackupData(
        val lists: List<ReminderList> = emptyList(),
        val reminders: List<Reminder> = emptyList(),
        val completed: List<CompletedReminder> = emptyList()
    )

    fun buildJson(data: BackupData): String {
        val root = JSONObject()
        root.put("formatVersion", FORMAT_VERSION)
        root.put("exportedAt", System.currentTimeMillis())

        val lists = JSONArray()
        for (l in data.lists) {
            val o = JSONObject()
            o.put("id", l.id)
            o.put("name", l.name)
            o.put("nameColor", l.nameColorArgb)
            o.put("icon", l.iconKey)
            o.put("isSystem", l.isSystem)
            o.put("createdAt", l.createdAtEpoch)
            lists.put(o)
        }
        root.put("lists", lists)

        val reminders = JSONArray()
        for (r in data.reminders) {
            val o = JSONObject()
            o.put("id", r.id)
            o.put("title", r.title)
            o.put("triggerAt", r.triggerAtEpoch)
            o.put("isFavorite", r.isFavorite)
            o.put("repeatIntervalHours", r.repeatIntervalHours)
            o.put("repeatCount", r.repeatCount)
            o.put("repeatLeft", r.repeatLeft)
            o.put("createdAt", r.createdAtEpoch)
            o.put("listId", r.listId)
            o.put("repeatUnit", r.repeatUnit)
            o.put("repeatIntervalCount", r.repeatIntervalCount)
            o.put("repeatAnchorEpoch", r.repeatAnchorEpoch)
            reminders.put(o)
        }
        root.put("reminders", reminders)

        val completed = JSONArray()
        for (c in data.completed) {
            val o = JSONObject()
            o.put("id", c.id)
            o.put("title", c.title)
            o.put("triggerAt", c.triggerAtEpoch)
            o.put("completedAt", c.completedAtEpoch)
            o.put("isFavorite", c.isFavorite)
            o.put("createdAt", c.createdAtEpoch)
            o.put("listId", c.listId)
            completed.put(o)
        }
        root.put("completed", completed)

        return root.toString(2)
    }

    /**
     * Parses and validates a backup JSON string.
     * Throws [BackupParseException] when the format or required fields are invalid.
     *
     * The whole file is validated before any data is restored, and list references
     * are checked against the lists contained in the file, so a corrupt or
     * unsuitable file can never destroy the current data or produce reminders
     * detached from their lists.
     */
    fun parse(json: String): BackupData {
        val root = try {
            JSONObject(json)
        } catch (e: Exception) {
            throw BackupParseException("Not a JSON object")
        }
        val version = root.optInt("formatVersion", -1)
        if (version <= 0 || version > FORMAT_VERSION) {
            throw BackupParseException("Unsupported format version: $version")
        }

        // ---- Lists ----
        val lists = mutableListOf<ReminderList>()
        val knownListIds = mutableSetOf(ReminderLists.SYSTEM_ID)
        root.optJSONArray("lists")?.let { listsArr ->
            for (i in 0 until listsArr.length()) {
                val o = listsArr.optJSONObject(i) ?: throw BackupParseException("Invalid list entry")
                val id = o.optString("id")
                if (id.isBlank()) throw BackupParseException("List missing id")
                val isSystem = o.optBoolean("isSystem", false)
                val name = o.optString("name")
                if (!isSystem && name.isBlank()) throw BackupParseException("List missing name")
                val icon = o.optString("icon").takeIf { it.isNotBlank() } ?: com.reminders.app.data.ListIcons.DEFAULT_KEY
                if (!com.reminders.app.data.ListIcons.isValid(icon)) {
                    throw BackupParseException("Unknown list icon: $icon")
                }
                lists.add(
                    ReminderList(
                        id = id,
                        name = name.ifBlank { ReminderLists.SYSTEM_NAME },
                        nameColorArgb = o.optLong("nameColor", 0L),
                        iconKey = icon,
                        isSystem = isSystem,
                        createdAtEpoch = o.optLong("createdAt", System.currentTimeMillis())
                    )
                )
                knownListIds.add(id)
            }
        }

        // ---- Active reminders ----
        val arr = root.optJSONArray("reminders") ?: throw BackupParseException("Missing 'reminders' array")
        val reminders = mutableListOf<Reminder>()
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
            if (trigger <= 0 || interval < 0 || count < 0 || left < 0 || left > count) {
                throw BackupParseException("Invalid reminder schedule")
            }

            // Repeat unit: current files carry repeatUnit/repeatIntervalCount;
            // intermediate builds carried repeatMode; version 1 files carried only
            // the legacy hour interval. All three shapes are accepted.
            val unit: Int
            val intervalCount: Int
            val anchor: Long
            if (o.has("repeatUnit")) {
                unit = o.optInt("repeatUnit", RepeatUnit.NONE)
                if (!RepeatUnit.isValid(unit)) throw BackupParseException("Invalid repeat unit")
                intervalCount = o.optInt("repeatIntervalCount", 1)
                anchor = o.optLong("repeatAnchorEpoch", 0L).coerceAtLeast(0L)
                if (unit != RepeatUnit.NONE && intervalCount < 1) {
                    throw BackupParseException("Invalid repeat interval count")
                }
            } else if (o.has("repeatMode")) {
                val mode = o.optInt("repeatMode", RepeatUnit.NONE)
                unit = when (mode) {
                    1 -> RepeatUnit.DAY
                    2 -> RepeatUnit.WEEK
                    3 -> RepeatUnit.MONTH
                    else -> if (interval > 0) RepeatUnit.HOUR else RepeatUnit.NONE
                }
                intervalCount = if (unit == RepeatUnit.NONE) 0 else 1
                anchor = o.optLong("repeatAnchorEpoch", 0L).coerceAtLeast(0L)
            } else {
                unit = if (interval > 0) RepeatUnit.HOUR else RepeatUnit.NONE
                intervalCount = if (interval > 0) interval else 0
                anchor = trigger
            }
            val repeating = unit != RepeatUnit.NONE || interval > 0
            if (!repeating && (count != 0 || left != 0)) {
                throw BackupParseException("Invalid reminder schedule")
            }

            val listId = o.optString("listId").takeIf { it.isNotBlank() } ?: ReminderLists.SYSTEM_ID
            if (listId !in knownListIds) {
                throw BackupParseException("Reminder references an unknown list")
            }

            reminders.add(
                Reminder(
                    id = id,
                    title = title,
                    triggerAtEpoch = trigger,
                    isFavorite = o.optBoolean("isFavorite", false),
                    repeatIntervalHours = interval,
                    repeatCount = count,
                    repeatLeft = left,
                    createdAtEpoch = o.optLong("createdAt", System.currentTimeMillis()),
                    listId = listId,
                    repeatUnit = unit,
                    repeatIntervalCount = intervalCount,
                    // A monthly series without a stored anchor falls back to its
                    // current trigger date so the day of month is still preserved.
                    repeatAnchorEpoch = if (unit == RepeatUnit.MONTH && anchor <= 0L) trigger else anchor
                )
            )
        }

        // ---- Completed occurrences ----
        val completed = mutableListOf<CompletedReminder>()
        root.optJSONArray("completed")?.let { completedArr ->
            for (i in 0 until completedArr.length()) {
                val o = completedArr.optJSONObject(i) ?: throw BackupParseException("Invalid completed entry")
                val id = o.optString("id")
                val title = o.optString("title")
                if (id.isBlank() || title.isBlank()) {
                    throw BackupParseException("Completed reminder missing id or title")
                }
                val trigger = o.optLong("triggerAt", 0L)
                val completedAt = o.optLong("completedAt", 0L)
                if (trigger <= 0 || completedAt <= 0) {
                    throw BackupParseException("Invalid completed schedule")
                }
                val listId = o.optString("listId").takeIf { it.isNotBlank() } ?: ReminderLists.SYSTEM_ID
                if (listId !in knownListIds) {
                    throw BackupParseException("Completed reminder references an unknown list")
                }
                completed.add(
                    CompletedReminder(
                        id = id,
                        title = title,
                        triggerAtEpoch = trigger,
                        completedAtEpoch = completedAt,
                        isFavorite = o.optBoolean("isFavorite", false),
                        createdAtEpoch = o.optLong("createdAt", System.currentTimeMillis()),
                        listId = listId
                    )
                )
            }
        }

        return BackupData(lists = lists, reminders = reminders, completed = completed)
    }

    class BackupParseException(message: String) : Exception(message)
}
