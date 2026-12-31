package com.reminders.app.data.db

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * Room entity for reminder lists.
 */
@Entity(tableName = "reminder_lists")
data class ReminderListEntity(
    @PrimaryKey val id: String,
    val name: String,
    val nameColorArgb: Long,
    val iconKey: String,
    val isSystem: Boolean,
    val createdAtEpoch: Long = System.currentTimeMillis()
)