package com.reminders.app.data

/**
 * A single active reminder stored locally in Room.
 *
 * @param id               Stable unique id (a random UUID string).
 * @param title            User-facing title (never translated).
 * @param triggerAtEpoch   The next scheduled fire time as epoch milliseconds (UTC).
 * @param isFavorite       Whether the reminder is starred.
 * @param repeatIntervalHours Legacy interval in hours, kept for backward compatibility
 *                            with old database rows and old backup files. The repeat
 *                            behaviour is driven by [repeatUnit] + [repeatIntervalCount].
 * @param repeatCount      Total number of repetitions requested by the user (0 when no repeat).
 * @param repeatLeft       How many more times the reminder should fire after the current one.
 * @param createdAtEpoch   Creation timestamp (epoch ms), used for stable ordering.
 * @param listId           The reminder list this reminder belongs to (see [ReminderLists]).
 * @param repeatUnit       One of [RepeatUnit.NONE], [RepeatUnit.HOUR], [RepeatUnit.DAY],
 *                         [RepeatUnit.WEEK], [RepeatUnit.MONTH].
 * @param repeatIntervalCount Interval multiplier: repeat every N [repeatUnit] (1..max).
 * @param repeatAnchorEpoch Anchor timestamp for [RepeatUnit.MONTH] repetition: the day of
 *                         month and the time of day are taken from this timestamp, so a
 *                         clamped occurrence (e.g. Feb 28 for a Jan 31 anchor) never shifts
 *                         the following occurrences (Mar 31, ...). 0 when not repeating.
 */
data class Reminder(
    val id: String,
    val title: String,
    val triggerAtEpoch: Long,
    val isFavorite: Boolean = false,
    val repeatIntervalHours: Int = 0,
    val repeatCount: Int = 0,
    val repeatLeft: Int = 0,
    val createdAtEpoch: Long = System.currentTimeMillis(),
    val listId: String = ReminderLists.SYSTEM_ID,
    val repeatUnit: Int = RepeatUnit.NONE,
    val repeatIntervalCount: Int = 0,
    val repeatAnchorEpoch: Long = 0L
) {
    val repeats: Boolean get() = repeatUnit != RepeatUnit.NONE || repeatIntervalHours > 0
}

/**
 * Repeat units for a reminder series, combined with [Reminder.repeatIntervalCount]
 * ("every N units"). Stored in the database as an Int.
 */
object RepeatUnit {
    /** No repetition. */
    const val NONE = 0

    /** Repeat every N hours. */
    const val HOUR = 1

    /** Repeat every N days. */
    const val DAY = 2

    /** Repeat every N weeks. */
    const val WEEK = 3

    /** Repeat every N months (anchored to the original day of month). */
    const val MONTH = 4

    fun isValid(unit: Int): Boolean = unit in NONE..MONTH

    /** Upper bound of the interval count for the given unit. */
    fun maxCount(unit: Int): Int = when (unit) {
        HOUR -> 24
        DAY -> 31
        WEEK -> 52
        MONTH -> 12
        else -> 1
    }
}

/** Legacy repeat type kept for migration compatibility. */
enum class RepeatType { NONE, DAILY }

/** Russian plural form: 1 час / 2 часа / 5 часов. */
private fun ruPlural(n: Int, one: String, few: String, many: String): String = when {
    n % 10 == 1 && n % 100 != 11 -> one
    n % 10 in 2..4 && n % 100 !in 12..14 -> few
    else -> many
}

/**
 * Human-readable label of a repeat interval, e.g. "Каждый час", "Каждые 2 дня",
 * "Еженедельно", "Каждые 3 месяца", "Every 2 hours". A leftover legacy hour
 * interval (unit NONE but intervalHours > 0) is still described.
 */
fun repeatLabel(unit: Int, count: Int, legacyIntervalHours: Int, locale: java.util.Locale): String {
    val ru = locale.language == "ru"
    val n = count.coerceAtLeast(1)
    return when (unit) {
        RepeatUnit.HOUR -> when {
            n <= 1 -> if (ru) "Каждый час" else "Every hour"
            ru -> "Каждые $n " + ruPlural(n, "час", "часа", "часов")
            else -> "Every $n hour" + if (n > 1) "s" else ""
        }
        RepeatUnit.DAY -> when {
            n <= 1 -> if (ru) "Ежедневно" else "Daily"
            ru -> "Каждые $n " + ruPlural(n, "день", "дня", "дней")
            else -> "Every $n day" + if (n > 1) "s" else ""
        }
        RepeatUnit.WEEK -> when {
            n <= 1 -> if (ru) "Еженедельно" else "Weekly"
            ru -> "Каждые $n " + ruPlural(n, "неделя", "недели", "недель")
            else -> "Every $n week" + if (n > 1) "s" else ""
        }
        RepeatUnit.MONTH -> when {
            n <= 1 -> if (ru) "Ежемесячно" else "Monthly"
            ru -> "Каждые $n " + ruPlural(n, "месяц", "месяца", "месяцев")
            else -> "Every $n month" + if (n > 1) "s" else ""
        }
        else -> legacyIntervalLabel(legacyIntervalHours, ru)
    }
}

/** Legacy helper: hour-based interval label (old rows / old backup files). */
private fun legacyIntervalLabel(intervalHours: Int, ru: Boolean): String {
    if (intervalHours <= 0) return ""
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