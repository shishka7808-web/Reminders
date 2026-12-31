package com.reminders.app.data

/**
 * A single completed reminder (or completed occurrence of a repeating series).
 *
 * @param id            Unique id generated per completion event.
 * @param title         Snapshot of the reminder title.
 * @param triggerAtEpoch The originally scheduled fire time of this occurrence.
 * @param completedAtEpoch When the user completed it.
 * @param isFavorite    Snapshot of the favorite flag at completion time.
 * @param createdAtEpoch Original creation time (for stable ordering).
 * @param listId        The list the completed occurrence belonged to.
 */
data class CompletedReminder(
    val id: String,
    val title: String,
    val triggerAtEpoch: Long,
    val completedAtEpoch: Long,
    val isFavorite: Boolean = false,
    val createdAtEpoch: Long = System.currentTimeMillis(),
    val listId: String = ReminderLists.SYSTEM_ID
)
