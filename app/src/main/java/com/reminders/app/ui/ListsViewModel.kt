package com.reminders.app.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.reminders.app.RemindersApplication
import com.reminders.app.alarm.ReminderScheduler
import com.reminders.app.data.ReminderList
import com.reminders.app.data.ReminderLists
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/**
 * Drives the reminder-lists side menu: the list of lists, the currently selected
 * list (persisted in DataStore, so the app reopens the last chosen list), and the
 * create / rename / delete operations.
 */
class ListsViewModel(
    private val app: RemindersApplication
) : ViewModel() {

    val lists: StateFlow<List<ReminderList>> =
        app.reminderListRepository.observeAll()
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val selectedListId: StateFlow<String> =
        app.settingsRepository.selectedListId
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ReminderLists.SYSTEM_ID)

    /** Switches the main screen to [id]; the choice is persisted for the next launch. */
    fun selectList(id: String) {
        viewModelScope.launch { app.settingsRepository.setSelectedListId(id) }
    }

    fun createList(name: String, nameColorArgb: Long, iconKey: String) {
        viewModelScope.launch {
            app.reminderListRepository.create(name, nameColorArgb, iconKey)
        }
    }

    /** Renames / restyles a custom list; the main-screen subtitle updates automatically. */
    fun updateList(list: ReminderList) {
        viewModelScope.launch { app.reminderListRepository.update(list) }
    }

    /**
     * Deletes a custom list and all of its reminders (one DB transaction), cancels
     * their alarms and notifications, and falls back to the main list when the
     * deleted list was the selected one. The system list is never deletable — the
     * repository enforces that as well.
     */
    fun deleteList(id: String) {
        viewModelScope.launch {
            val deleted = app.reminderListRepository.deleteList(id)
            deleted.forEach {
                ReminderScheduler.cancel(app, it.id)
                ReminderScheduler.cancelNotification(app, it.id)
            }
            if (app.settingsRepository.getSelectedListIdSnapshot() == id) {
                app.settingsRepository.setSelectedListId(ReminderLists.SYSTEM_ID)
            }
        }
    }

    class Factory(private val app: RemindersApplication) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T =
            ListsViewModel(app) as T
    }
}