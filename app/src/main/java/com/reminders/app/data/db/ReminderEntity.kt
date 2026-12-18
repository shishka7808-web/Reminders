package com.reminders.app.data.db

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * Room entity for active reminders.
 */
@Entity(tableName = "reminders")
data class ReminderEntity(
    @PrimaryKey val id: String,
    val title: String,
    val triggerAtEpoch: Long,
    val isFavorite: Boolean = false,
    val repeatIntervalHours: Int = 0,
    val repeatCount: Int = 0,
    val repeatLeft: Int = 0,
    val createdAtEpoch: Long = System.currentTimeMillis()
)
