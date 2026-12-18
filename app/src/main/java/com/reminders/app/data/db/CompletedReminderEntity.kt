package com.reminders.app.data.db

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * Room entity for completed reminders / completed occurrences.
 */
@Entity(tableName = "completed_reminders")
data class CompletedReminderEntity(
    @PrimaryKey val id: String,
    val title: String,
    val triggerAtEpoch: Long,
    val completedAtEpoch: Long,
    val isFavorite: Boolean = false,
    val createdAtEpoch: Long = System.currentTimeMillis()
)
