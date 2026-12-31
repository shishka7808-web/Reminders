package com.reminders.app.data

import com.reminders.app.backup.BackupManager
import com.reminders.app.data.db.ReminderDao
import com.reminders.app.data.db.CompletionResult
import com.reminders.app.data.db.CompletedEditResult
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.util.UUID

/**
 * Single source of truth for reminders. Every mutation is performed here and is
 * therefore visible to the main screen, the widget, and the notification layer.
 *
 * All mutating methods are safe to call concurrently and are idempotent where it
 * matters (completion of a specific occurrence).
 */
class ReminderRepository(
    private val dao: ReminderDao,
    private val onDataChanged: () -> Unit
) {
    fun observeAll(): Flow<List<Reminder>> =
        dao.observeAll().map { list -> list.map { it.toDomain() } }

    fun observeCompleted(): Flow<List<CompletedReminder>> =
        dao.observeCompleted().map { list -> list.map { it.toDomain() } }

    suspend fun getAll(): List<Reminder> = dao.getAll().map { it.toDomain() }

    suspend fun getCompleted(): List<CompletedReminder> =
        dao.getCompleted().map { it.toDomain() }

    suspend fun getCompletedById(id: String): CompletedReminder? =
        dao.getCompletedById(id)?.toDomain()

    /**
     * Updates a completed reminder's editable fields (title, scheduled time,
     * favorite) while preserving its completion status and completion timestamp.
     * Never re-schedules an alarm or moves it back to active.
     */
    suspend fun updateCompleted(reminder: CompletedReminder) {
        dao.updateCompleted(reminder.toEntity())
        onDataChanged()
    }

    /** Saves a completed edit atomically; only meaningful changes reactivate it. */
    suspend fun saveCompletedEdit(
        id: String,
        title: String,
        triggerAtEpoch: Long,
        isFavorite: Boolean,
        repeatUnit: Int,
        repeatIntervalCount: Int,
        repeatCount: Int
    ): Reminder? {
        return when (val result = dao.saveCompletedEdit(
            id, title, triggerAtEpoch, isFavorite, repeatUnit, repeatIntervalCount, repeatCount
        )) {
            CompletedEditResult.NotFound -> throw IllegalStateException("Completed reminder no longer exists")
            CompletedEditResult.Conflict -> throw IllegalStateException("An active reminder with this id already exists")
            CompletedEditResult.Unchanged -> {
                onDataChanged()
                null
            }
            is CompletedEditResult.Reactivated -> {
                onDataChanged()
                result.reminder.toDomain()
            }
        }
    }

    suspend fun deleteCompleted(id: String) {
        dao.deleteCompletedById(id)
        onDataChanged()
    }

    /** Re-inserts a completed reminder (used to undo a delete). */
    suspend fun insertCompleted(reminder: CompletedReminder) {
        dao.insertCompleted(reminder.toEntity())
        onDataChanged()
    }

    suspend fun getById(id: String): Reminder? = dao.getById(id)?.toDomain()

    /**
     * Creates a new reminder and notifies listeners (widget refresh + schedule).
     * The reminder is attached to [listId] (the list that is currently open) and
     * its repetition is stored as a [RepeatMode] with the trigger time as the anchor.
     */
    suspend fun create(
        title: String,
        triggerAtEpoch: Long,
        isFavorite: Boolean,
        repeatUnit: Int,
        repeatIntervalCount: Int,
        repeatCount: Int,
        listId: String = ReminderLists.SYSTEM_ID
    ): Reminder {
        val now = System.currentTimeMillis()
        val repeating = repeatUnit != RepeatUnit.NONE
        val reminder = Reminder(
            id = UUID.randomUUID().toString(),
            title = title.trim(),
            triggerAtEpoch = triggerAtEpoch,
            isFavorite = isFavorite,
            repeatIntervalHours = 0,
            repeatCount = if (repeating) repeatCount else 0,
            repeatLeft = if (repeating) repeatCount else 0,
            createdAtEpoch = now,
            listId = listId,
            repeatUnit = repeatUnit,
            repeatIntervalCount = if (repeating) repeatIntervalCount.coerceAtLeast(1) else 0,
            repeatAnchorEpoch = if (repeating) triggerAtEpoch else 0L
        )
        dao.insert(reminder.toEntity())
        onDataChanged()
        return reminder
    }

    suspend fun update(reminder: Reminder) {
        dao.update(reminder.toEntity())
        onDataChanged()
    }

    suspend fun setFavorite(id: String, favorite: Boolean) {
        dao.setFavorite(id, favorite)
        onDataChanged()
    }

    suspend fun delete(id: String) {
        dao.deleteById(id)
        onDataChanged()
    }

    /**
     * Completes the current occurrence of a reminder.
     *
     * @param id the reminder series id.
     * @param occurrenceAtEpoch when non-null (notification "Complete" action), the
     *        completion only applies if the reminder's current [triggerAtEpoch]
     *        still equals this value. This makes the action idempotent and safe
     *        against stale notifications for reminders that were already advanced,
     *        modified, or deleted.
     *
     * Semantics:
     * - One-shot: the reminder is moved to "Completed" and removed from active.
     * - Repeating with repeats left: the current occurrence is recorded as a
     *   completed entry, the series advances by [repeatIntervalHours] and stays
     *   active.
     * - Repeating with no repeats left: the current occurrence is recorded as a
     *   completed entry and the series is removed from active.
     *
     * Returns an [ActionResult] describing what happened and what to re-schedule.
     */
    suspend fun complete(id: String, occurrenceAtEpoch: Long? = null): ActionResult {
        val occurrence = occurrenceAtEpoch ?: dao.getById(id)?.triggerAtEpoch
            ?: return ActionResult.NotFound
        return when (val result = dao.completeTransaction(id, occurrence)) {
            CompletionResult.NotFound -> ActionResult.NotFound
            CompletionResult.Stale -> ActionResult.Stale
            is CompletionResult.Completed -> {
                onDataChanged()
                ActionResult.Completed(result.next?.toDomain())
            }
        }
    }

    suspend fun clearCompleted() {
        dao.deleteAllCompleted()
        onDataChanged()
    }

    suspend fun deleteAll() {
        dao.deleteAll()
        onDataChanged()
    }

    /** Insert an imported reminder, keeping its original id. Returns true if inserted. */
    suspend fun insertImported(reminder: Reminder): Boolean =
        dao.insertIgnore(reminder.toEntity()) >= 0

    /**
     * Atomically restores a fully validated backup (lists + reminders + completed
     * occurrences). With [replace] the current custom lists, reminders and completed
     * entries are removed first; the protected system list is never touched.
     */
    suspend fun importBackup(data: BackupManager.BackupData, replace: Boolean) {
        dao.importBackup(
            lists = data.lists.map { it.toEntity() },
            reminders = data.reminders.map { it.toEntity() },
            completed = data.completed.map { it.toEntity() },
            replace = replace
        )
        onDataChanged()
    }

    suspend fun count(): Int = dao.count()

    /** Result of a completion attempt. */
    sealed class ActionResult {
        /** The reminder did not exist (already deleted). */
        data object NotFound : ActionResult()

        /** A stale occurrence was requested (already advanced/modified) — nothing changed. */
        data object Stale : ActionResult()

        /** The occurrence was completed. [nextReminder] is non-null if a repeat should be scheduled. */
        data class Completed(val nextReminder: Reminder?) : ActionResult()
    }

    companion object {
        const val HOUR_MS = 60L * 60L * 1000L
    }
}
