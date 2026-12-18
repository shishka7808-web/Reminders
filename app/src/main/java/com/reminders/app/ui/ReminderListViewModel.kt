package com.reminders.app.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.reminders.app.RemindersApplication
import com.reminders.app.data.CompletedReminder
import com.reminders.app.data.Reminder
import com.reminders.app.data.ReminderRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

class ReminderListViewModel(
    private val app: RemindersApplication
) : ViewModel() {

    private val _completingOccurrences = MutableStateFlow<Set<Pair<String, Long>>>(emptySet())
    val completingOccurrences: StateFlow<Set<Pair<String, Long>>> = _completingOccurrences

    fun completeWithAnimation(id: String, occurrenceAt: Long) {
        val occurrence = id to occurrenceAt
        if (occurrence in _completingOccurrences.value) return
        _completingOccurrences.value = _completingOccurrences.value + occurrence
        viewModelScope.launch {
            try {
                delay(650)
                // Repository checks the occurrence timestamp atomically before completing.
                val action = app.reminderRepository.complete(id, occurrenceAt)
                if (action is ReminderRepository.ActionResult.Completed) {
                    val next = action.nextReminder
                    if (next != null) {
                        com.reminders.app.alarm.ReminderScheduler.schedule(app, next)
                    } else {
                        com.reminders.app.alarm.ReminderScheduler.cancel(app, id)
                    }
                }
            } finally {
                _completingOccurrences.value = _completingOccurrences.value - occurrence
            }
        }
    }

    val reminders: StateFlow<List<Reminder>> =
        app.reminderRepository.observeAll()
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val completed: StateFlow<List<CompletedReminder>> =
        app.reminderRepository.observeCompleted()
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    fun complete(id: String, occurrenceAt: Long) {
        viewModelScope.launch {
            val action = app.reminderRepository.complete(id, occurrenceAt)
            if (action is ReminderRepository.ActionResult.Completed) {
                val next = action.nextReminder
                if (next != null) {
                    com.reminders.app.alarm.ReminderScheduler.schedule(app, next)
                } else {
                    com.reminders.app.alarm.ReminderScheduler.cancel(app, id)
                }
            }
        }
    }

    fun toggleFavorite(id: String, favorite: Boolean) {
        viewModelScope.launch {
            app.reminderRepository.setFavorite(id, favorite)
        }
    }

    fun delete(id: String) {
        viewModelScope.launch {
            app.reminderRepository.delete(id)
            com.reminders.app.alarm.ReminderScheduler.cancel(app, id)
        }
    }

    fun clearCompleted() {
        viewModelScope.launch {
            app.reminderRepository.clearCompleted()
        }
    }

    /** Deletes a completed reminder, keeping it for a possible undo. */
    fun deleteCompleted(id: String) {
        viewModelScope.launch {
            val item = app.reminderRepository.getCompletedById(id)
            app.reminderRepository.deleteCompleted(id)
            if (item != null) {
                lastDeletedCompleted = item
            }
        }
    }

    /** Re-inserts the most recently deleted completed reminder (undo). */
    fun undoDeleteCompleted() {
        viewModelScope.launch {
            lastDeletedCompleted?.let { app.reminderRepository.insertCompleted(it) }
            lastDeletedCompleted = null
        }
    }

    private var lastDeletedCompleted: CompletedReminder? = null

    class Factory(private val app: RemindersApplication) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T =
            ReminderListViewModel(app) as T
    }
}
