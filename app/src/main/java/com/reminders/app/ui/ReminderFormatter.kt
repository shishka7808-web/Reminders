package com.reminders.app.ui

import com.reminders.app.data.Reminder
import com.reminders.app.data.repeatIntervalLabel
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.util.Locale

/** Formats reminder metadata into a single secondary line, e.g. "20 декабря 2026 · 14:30 · Ежедневно". */
object ReminderFormatter {

    fun formatDetails(reminder: Reminder, locale: Locale, zoneId: ZoneId): String {
        val datePart = formatDate(reminder.triggerAtEpoch, locale, zoneId)
        val timePart = formatTime(reminder.triggerAtEpoch, locale, zoneId)
        val repeatPart = if (reminder.repeats) {
            repeatIntervalLabel(reminder.repeatIntervalHours, locale)
        } else null
        return listOfNotNull(datePart, timePart, repeatPart).joinToString(" · ")
    }

    fun formatDate(epochMs: Long, locale: Locale, zoneId: ZoneId): String {
        val dt = Instant.ofEpochMilli(epochMs).atZone(zoneId)
        val formatter = DateTimeFormatter.ofLocalizedDate(FormatStyle.LONG).withLocale(locale)
        return dt.format(formatter)
    }

    fun formatTime(epochMs: Long, locale: Locale, zoneId: ZoneId): String {
        val dt = Instant.ofEpochMilli(epochMs).atZone(zoneId)
        val formatter = DateTimeFormatter.ofPattern("HH:mm", locale)
        return dt.format(formatter)
    }

    fun formatDateShort(epochMs: Long, locale: Locale, zoneId: ZoneId): String {
        val dt = Instant.ofEpochMilli(epochMs).atZone(zoneId)
        val formatter = DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM).withLocale(locale)
        return dt.format(formatter)
    }

    fun formatDateTime(epochMs: Long, locale: Locale, zoneId: ZoneId): String {
        return "${formatDate(epochMs, locale, zoneId)} · ${formatTime(epochMs, locale, zoneId)}"
    }
}
