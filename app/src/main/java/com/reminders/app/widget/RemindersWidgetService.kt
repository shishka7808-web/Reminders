package com.reminders.app.widget

import com.reminders.app.ui.contextAppLocale

import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.widget.RemoteViews
import android.widget.RemoteViewsService
import com.reminders.app.R
import com.reminders.app.RemindersApplication
import com.reminders.app.data.Reminder
import com.reminders.app.data.repeatIntervalLabel
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.util.Locale

/**
 * RemoteViewsService that provides the widget's scrollable list. The data is read
 * directly from the app's Room database (the same source as the main screen).
 */
class RemindersWidgetService : RemoteViewsService() {

    override fun onGetViewFactory(intent: Intent): RemoteViewsService.RemoteViewsFactory =
        RemindersListFactory(applicationContext)

    companion object {
        /** Forces the system to re-query the list data for all widget instances. */
        fun requestRefresh(context: Context) {
            val manager = android.appwidget.AppWidgetManager.getInstance(context)
            val ids = manager.getAppWidgetIds(
                android.content.ComponentName(context, RemindersWidgetProvider::class.java)
            )
            if (ids.isNotEmpty()) {
                manager.notifyAppWidgetViewDataChanged(ids, R.id.widget_list)
            }
        }
    }
}

class RemindersListFactory(private val context: Context) : RemoteViewsService.RemoteViewsFactory {

    private var reminders: List<Reminder> = emptyList()
    private var dark = true

    override fun onCreate() {}

    override fun onDataSetChanged() {
        val app = context.applicationContext as RemindersApplication
        reminders = try {
            dark = RemindersWidgetProvider.isDark(context)
            kotlinx.coroutines.runBlocking {
                app.reminderRepository.getAll()
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    override fun onDestroy() {}

    override fun getCount(): Int = reminders.size

    override fun getViewAt(position: Int): RemoteViews {
        val reminder = reminders[position]
        val views = RemoteViews(context.packageName, R.layout.reminders_widget_item)

        views.setInt(R.id.item_root, "setBackgroundResource", if (dark) R.drawable.widget_item_bg else R.drawable.widget_item_light_bg)
        views.setTextColor(R.id.item_title, if (dark) Color.WHITE else Color.rgb(27, 36, 64))
        val secondary = if (dark) 0xB3FFFFFF.toInt() else Color.rgb(80, 90, 115)
        views.setTextColor(R.id.item_details, secondary)
        views.setTextColor(R.id.item_favorite, if (reminder.isFavorite) Color.rgb(240, 178, 45) else secondary)

        views.setTextViewText(R.id.item_title, reminder.title)
        views.setTextViewText(R.id.item_details, formatDetails(reminder))
        views.setTextViewText(
            R.id.item_favorite,
            if (reminder.isFavorite) "★" else "☆"
        )

        views.setOnClickFillInIntent(
            R.id.item_root,
            Intent().apply {
                putExtra(RemindersWidgetProvider.EXTRA_ITEM_ACTION, "edit")
                putExtra(RemindersWidgetProvider.EXTRA_REMINDER_ID, reminder.id)
            }
        )

        // Complete button — fill-in intent merged into the collection's
        // PendingIntent template (setPendingIntentTemplate + setOnClickFillInIntent).
        views.setOnClickFillInIntent(
            R.id.item_complete,
            Intent().apply {
                putExtra(RemindersWidgetProvider.EXTRA_ITEM_ACTION, "complete")
                putExtra(RemindersWidgetProvider.EXTRA_REMINDER_ID, reminder.id)
                putExtra(RemindersWidgetProvider.EXTRA_OCCURRENCE_AT, reminder.triggerAtEpoch)
            }
        )

        // Favorite button.
        views.setOnClickFillInIntent(
            R.id.item_favorite,
            Intent().apply {
                putExtra(RemindersWidgetProvider.EXTRA_ITEM_ACTION, "favorite")
                putExtra(RemindersWidgetProvider.EXTRA_REMINDER_ID, reminder.id)
            }
        )

        return views
    }

    override fun getLoadingView(): RemoteViews =
        RemoteViews(context.packageName, R.layout.reminders_widget_item).apply {
            setTextViewText(R.id.item_title, context.getString(R.string.widget_name))
        }

    override fun getViewTypeCount(): Int = 1
    override fun getItemId(position: Int): Long = reminders[position].id.hashCode().toLong()
    override fun hasStableIds(): Boolean = true

    private fun formatDetails(reminder: Reminder): String {
        val zone = ZoneId.systemDefault()
        val dt = Instant.ofEpochMilli(reminder.triggerAtEpoch).atZone(zone)
        val dateFmt = DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM).withLocale(contextAppLocale(context))
        val timeFmt = DateTimeFormatter.ofPattern("HH:mm", contextAppLocale(context))
        val repeat = if (reminder.repeats) {
            " · " + repeatIntervalLabel(reminder.repeatIntervalHours, contextAppLocale(context))
        } else ""
        return "${dt.format(dateFmt)} · ${dt.format(timeFmt)}$repeat"
    }
}
