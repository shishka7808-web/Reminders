package com.reminders.app.data.db

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import com.reminders.app.data.RepeatCalculator
import com.reminders.app.data.RepeatUnit
import kotlinx.coroutines.flow.Flow

@Dao
interface ReminderDao {

    // ---- Active reminders ----

    @Query("SELECT * FROM reminders ORDER BY triggerAtEpoch ASC, createdAtEpoch ASC")
    fun observeAll(): Flow<List<ReminderEntity>>

    @Query("SELECT * FROM reminders ORDER BY triggerAtEpoch ASC, createdAtEpoch ASC")
    suspend fun getAll(): List<ReminderEntity>

    @Query("SELECT * FROM reminders WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): ReminderEntity?

    @Query("SELECT * FROM reminders WHERE listId = :listId ORDER BY triggerAtEpoch ASC, createdAtEpoch ASC")
    suspend fun getEntitiesByList(listId: String): List<ReminderEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entity: ReminderEntity)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertIgnore(entity: ReminderEntity): Long

    @Update
    suspend fun update(entity: ReminderEntity)

    @Delete
    suspend fun delete(entity: ReminderEntity)

    @Query("DELETE FROM reminders WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("DELETE FROM reminders")
    suspend fun deleteAll()

    @Query("DELETE FROM reminders WHERE listId = :listId")
    suspend fun deleteRemindersByList(listId: String)

    @Query("SELECT COUNT(*) FROM reminders")
    suspend fun count(): Int

    @Query("UPDATE reminders SET isFavorite = :favorite WHERE id = :id")
    suspend fun setFavorite(id: String, favorite: Boolean)

    // ---- Completed reminders ----

    @Query("SELECT * FROM completed_reminders ORDER BY completedAtEpoch DESC, createdAtEpoch DESC")
    fun observeCompleted(): Flow<List<CompletedReminderEntity>>

    @Query("SELECT * FROM completed_reminders ORDER BY completedAtEpoch DESC, createdAtEpoch DESC")
    suspend fun getCompleted(): List<CompletedReminderEntity>

    @Query("SELECT * FROM completed_reminders WHERE id = :id LIMIT 1")
    suspend fun getCompletedById(id: String): CompletedReminderEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCompleted(entity: CompletedReminderEntity)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertCompletedIgnore(entity: CompletedReminderEntity): Long

    @Update
    suspend fun updateCompleted(entity: CompletedReminderEntity)

    @Query("DELETE FROM completed_reminders")
    suspend fun deleteAllCompleted()

    @Query("DELETE FROM completed_reminders WHERE id = :id")
    suspend fun deleteCompletedById(id: String)

    @Query("DELETE FROM completed_reminders WHERE listId = :listId")
    suspend fun deleteCompletedByList(listId: String)

    /** Completed entries have no repeat settings; their effective repeat is off. */
    @Transaction
    suspend fun saveCompletedEdit(
        id: String,
        title: String,
        triggerAtEpoch: Long,
        isFavorite: Boolean,
        repeatUnit: Int,
        repeatIntervalCount: Int,
        repeatCount: Int
    ): CompletedEditResult {
        val completed = getCompletedById(id) ?: return CompletedEditResult.NotFound
        val changed = completed.title.trim() != title || completed.triggerAtEpoch != triggerAtEpoch ||
            repeatUnit != RepeatUnit.NONE
        if (!changed) {
            if (completed.isFavorite != isFavorite) {
                updateCompleted(completed.copy(isFavorite = isFavorite))
            }
            return CompletedEditResult.Unchanged
        }
        val repeating = repeatUnit != RepeatUnit.NONE
        val active = ReminderEntity(
            id = completed.id,
            title = title,
            triggerAtEpoch = triggerAtEpoch,
            isFavorite = isFavorite,
            repeatIntervalHours = 0,
            repeatCount = if (repeating) repeatCount else 0,
            repeatLeft = if (repeating) repeatCount else 0,
            createdAtEpoch = completed.createdAtEpoch,
            // A reactivated reminder stays in the list it was completed in.
            listId = completed.listId,
            repeatUnit = repeatUnit,
            repeatIntervalCount = if (repeating) repeatIntervalCount.coerceAtLeast(1) else 0,
            repeatAnchorEpoch = if (repeating) triggerAtEpoch else 0L
        )
        // Never overwrite an active reminder with the same id.
        if (insertIgnore(active) == -1L) return CompletedEditResult.Conflict
        deleteCompletedById(id)
        return CompletedEditResult.Reactivated(active)
    }

    /**
     * Atomically completes the current occurrence of a reminder. The whole
     * operation (recording the completed occurrence + removing/advancing the
     * active row) runs in a single transaction so a concurrent or repeated call
     * can never leave partial state or double-complete.
     *
     * Checks the requested occurrence inside the same transaction as the mutation.
     * A completed result carries the next occurrence, or null at the end of a series.
     *
     * The next occurrence is computed per reminder from its own repeat mode and
     * anchor (see [RepeatCalculator]), so changing one reminder never affects
     * another one.
     */
    @Transaction
    suspend fun completeTransaction(id: String, occurrenceAt: Long): CompletionResult {
        val entity = getById(id) ?: return CompletionResult.NotFound
        if (entity.triggerAtEpoch != occurrenceAt) return CompletionResult.Stale
        insertCompleted(
            CompletedReminderEntity(
                id = java.util.UUID.randomUUID().toString(),
                title = entity.title,
                triggerAtEpoch = entity.triggerAtEpoch,
                completedAtEpoch = System.currentTimeMillis(),
                isFavorite = entity.isFavorite,
                createdAtEpoch = entity.createdAtEpoch,
                listId = entity.listId
            )
        )
        // End of the series: one-shot reminder or no repetitions left.
        if (entity.repeatLeft <= 0) {
            deleteById(id)
            return CompletionResult.Completed(null)
        }
        val next = RepeatCalculator.nextOccurrence(
            unit = entity.repeatUnit,
            count = entity.repeatIntervalCount,
            currentEpoch = entity.triggerAtEpoch,
            anchorEpoch = entity.repeatAnchorEpoch,
            legacyIntervalHours = entity.repeatIntervalHours
        )
        if (next == null) {
            deleteById(id)
            return CompletionResult.Completed(null)
        }
        val updated = entity.copy(
            triggerAtEpoch = next,
            repeatLeft = entity.repeatLeft - 1
        )
        update(updated)
        return CompletionResult.Completed(updated)
    }

    // ---- List-scoped operations (transactions span the related tables) ----

    /**
     * Deletes a custom list together with all of its reminders and completed
     * occurrences in a single transaction, so the storage can never end up with
     * a list removed but its reminders orphaned. Returns the deleted reminders
     * so callers can cancel their alarms/notifications.
     */
    @Transaction
    suspend fun deleteListCascade(listId: String): List<ReminderEntity> {
        val reminders = getEntitiesByList(listId)
        deleteCompletedByList(listId)
        deleteRemindersByList(listId)
        // The isSystem = 0 guard also protects the main list at the SQL level.
        deleteListRowGuarded(listId)
        return reminders
    }

    @Query("DELETE FROM reminder_lists WHERE id = :listId AND isSystem = 0")
    suspend fun deleteListRowGuarded(listId: String)

    @Query("DELETE FROM reminder_lists WHERE isSystem = 0")
    suspend fun deleteAllCustomLists()

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertListIgnore(entity: ReminderListEntity): Long

    /**
     * Atomically restores a fully validated backup. With [replace] the current
     * lists (except the protected system list), reminders and completed entries
     * are deleted first. The whole operation runs in one Room transaction, so a
     * failure in the middle leaves the database exactly as it was.
     */
    @Transaction
    suspend fun importBackup(
        lists: List<ReminderListEntity>,
        reminders: List<ReminderEntity>,
        completed: List<CompletedReminderEntity>,
        replace: Boolean
    ) {
        if (replace) {
            deleteAll()
            deleteAllCompleted()
            deleteAllCustomLists()
        }
        lists.forEach { insertListIgnore(it) }
        reminders.forEach { insertIgnore(it) }
        completed.forEach { insertCompletedIgnore(it) }
    }
}

sealed class CompletedEditResult {
    data object NotFound : CompletedEditResult()
    data object Conflict : CompletedEditResult()
    data object Unchanged : CompletedEditResult()
    data class Reactivated(val reminder: ReminderEntity) : CompletedEditResult()
}

sealed class CompletionResult {
    data object NotFound : CompletionResult()
    data object Stale : CompletionResult()
    data class Completed(val next: ReminderEntity?) : CompletionResult()
}
