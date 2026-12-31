package com.reminders.app.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.reminders.app.RemindersApplication
import com.reminders.app.alarm.ReminderScheduler
import com.reminders.app.data.CompletedReminder
import com.reminders.app.data.Reminder
import com.reminders.app.data.ReminderLists
import com.reminders.app.data.RepeatUnit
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
        /** Selected repeat unit while [repeatEnabled] is true. */
        val repeatUnit: Int = RepeatUnit.DAY,
        /** Interval multiplier: repeat every N [repeatUnit]. */
        val repeatIntervalCount: Int = 1,
        val repeatCount: Int = 1,
        val errorMessage: String? = null,
        val saved: Boolean = false,
        val editingId: String? = null,
        val editingCompleted: Boolean = false,
        val saving: Boolean = false,
        /** List the new reminder will be attached to (the list currently open). */
        val listId: String = ReminderLists.SYSTEM_ID,
        /** Anchor of the repeat series while editing (original series date). */
        val repeatAnchorEpoch: Long = 0L,
        /** Snapshot taken when the edit sheet was loaded, for anchor refresh logic. */
        val originalTriggerAtEpoch: Long = 0L,
        val originalRepeatUnit: Int = RepeatUnit.NONE,
        val originalRepeatIntervalCount: Int = 0
    ) {
        /** True when the sheet is editing an existing reminder (active or completed). */
        val isEditing: Boolean get() = editingId != null
    }

    private val _state = MutableStateFlow(UiState())
    val state: StateFlow<UiState> = _state.asStateFlow()

    /**
     * Resets the sheet for creating a new reminder. New reminders are attached to
     * [targetListId] — the list currently open on the main screen.
     */
    fun reset(targetListId: String = ReminderLists.SYSTEM_ID) {
        _state.value = UiState(listId = targetListId)
    }

    fun loadForEdit(reminder: Reminder) {
        // Legacy safety net: rows still carrying an hour interval but no unit repeat
        // become "every N hours", matching the database migration.
        val unit = if (reminder.repeatUnit != RepeatUnit.NONE) {
            reminder.repeatUnit
        } else if (reminder.repeatIntervalHours > 0) {
            RepeatUnit.HOUR
        } else {
            RepeatUnit.NONE
        }
        val intervalCount = if (reminder.repeatIntervalCount > 0) {
            reminder.repeatIntervalCount
        } else {
            reminder.repeatIntervalHours.coerceAtLeast(1)
        }
        _state.value = UiState(
            title = reminder.title,
            triggerAtEpoch = reminder.triggerAtEpoch,
            isFavorite = reminder.isFavorite,
            repeatEnabled = unit != RepeatUnit.NONE,
            repeatUnit = unit,
            repeatIntervalCount = intervalCount,
            repeatCount = reminder.repeatCount.coerceAtLeast(1),
            editingId = reminder.id,
            editingCompleted = false,
            // Editing never moves a reminder between lists.
            listId = reminder.listId,
            repeatAnchorEpoch = reminder.repeatAnchorEpoch,
            originalTriggerAtEpoch = reminder.triggerAtEpoch,
            originalRepeatUnit = reminder.repeatUnit,
            originalRepeatIntervalCount = reminder.repeatIntervalCount
        )
    }

    fun loadForEditCompleted(reminder: CompletedReminder) {
        _state.value = UiState(
            title = reminder.title,
            triggerAtEpoch = reminder.triggerAtEpoch,
            isFavorite = reminder.isFavorite,
            repeatEnabled = false,
            editingId = reminder.id,
            editingCompleted = true,
            listId = reminder.listId,
            originalTriggerAtEpoch = reminder.triggerAtEpoch,
            originalRepeatUnit = RepeatUnit.NONE,
            originalRepeatIntervalCount = 0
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
        val s = _state.value
        _state.value = if (value) {
            // Turning repetition on keeps the current unit or defaults to daily.
            val unit = if (s.repeatUnit != RepeatUnit.NONE) s.repeatUnit else RepeatUnit.DAY
            s.copy(repeatEnabled = true, repeatUnit = unit)
        } else {
            s.copy(repeatEnabled = false)
        }
    }

    fun onRepeatUnitChange(unit: Int) {
        val s = _state.value
        // Keep the interval count inside the new unit's range.
        val count = s.repeatIntervalCount.coerceIn(1, RepeatUnit.maxCount(unit))
        _state.value = s.copy(repeatUnit = unit, repeatIntervalCount = count)
    }

    fun onRepeatIntervalCountChange(value: Int) {
        val s = _state.value
        _state.value = s.copy(
            repeatIntervalCount = value.coerceIn(1, RepeatUnit.maxCount(s.repeatUnit))
        )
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
                val unit = if (s.repeatEnabled) s.repeatUnit else RepeatUnit.NONE
                val intervalCount = s.repeatIntervalCount.coerceIn(1, RepeatUnit.maxCount(unit))
                val repeating = unit != RepeatUnit.NONE
                val editingId = s.editingId

                // Completed rows do not retain repeat settings, so their baseline is no repeat.
                if (s.editingCompleted && editingId != null) {
                    val reactivated = app.reminderRepository.saveCompletedEdit(
                        editingId, s.title.trim(), s.triggerAtEpoch, s.isFavorite,
                        unit, intervalCount, if (repeating) s.repeatCount else 0
                    )
                    if (reactivated != null) ReminderScheduler.schedule(app, reactivated)
                    _state.value = s.copy(saved = true)
                    return@launch
                }

                val reminder = if (editingId != null) {
                    val existing = app.reminderRepository.getById(editingId)
                    if (existing != null) {
                        // The monthly anchor (the original series date) is refreshed
                        // whenever the user changes the date/time, and kept
                        // otherwise — so a clamped occurrence in a short month
                        // (e.g. Feb 28 for a Jan 31 anchor) never shifts the
                        // following occurrences (Mar 31, ...). Each reminder has
                        // its own anchor, so editing one never affects another.
                        val anchorChanged = s.originalTriggerAtEpoch != s.triggerAtEpoch
                        val anchor = if (!repeating) 0L
                        else if (anchorChanged || existing.repeatAnchorEpoch <= 0L) s.triggerAtEpoch
                        else existing.repeatAnchorEpoch
                        val updated = existing.copy(
                            title = s.title.trim(),
                            triggerAtEpoch = s.triggerAtEpoch,
                            isFavorite = s.isFavorite,
                            repeatIntervalHours = 0,
                            repeatCount = if (repeating) s.repeatCount else 0,
                            repeatLeft = if (!repeating) 0 else if (
                                existing.repeatUnit == unit &&
                                existing.repeatIntervalCount == intervalCount &&
                                existing.repeatCount == s.repeatCount
                            ) existing.repeatLeft else s.repeatCount,
                            repeatUnit = unit,
                            repeatIntervalCount = if (repeating) intervalCount else 0,
                            repeatAnchorEpoch = anchor
                            // listId is intentionally preserved: editing a reminder
                            // never moves it to another list.
                        )
                        app.reminderRepository.update(updated)
                        updated
                    } else {
                        throw IllegalStateException("Reminder no longer exists")
                    }
                } else {
                    // New reminders are attached to the list currently open.
                    app.reminderRepository.create(
                        title = s.title,
                        triggerAtEpoch = s.triggerAtEpoch,
                        isFavorite = s.isFavorite,
                        repeatUnit = unit,
                        repeatIntervalCount = intervalCount,
                        repeatCount = if (repeating) s.repeatCount else 0,
                        listId = s.listId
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
    }
}

class CreateReminderViewModelFactory(private val app: RemindersApplication) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T =
        CreateReminderViewModel(app) as T
}