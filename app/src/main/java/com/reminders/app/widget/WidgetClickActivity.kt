package com.reminders.app.widget

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import com.reminders.app.MainActivity

/** Direct activity PendingIntent target for collection items, not a broadcast trampoline. */
class WidgetClickActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val id = intent.getStringExtra(RemindersWidgetProvider.EXTRA_REMINDER_ID)
        when (intent.getStringExtra(RemindersWidgetProvider.EXTRA_ITEM_ACTION)) {
            "edit" -> if (!id.isNullOrBlank()) {
                startActivity(Intent(this, MainActivity::class.java).apply {
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
                    putExtra(MainActivity.EXTRA_OPEN_REMINDER_ID, id)
                })
            }
            "complete", "favorite" -> if (!id.isNullOrBlank()) {
                sendBroadcast(Intent(this, RemindersWidgetProvider::class.java).apply {
                    action = RemindersWidgetProvider.ACTION_ITEM
                    putExtras(intent)
                })
            }
        }
        finish()
        overridePendingTransition(0, 0)
    }
}
