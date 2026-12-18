package com.reminders.app.data

/**
 * A single active reminder stored locally in Room.
 *
 * @param id               Stable unique id (a random UUID string).
 * @param title            User-facing title (never translated).
 * @param triggerAtEpoch   The next scheduled fire time as epoch milliseconds (UTC).
 * @param isFavorite       Whether the reminder is starred.
 * @param repeatIntervalHours Repetition interval in hours: 0 = no repeat, 1 = hourly,
 *                            2 = every 2 hours, 24 = daily, etc. Any value >= 1 is valid.
 * @param repeatCount      Total number of repetitions requested by the user (0 when no repeat).
 * @param repeatLeft       How many more times the reminder should fire after the current one.
 * @param createdAtEpoch   Creation timestamp (epoch ms), used for stable ordering.
 */
data class Reminder(
    val id: String,
    val title: String,
    val triggerAtEpoch: Long,
    val isFavorite: Boolean = false,
    val repeatIntervalHours: Int = 0,
    val repeatCount: Int = 0,
    val repeatLeft: Int = 0,
    val createdAtEpoch: Long = System.currentTimeMillis()
) {
    val repeats: Boolean get() = repeatIntervalHours > 0
}

/** Legacy repeat type kept for migration compatibility. */
enum class RepeatType { NONE, DAILY }

/** Converts a repeat interval in hours to a human-readable label key (resolved in UI). */
fun repeatIntervalLabel(intervalHours: Int, locale: java.util.Locale): String {
    if (intervalHours <= 0) return ""
    val ru = locale.language == "ru"
    return when {
        intervalHours == 1 -> if (ru) "Каждый час" else "Every hour"
        intervalHours == 24 -> if (ru) "Ежедневно" else "Daily"
        intervalHours < 24 -> if (ru) "Каждые $intervalHours ч" else "Every $intervalHours h"
        intervalHours % 24 == 0 -> {
            val days = intervalHours / 24
            if (ru) "Каждые $days дн." else "Every $days days"
        }
        else -> if (ru) "Каждые $intervalHours ч" else "Every $intervalHours h"
    }
}
