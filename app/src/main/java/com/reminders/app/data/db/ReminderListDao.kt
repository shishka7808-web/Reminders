package com.reminders.app.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface ReminderListDao {

    @Query("SELECT * FROM reminder_lists ORDER BY isSystem DESC, createdAtEpoch ASC")
    fun observeAll(): Flow<List<ReminderListEntity>>

    @Query("SELECT * FROM reminder_lists ORDER BY isSystem DESC, createdAtEpoch ASC")
    suspend fun getAll(): List<ReminderListEntity>

    @Query("SELECT * FROM reminder_lists WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): ReminderListEntity?

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertIgnore(entity: ReminderListEntity): Long

    @Update
    suspend fun update(entity: ReminderListEntity)

    /** Deletes a non-system list row; the system list can never be removed at the SQL level. */
    @Query("DELETE FROM reminder_lists WHERE id = :id AND isSystem = 0")
    suspend fun deleteCustomById(id: String)

    @Query("DELETE FROM reminder_lists WHERE isSystem = 0")
    suspend fun deleteAllCustom()

    @Query("SELECT COUNT(*) FROM reminder_lists")
    suspend fun count(): Int
}