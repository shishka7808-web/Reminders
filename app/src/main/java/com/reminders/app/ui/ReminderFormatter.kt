package com.reminders.app.ui

import android.content.Context
import android.text.format.DateFormat
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.LocalContext
import com.reminders.app.RemindersApplication
import com.reminders.app.data.AppTimeFormat
import com.reminders.app.data.Reminder
import com.reminders.app.data.repeatLabel
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.util.Locale

/** Resolves the clock display preference (system / 24h / 12h) for a context. */
object TimeFormat {
    fun is24(context: Context, format: AppTimeFormat): Boolean = when (format) {
        AppTimeFormat.H24 -> true
        AppTimeFormat.H12 -> false
        AppTimeFormat.SYSTEM -> DateFormat.is24HourFormat(context)
    }

    fun timePattern(is24: Boolean): String = if (is24) "HH:mm" else "h:mm a"
}

/**
 * Composable shortcut for UI call sites: true when reminder times should be
 * shown in the 24-hour clock, false for 12-hour (AM/PM).
 */
@Composable
fun is24HourTimeFormat(): Boolean {
    val context = LocalContext.current
    val app = context.applicationContext as? RemindersApplication ?: return true
    val format by app.settingsRepository.timeFormat.collectAsState(initial = AppTimeFormat.SYSTEM)
    return TimeFormat.is24(context, format)
}

/** Formats reminder metadata into a single secondary line, e.g. "20 декабря 2026 · 14:30 · Ежедневно". */
object ReminderFormatter {

    fun formatDetails(
        reminder: Reminder,
        locale: Locale,
        zoneId: ZoneId,
        is24: Boolean = true
    ): String {
        val datePart = formatDate(reminder.triggerAtEpoch, locale, zoneId)
        val timePart = formatTime(reminder.triggerAtEpoch, locale, zoneId, is24)
        val repeatPart = if (reminder.repeats) {
            repeatLabel(reminder.repeatUnit, reminder.repeatIntervalCount, reminder.repeatIntervalHours, locale)
        } else null
        return listOfNotNull(datePart, timePart, repeatPart).joinToString(" · ")
    }

    fun formatDate(epochMs: Long, locale: Locale, zoneId: ZoneId): String {
        val dt = Instant.ofEpochMilli(epochMs).atZone(zoneId)
        val formatter = DateTimeFormatter.ofLocalizedDate(FormatStyle.LONG).withLocale(locale)
        return dt.format(formatter)
    }

    fun formatTime(epochMs: Long, locale: Locale, zoneId: ZoneId, is24: Boolean = true): String {
        val dt = Instant.ofEpochMilli(epochMs).atZone(zoneId)
        val formatter = DateTimeFormatter.ofPattern(TimeFormat.timePattern(is24), locale)
        return dt.format(formatter)
    }

    fun formatDateShort(epochMs: Long, locale: Locale, zoneId: ZoneId): String {
        val dt = Instant.ofEpochMilli(epochMs).atZone(zoneId)
        val formatter = DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM).withLocale(locale)
        return dt.format(formatter)
    }

    fun formatDateTime(epochMs: Long, locale: Locale, zoneId: ZoneId, is24: Boolean = true): String {
        return "${formatDate(epochMs, locale, zoneId)} · ${formatTime(epochMs, locale, zoneId, is24)}"
    }
}
