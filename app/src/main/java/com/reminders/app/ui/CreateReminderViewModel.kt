package com.reminders.app.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.reminders.app.RemindersApplication
import com.reminders.app.alarm.ReminderScheduler
import com.reminders.app.data.CompletedReminder
import com.reminders.app.data.Reminder
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class CreateReminderViewModel(
    private val app: RemindersApplication
) : ViewModel() {

    data class UiState(
        val title: String = "",
        val triggerAtEpoch: Long = System.currentTimeMillis() + 60 * 60 * 1000L,
        val isFavorite: Boolean = false,
        val repeatEnabled: Boolean = false,
        val repeatIntervalHours: Int = 1,
        val repeatCount: Int = 1,
        val errorMessage: String? = null,
        val saved: Boolean = false,
        val editingId: String? = null,
        val editingCompleted: Boolean = false,
        val saving: Boolean = false
    ) {
        /** True when the sheet is editing an existing reminder (active or completed). */
        val isEditing: Boolean get() = editingId != null
    }

    private val _state = MutableStateFlow(UiState())
    val state: StateFlow<UiState> = _state.asStateFlow()

    fun reset() {
        _state.value = UiState()
    }

    fun loadForEdit(reminder: Reminder) {
        _state.value = UiState(
            title = reminder.title,
            triggerAtEpoch = reminder.triggerAtEpoch,
            isFavorite = reminder.isFavorite,
            repeatEnabled = reminder.repeatIntervalHours > 0,
            repeatIntervalHours = reminder.repeatIntervalHours.coerceAtLeast(1),
            repeatCount = reminder.repeatCount.coerceAtLeast(1),
            editingId = reminder.id,
            editingCompleted = false
        )
    }

    fun loadForEditCompleted(reminder: CompletedReminder) {
        _state.value = UiState(
            title = reminder.title,
            triggerAtEpoch = reminder.triggerAtEpoch,
            isFavorite = reminder.isFavorite,
            repeatEnabled = false,
            editingId = reminder.id,
            editingCompleted = true
        )
    }

    fun onTitleChange(value: String) {
        _state.value = _state.value.copy(title = value, errorMessage = null)
    }

    fun onTimeChange(epochMs: Long) {
        _state.value = _state.value.copy(triggerAtEpoch = epochMs, errorMessage = null)
    }

    fun onFavoriteChange(value: Boolean) {
        _state.value = _state.value.copy(isFavorite = value)
    }

    fun onRepeatEnabledChange(value: Boolean) {
        _state.value = _state.value.copy(repeatEnabled = value)
    }

    fun onRepeatIntervalChange(hours: Int) {
        _state.value = _state.value.copy(repeatIntervalHours = hours.coerceIn(1, MAX_INTERVAL_HOURS))
    }

    fun onRepeatCountChange(value: Int) {
        _state.value = _state.value.copy(repeatCount = value.coerceIn(1, MAX_REPEATS))
    }

    fun save() {
        val s = _state.value
        if (s.saving) return
        if (s.title.isBlank()) {
            _state.value = s.copy(errorMessage = "error_empty_name")
            return
        }
        // Editing a completed reminder: no future time required.
        if (!s.editingCompleted && s.triggerAtEpoch <= System.currentTimeMillis()) {
            _state.value = s.copy(errorMessage = "error_past_time")
            return
        }
        _state.value = s.copy(saving = true)
        viewModelScope.launch {
            try {
            val interval = if (s.repeatEnabled) s.repeatIntervalHours else 0
            val editingId = s.editingId

            // Completed rows do not retain repeat settings, so their baseline is no repeat.
            if (s.editingCompleted && editingId != null) {
                val reactivated = app.reminderRepository.saveCompletedEdit(
                    editingId, s.title.trim(), s.triggerAtEpoch, s.isFavorite,
                    interval, if (interval > 0) s.repeatCount else 0
                )
                if (reactivated != null) ReminderScheduler.schedule(app, reactivated)
                _state.value = s.copy(saved = true)
                return@launch
            }

            val reminder = if (editingId != null) {
                val existing = app.reminderRepository.getById(editingId)
                if (existing != null) {
                    val updated = existing.copy(
                        title = s.title.trim(),
                        triggerAtEpoch = s.triggerAtEpoch,
                        isFavorite = s.isFavorite,
                        repeatIntervalHours = interval,
                        repeatCount = if (interval > 0) s.repeatCount else 0,
                        repeatLeft = if (interval <= 0) 0 else if (
                            existing.repeatIntervalHours == interval && existing.repeatCount == s.repeatCount
                        ) existing.repeatLeft else s.repeatCount
                    )
                    app.reminderRepository.update(updated)
                    updated
                } else {
                    throw IllegalStateException("Reminder no longer exists")
                }
            } else {
                app.reminderRepository.create(
                    title = s.title,
                    triggerAtEpoch = s.triggerAtEpoch,
                    isFavorite = s.isFavorite,
                    repeatIntervalHours = interval,
                    repeatCount = if (interval > 0) s.repeatCount else 0
                )
            }
            ReminderScheduler.schedule(app, reminder)
            _state.value = s.copy(saved = true)
            } catch (e: Exception) {
                android.util.Log.e("CreateReminderVM", "Failed to save reminder", e)
                _state.value = s.copy(errorMessage = "error_save_failed", saving = false)
            }
        }
    }

    companion object {
        const val MAX_REPEATS = 365
        const val MAX_INTERVAL_HOURS = 24 * 30 // up to 30 days
    }
}

class CreateReminderViewModelFactory(private val app: RemindersApplication) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T =
        CreateReminderViewModel(app) as T
}
