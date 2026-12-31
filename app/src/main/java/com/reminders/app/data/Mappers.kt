package com.reminders.app.data

import com.reminders.app.data.db.CompletedReminderEntity
import com.reminders.app.data.db.ReminderEntity
import com.reminders.app.data.db.ReminderListEntity

/** Maps a Room entity to the domain model. */
fun ReminderEntity.toDomain(): Reminder = Reminder(
    id = id,
    title = title,
    triggerAtEpoch = triggerAtEpoch,
    isFavorite = isFavorite,
    repeatIntervalHours = repeatIntervalHours,
    repeatCount = repeatCount,
    repeatLeft = repeatLeft,
    createdAtEpoch = createdAtEpoch,
    listId = listId,
    repeatUnit = repeatUnit,
    repeatIntervalCount = repeatIntervalCount,
    repeatAnchorEpoch = repeatAnchorEpoch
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
    createdAtEpoch = createdAtEpoch,
    listId = listId,
    repeatUnit = repeatUnit,
    repeatIntervalCount = repeatIntervalCount,
    repeatAnchorEpoch = repeatAnchorEpoch
)

/** Maps a Room completed entity to the domain model. */
fun CompletedReminderEntity.toDomain(): CompletedReminder = CompletedReminder(
    id = id,
    title = title,
    triggerAtEpoch = triggerAtEpoch,
    completedAtEpoch = completedAtEpoch,
    isFavorite = isFavorite,
    createdAtEpoch = createdAtEpoch,
    listId = listId
)

/** Maps a domain completed model to a Room entity. */
fun CompletedReminder.toEntity(): CompletedReminderEntity = CompletedReminderEntity(
    id = id,
    title = title,
    triggerAtEpoch = triggerAtEpoch,
    completedAtEpoch = completedAtEpoch,
    isFavorite = isFavorite,
    createdAtEpoch = createdAtEpoch,
    listId = listId
)

/** Maps a Room list entity to the domain model. */
fun ReminderListEntity.toDomain(): ReminderList = ReminderList(
    id = id,
    name = name,
    nameColorArgb = nameColorArgb,
    iconKey = iconKey,
    isSystem = isSystem,
    createdAtEpoch = createdAtEpoch
)

/** Maps a domain list model to a Room entity. */
fun ReminderList.toEntity(): ReminderListEntity = ReminderListEntity(
    id = id,
    name = name,
    nameColorArgb = nameColorArgb,
    iconKey = iconKey,
    isSystem = isSystem,
    createdAtEpoch = createdAtEpoch
)
