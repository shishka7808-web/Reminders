package com.reminders.app.ui

import android.content.Context
import android.net.Uri
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableStateOf
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.reminders.app.RemindersApplication
import com.reminders.app.alarm.ReminderScheduler
import com.reminders.app.backup.BackupManager
import com.reminders.app.backup.BackupStore
import com.reminders.app.data.AppLanguage
import com.reminders.app.data.ThemeMode
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class SettingsViewModel(
    private val app: RemindersApplication
) : ViewModel() {

    data class UiState(
        val language: AppLanguage = AppLanguage.SYSTEM,
        val theme: ThemeMode = ThemeMode.SYSTEM,
        val soundUri: String = "",
        val backgroundUri: String = "",
        val backgroundBlur: Boolean = false,
        val message: String? = null,
        val exportPath: String? = null,
        val exporting: Boolean = false
    )

    private val _state = mutableStateOf(UiState())
    val state: State<UiState> = _state

    init {
        viewModelScope.launch {
            app.settingsRepository.language.collect { _state.value = _state.value.copy(language = it) }
        }
        viewModelScope.launch {
            app.settingsRepository.theme.collect { _state.value = _state.value.copy(theme = it) }
        }
        viewModelScope.launch {
            app.settingsRepository.soundUri.collect { _state.value = _state.value.copy(soundUri = it) }
        }
        viewModelScope.launch {
            app.settingsRepository.backgroundUri.collect { _state.value = _state.value.copy(backgroundUri = it) }
        }
        viewModelScope.launch {
            app.settingsRepository.backgroundBlur.collect { _state.value = _state.value.copy(backgroundBlur = it) }
        }
    }

    /** Persists the language first and invokes [onPersisted] only after the
     * write is committed, so a locale-driven activity recreate can never read
     * a stale value and revert the user's choice. */
    fun setLanguage(language: AppLanguage, onPersisted: (() -> Unit)? = null) {
        viewModelScope.launch {
            app.settingsRepository.setLanguage(language)
            app.refreshWidget()
            onPersisted?.invoke()
        }
    }

    fun setTheme(mode: ThemeMode) {
        viewModelScope.launch {
            app.settingsRepository.setTheme(mode)
            app.refreshWidget()
        }
    }

    fun setSound(uri: String) {
        viewModelScope.launch {
            app.settingsRepository.setSoundUri(uri)
        }
    }

    fun setBackground(uri: String) {
        viewModelScope.launch { app.settingsRepository.setBackgroundUri(uri) }
    }

    fun setBackgroundBlur(enabled: Boolean) {
        viewModelScope.launch { app.settingsRepository.setBackgroundBlur(enabled) }
    }

    fun export() {
        if (_state.value.exporting || _state.value.exportPath != null) return
        _state.value = _state.value.copy(exporting = true, message = null)
        viewModelScope.launch {
            val result = runCatching {
                withContext(Dispatchers.IO) {
                    val reminders = app.reminderRepository.getAll()
                    BackupStore.save(app, reminders, automatic = false)
                }
            }
            _state.value = _state.value.copy(
                exporting = false,
                message = if (result.isFailure) "export_failed" else null,
                exportPath = result.getOrNull()
            )
        }
    }

    /**
     * Imports reminders from a user-selected JSON file.
     * @param replace when true the existing list is replaced, otherwise imported
     * reminders are merged (existing ids are kept, duplicates skipped).
     */
    fun import(context: Context, uri: Uri, replace: Boolean) {
        viewModelScope.launch {
            val result = runCatching {
                withContext(Dispatchers.IO) {
                    val text = app.contentResolver.openInputStream(uri)?.use {
                        it.readBytes().toString(Charsets.UTF_8)
                    } ?: throw IllegalStateException("Cannot read file")
                    val imported = BackupManager.parse(text)
                    val previous = if (replace) app.reminderRepository.getAll() else emptyList()
                    app.reminderRepository.importReminders(imported, replace)
                    previous.forEach {
                        ReminderScheduler.cancel(app, it.id)
                        ReminderScheduler.cancelNotification(app, it.id)
                    }
                    app.reminderRepository.getAll()
                        .forEach { ReminderScheduler.schedule(app, it) }
                }
            }
            _state.value = _state.value.copy(
                message = when {
                    result.isSuccess -> "import_success"
                    result.exceptionOrNull() is BackupManager.BackupParseException -> "import_invalid"
                    else -> "import_failed"
                }
            )
        }
    }

    fun clearMessage() {
        _state.value = _state.value.copy(message = null)
    }

    fun clearExportPath() { _state.value = _state.value.copy(exportPath = null) }
}

class SettingsViewModelFactory(private val app: RemindersApplication) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T =
        SettingsViewModel(app) as T
}

