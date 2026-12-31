package com.reminders.app.data

import java.time.Instant
import java.time.YearMonth
import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.temporal.ChronoUnit

/**
 * Computes the next occurrence of a repeating reminder.
 *
 * Hour/day/week repetitions advance from the current occurrence and keep the local
 * wall-clock time across daylight-saving changes (hours advance in real time).
 * Month repetitions are anchored to the original reminder date
 * ([Reminder.repeatAnchorEpoch]): the day of month never drifts, so a reminder
 * anchored on the 31st fires on Feb 28/29 (clamped to the last day of the short
 * month, leap years included) and then again on Mar 31, Apr 30, May 31, ...
 * Multi-month repeats ("every N months") step by N anchored months with the same
 * clamping. The anchor is stored per reminder row, so changing the repetition of
 * one reminder never affects any other reminder.
 */
object RepeatCalculator {

    private const val HOUR_MS = 60L * 60L * 1000L

    /**
     * Returns the epoch millis of the next occurrence strictly after [currentEpoch],
     * or null when the reminder does not repeat.
     */
    fun nextOccurrence(
        unit: Int,
        count: Int,
        currentEpoch: Long,
        anchorEpoch: Long,
        legacyIntervalHours: Int,
        zone: ZoneId = ZoneId.systemDefault()
    ): Long? {
        val n = count.coerceAtLeast(1)
        return when (unit) {
            RepeatUnit.HOUR -> zoned(currentEpoch, zone).plus(n.toLong(), ChronoUnit.HOURS).toInstant().toEpochMilli()
            RepeatUnit.DAY -> zoned(currentEpoch, zone).plus(n.toLong(), ChronoUnit.DAYS).toInstant().toEpochMilli()
            RepeatUnit.WEEK -> zoned(currentEpoch, zone).plus(n.toLong(), ChronoUnit.WEEKS).toInstant().toEpochMilli()
            RepeatUnit.MONTH -> nextMonthly(anchorEpoch, currentEpoch, n, zone)
            // Legacy hour-based intervals (old rows/backups): advance by the interval.
            else -> if (legacyIntervalHours > 0) currentEpoch + legacyIntervalHours * HOUR_MS else null
        }
    }

    /**
     * Next monthly occurrence anchored to [anchorEpoch]'s day of month and time,
     * stepping by [countMonths] anchored months. Short months clamp to their last
     * day (Jan 31 -> Feb 28/29) while the anchor day itself is preserved for the
     * following months (-> Mar 31), so a temporary shift in a short month never
     * changes the date of subsequent repetitions.
     */
    private fun nextMonthly(anchorEpoch: Long, currentEpoch: Long, countMonths: Int, zone: ZoneId): Long {
        val current = zoned(currentEpoch, zone)
        val anchor = if (anchorEpoch > 0) zoned(anchorEpoch, zone) else current
        val anchorDay = anchor.dayOfMonth
        val time = anchor.toLocalTime()
        var yearMonth = YearMonth.from(current.toLocalDate()).plusMonths(countMonths.toLong())
        // Any day of a later month is after `current`, so this normally returns on
        // the first iteration; the bound is just a safety net.
        repeat(24) {
            val day = minOf(anchorDay, yearMonth.lengthOfMonth())
            val candidate = yearMonth.atDay(day).atTime(time).atZone(zone)
            if (candidate.isAfter(current)) {
                return candidate.toInstant().toEpochMilli()
            }
            yearMonth = yearMonth.plusMonths(countMonths.toLong())
        }
        // Unreachable for valid input; keep the series alive instead of dropping it.
        return current.plus(1, ChronoUnit.YEARS).toInstant().toEpochMilli()
    }

    private fun zoned(epochMillis: Long, zone: ZoneId): ZonedDateTime =
        Instant.ofEpochMilli(epochMillis).atZone(zone)
}