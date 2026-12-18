package com.reminders.app.alarm

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.net.Uri
import androidx.core.app.NotificationCompat
import com.reminders.app.MainActivity
import com.reminders.app.R

/** Creates notification channels and builds the reminder notification. */
class NotificationHelper(private val context: Context) {

    companion object {
        const val CHANNEL_ID = "reminders_channel"
        const val ACTION_COMPLETE = "com.reminders.app.action.COMPLETE_REMINDER"
        const val EXTRA_REMINDER_ID = "extra_reminder_id"
        const val EXTRA_OCCURRENCE_AT = "extra_occurrence_at"
    }

    fun createChannel() {
        createChannel(CHANNEL_ID, defaultSound())
    }

    private fun createChannel(id: String, sound: Uri) {
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val channel = NotificationChannel(
            id,
            context.getString(R.string.notification_channel_name),
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = context.getString(R.string.notification_channel_desc)
            enableVibration(true)
            setSound(sound, audioAttributes())
            // Show on the lock screen.
            lockscreenVisibility = NotificationCompat.VISIBILITY_PUBLIC
        }
        manager.createNotificationChannel(channel)
    }

    private fun defaultSound(): Uri =
        android.provider.Settings.System.DEFAULT_NOTIFICATION_URI

    private fun audioAttributes(): AudioAttributes =
        AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_NOTIFICATION)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()

    /**
     * Builds the notification for a reminder occurrence with a "Complete" action.
     * The action carries both the reminder id and the specific occurrence timestamp
     * so a stale press can never complete a different occurrence.
     */
    fun buildNotification(
        title: String,
        body: String,
        reminderId: String,
        occurrenceAt: Long,
        soundUri: Uri?
    ): android.app.Notification {
        val contentIntent = PendingIntent.getActivity(
            context,
            0,
            Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val completeIntent = PendingIntent.getBroadcast(
            context,
            (reminderId.hashCode() + occurrenceAt.hashCode()),
            Intent(context, NotificationActionReceiver::class.java).apply {
                action = ACTION_COMPLETE
                data = Uri.Builder().scheme("reminder").authority("complete")
                    .appendPath(reminderId).appendPath(occurrenceAt.toString()).build()
                putExtra(EXTRA_REMINDER_ID, reminderId)
                putExtra(EXTRA_OCCURRENCE_AT, occurrenceAt)
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        // Android 8+ ignores per-notification sounds: each selected sound needs
        // its own channel. Existing channel settings remain under user control.
        val channelId = if (soundUri == null) CHANNEL_ID else {
            val digest = java.security.MessageDigest.getInstance("SHA-256")
                .digest(soundUri.toString().toByteArray(Charsets.UTF_8))
                .joinToString("") { "%02x".format(it.toInt() and 0xff) }
            "reminders_sound_$digest"
        }
        createChannel(channelId, soundUri ?: defaultSound())
        val builder = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setAutoCancel(true)
            .setContentIntent(contentIntent)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setOnlyAlertOnce(true)
            .addAction(0, context.getString(R.string.notification_complete), completeIntent)

        if (soundUri != null) {
            builder.setSound(soundUri)
        }
        return builder.build()
    }
}
