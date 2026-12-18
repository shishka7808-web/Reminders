package com.reminders.app.data

import com.reminders.app.data.db.CompletedReminderEntity
import com.reminders.app.data.db.ReminderEntity

/** Maps a Room entity to the domain model. */
fun ReminderEntity.toDomain(): Reminder = Reminder(
    id = id,
    title = title,
    triggerAtEpoch = triggerAtEpoch,
    isFavorite = isFavorite,
    repeatIntervalHours = repeatIntervalHours,
    repeatCount = repeatCount,
    repeatLeft = repeatLeft,
    createdAtEpoch = createdAtEpoch
)

/** Maps a domain model to a Room entity. */
fun Reminder.toEntity(): ReminderEntity = ReminderEntity(
    id = id,
    title = title,
    triggerAtEpoch = triggerAtEpoch,
    isFavorite = isFavorite,
    repeatIntervalHours = repeatIntervalHours,
    repeatCount = repeatCount,
    repeatLeft = repeatLeft,
    createdAtEpoch = createdAtEpoch
)

/** Maps a Room completed entity to the domain model. */
fun CompletedReminderEntity.toDomain(): CompletedReminder = CompletedReminder(
    id = id,
    title = title,
    triggerAtEpoch = triggerAtEpoch,
    completedAtEpoch = completedAtEpoch,
    isFavorite = isFavorite,
    createdAtEpoch = createdAtEpoch
)

/** Maps a domain completed model to a Room entity. */
fun CompletedReminder.toEntity(): CompletedReminderEntity = CompletedReminderEntity(
    id = id,
    title = title,
    triggerAtEpoch = triggerAtEpoch,
    completedAtEpoch = completedAtEpoch,
    isFavorite = isFavorite,
    createdAtEpoch = createdAtEpoch
)
