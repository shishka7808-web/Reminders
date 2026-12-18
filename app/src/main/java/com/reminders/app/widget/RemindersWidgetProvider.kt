package com.reminders.app.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.res.Configuration
import android.graphics.Color
import android.net.Uri
import android.util.Log
import android.widget.RemoteViews
import com.reminders.app.MainActivity
import com.reminders.app.R
import com.reminders.app.RemindersApplication
import com.reminders.app.data.ThemeMode
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking

/**
 * Standard Android App Widget provider (AppWidgetProvider + RemoteViewsService).
 *
 * Replaces the previous Glance implementation, which failed to render on the home
 * screen because Glance 1.1.x composes widget content through a WorkManager
 * session worker that is not reliable across launchers. A classic AppWidget +
 * ListView + RemoteViewsService is the most dependable mechanism for an
 * interactive, scrollable widget and has no such dependency.
 */
class RemindersWidgetProvider : AppWidgetProvider() {

    companion object {
        const val ACTION_COMPLETE = "com.reminders.app.widget.action.COMPLETE"
        const val ACTION_TOGGLE_FAVORITE = "com.reminders.app.widget.action.TOGGLE_FAVORITE"
        /** Template action for ListView item buttons; the real verb arrives as a fill-in extra. */
        const val ACTION_ITEM = "com.reminders.app.widget.action.ITEM"
        const val EXTRA_REMINDER_ID = "extra_reminder_id"
        const val EXTRA_ITEM_ACTION = "extra_item_action"
        const val EXTRA_OCCURRENCE_AT = "extra_occurrence_at"
        private const val TAG = "RemindersWidgetProvider"

        internal fun isDark(context: Context): Boolean {
            val app = context.applicationContext as RemindersApplication
            return when (runBlocking { app.settingsRepository.getThemeSnapshot() }) {
                ThemeMode.DARK -> true
                ThemeMode.LIGHT -> false
                ThemeMode.SYSTEM -> (context.resources.configuration.uiMode and
                    Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES
            }
        }

        /** Updates every placed instance of the widget. */
        fun updateAll(context: Context) {
            val manager = AppWidgetManager.getInstance(context)
            val ids = manager.getAppWidgetIds(ComponentName(context, RemindersWidgetProvider::class.java))
            for (id in ids) {
                updateWidget(context, manager, id)
            }
        }

        private fun updateWidget(context: Context, manager: AppWidgetManager, widgetId: Int) {
            val views = RemoteViews(context.packageName, R.layout.reminders_widget_layout)
            val dark = isDark(context)
            views.setInt(R.id.widget_root, "setBackgroundResource", if (dark) R.drawable.widget_preview_bg else R.drawable.widget_light_bg)
            views.setTextColor(R.id.widget_title, if (dark) Color.WHITE else Color.rgb(27, 36, 64))
            views.setTextColor(R.id.widget_empty, if (dark) 0xB3FFFFFF.toInt() else Color.rgb(80, 90, 115))

            // "Add" button opens the app directly in create mode.
            val addIntent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                putExtra(MainActivity.EXTRA_OPEN_CREATE, true)
            }
            views.setOnClickPendingIntent(
                R.id.widget_add,
                PendingIntent.getActivity(
                    context,
                    1001,
                    addIntent,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
            )

            // Wire the ListView to the RemoteViewsService.
            val listIntent = Intent(context, RemindersWidgetService::class.java).apply {
                putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, widgetId)
                data = Uri.parse(this.toUri(Intent.URI_INTENT_SCHEME))
            }
            views.setRemoteAdapter(R.id.widget_list, listIntent)

            // ListView item buttons cannot use setOnClickPendingIntent inside the
            // factory — Android silently drops them. The supported pattern is a
            // PendingIntent template on the collection plus per-item fill-in intents.
            // The template MUST be mutable (FLAG_MUTABLE): the launcher merges each
            // item's fill-in intent into it before sending, which is impossible on
            // an immutable PendingIntent (the fill-in is then silently ignored).
            val itemTemplate = PendingIntent.getActivity(
                context,
                2002,
                Intent(context, WidgetClickActivity::class.java).apply {
                    action = ACTION_ITEM
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK
                },
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_MUTABLE
            )
            views.setPendingIntentTemplate(R.id.widget_list, itemTemplate)

            // Empty-state template shown while the list is loading/empty.
            views.setEmptyView(R.id.widget_list, R.id.widget_empty)

            manager.updateAppWidget(widgetId, views)
        }
    }

    override fun onUpdate(context: Context, manager: AppWidgetManager, appWidgetIds: IntArray) {
        val pending = goAsync()
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                for (id in appWidgetIds) updateWidget(context, manager, id)
                RemindersWidgetService.requestRefresh(context)
            } finally {
                pending.finish()
            }
        }
    }

    override fun onReceive(context: Context, intent: Intent) {
        Log.d(TAG, "onReceive action=${intent.action}")
        super.onReceive(context, intent)

        val app = context.applicationContext as RemindersApplication

        fun runAction(itemAction: String?, id: String?) {
            if (itemAction == null || id == null) return
            val occurrenceAt = if (intent.hasExtra(EXTRA_OCCURRENCE_AT))
                intent.getLongExtra(EXTRA_OCCURRENCE_AT, 0L) else null
            if (itemAction == "complete" && occurrenceAt == null) return
            val pending = goAsync()
            CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
                try {
                    when (itemAction) {
                        "complete" -> {
                            WidgetMutator.complete(app, id, occurrenceAt!!)
                            Log.d(TAG, "complete finished id=$id")
                        }
                        "favorite" -> {
                            WidgetMutator.toggleFavorite(app, id)
                            Log.d(TAG, "toggleFavorite finished id=$id")
                        }
                    }
                    RemindersWidgetService.requestRefresh(context)
                } catch (t: Throwable) {
                    Log.e(TAG, "widget action failed: $itemAction id=$id", t)
                } finally {
                    pending.finish()
                }
            }
        }

        when (intent.action) {
            ACTION_COMPLETE -> runAction("complete", intent.getStringExtra(EXTRA_REMINDER_ID))
            ACTION_TOGGLE_FAVORITE -> runAction("favorite", intent.getStringExtra(EXTRA_REMINDER_ID))
            ACTION_ITEM -> runAction(
                intent.getStringExtra(EXTRA_ITEM_ACTION),
                intent.getStringExtra(EXTRA_REMINDER_ID)
            )
        }
    }
}
