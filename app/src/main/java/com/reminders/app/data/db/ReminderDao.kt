package com.reminders.app.data.db

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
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

    @Query("SELECT COUNT(*) FROM reminders")
    suspend fun count(): Int

    @Transaction
    suspend fun importReminders(entities: List<ReminderEntity>, replace: Boolean) {
        if (replace) deleteAll()
        entities.forEach { insertIgnore(it) }
    }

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

    @Update
    suspend fun updateCompleted(entity: CompletedReminderEntity)

    @Query("DELETE FROM completed_reminders")
    suspend fun deleteAllCompleted()

    @Query("DELETE FROM completed_reminders WHERE id = :id")
    suspend fun deleteCompletedById(id: String)

    /** Completed entries have no repeat settings; their effective repeat is off. */
    @Transaction
    suspend fun saveCompletedEdit(
        id: String,
        title: String,
        triggerAtEpoch: Long,
        isFavorite: Boolean,
        repeatIntervalHours: Int,
        repeatCount: Int
    ): CompletedEditResult {
        val completed = getCompletedById(id) ?: return CompletedEditResult.NotFound
        val changed = completed.title.trim() != title || completed.triggerAtEpoch != triggerAtEpoch ||
            repeatIntervalHours > 0
        if (!changed) {
            if (completed.isFavorite != isFavorite) {
                updateCompleted(completed.copy(isFavorite = isFavorite))
            }
            return CompletedEditResult.Unchanged
        }
        val active = ReminderEntity(
            id = completed.id,
            title = title,
            triggerAtEpoch = triggerAtEpoch,
            isFavorite = isFavorite,
            repeatIntervalHours = repeatIntervalHours,
            repeatCount = if (repeatIntervalHours > 0) repeatCount else 0,
            repeatLeft = if (repeatIntervalHours > 0) repeatCount else 0,
            createdAtEpoch = completed.createdAtEpoch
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
                createdAtEpoch = entity.createdAtEpoch
            )
        )
        val interval = entity.repeatIntervalHours
        if (interval <= 0 || entity.repeatLeft <= 0) {
            deleteById(id)
            return CompletionResult.Completed(null)
        }
        val updated = entity.copy(
            triggerAtEpoch = entity.triggerAtEpoch + interval * 60L * 60L * 1000L,
            repeatLeft = entity.repeatLeft - 1
        )
        update(updated)
        return CompletionResult.Completed(updated)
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
