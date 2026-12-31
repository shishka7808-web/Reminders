package com.reminders.app.data

import com.reminders.app.data.db.ReminderDao
import com.reminders.app.data.db.ReminderListDao
import com.reminders.app.data.db.ReminderListEntity
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.util.UUID

/**
 * CRUD for reminder lists. List deletion is delegated to
 * [ReminderDao.deleteListCascade], which removes the list, its reminders and its
 * completed occurrences in a single database transaction, so a failure can never
 * leave partially deleted data behind.
 */
class ReminderListRepository(
    private val listDao: ReminderListDao,
    private val reminderDao: ReminderDao,
    private val onDataChanged: () -> Unit
) {
    fun observeAll(): Flow<List<ReminderList>> =
        listDao.observeAll().map { list -> list.map { it.toDomain() } }

    suspend fun getAll(): List<ReminderList> = listDao.getAll().map { it.toDomain() }

    suspend fun getById(id: String): ReminderList? = listDao.getById(id)?.toDomain()

    /**
     * Creates the protected main list if it is missing. Idempotent: existing lists
     * (including `system-main`) are never duplicated, so calling it on every app
     * start is safe.
     */
    suspend fun ensureSystemList() {
        val existing = listDao.getById(ReminderLists.SYSTEM_ID)
        if (existing == null) {
            listDao.insertIgnore(
                ReminderListEntity(
                    id = ReminderLists.SYSTEM_ID,
                    name = ReminderLists.SYSTEM_NAME,
                    nameColorArgb = 0L,
                    iconKey = ListIcons.SYSTEM_KEY,
                    isSystem = true,
                    createdAtEpoch = System.currentTimeMillis()
                )
            )
        } else if (existing.name != ReminderLists.SYSTEM_NAME) {
            // One-time rename of the protected main list (now called "Основные").
            // The business guard in [update] blocks system renames, so this goes
            // straight to the dao on purpose.
            listDao.update(existing.copy(name = ReminderLists.SYSTEM_NAME))
        }
    }

    /** Creates a custom list and returns it. */
    suspend fun create(name: String, nameColorArgb: Long, iconKey: String): ReminderList {
        val list = ReminderList(
            id = UUID.randomUUID().toString(),
            name = name.trim(),
            nameColorArgb = nameColorArgb,
            iconKey = iconKey,
            isSystem = false
        )
        listDao.insertIgnore(list.toEntity())
        onDataChanged()
        return list
    }

    /**
     * Updates name/color/icon of a custom list. The system list cannot be
     * renamed or restyled, so updates for it are ignored (business-level guard).
     */
    suspend fun update(list: ReminderList) {
        val existing = listDao.getById(list.id) ?: return
        if (existing.isSystem) return
        listDao.update(list.copy(isSystem = false).toEntity())
        onDataChanged()
    }

    /**
     * Deletes a custom list together with all of its reminders and completed
     * occurrences (single transaction). Returns the deleted reminders so callers
     * can cancel their alarms and notifications. The system list can never be
     * deleted here — an empty list is returned instead.
     */
    suspend fun deleteList(id: String): List<Reminder> {
        val existing = listDao.getById(id) ?: return emptyList()
        if (existing.isSystem) return emptyList()
        val deleted = reminderDao.deleteListCascade(id)
        onDataChanged()
        return deleted.map { it.toDomain() }
    }
}
