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
import com.reminders.app.backup.BackupExporter
import com.reminders.app.data.AppLanguage
import com.reminders.app.data.AppTimeFormat
import com.reminders.app.data.ReminderLists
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
        val backgroundBlurStrength: Int = 100,
        val backgroundDimEnabled: Boolean = false,
        val backgroundDim: Int = 0,
        val timeFormat: AppTimeFormat = AppTimeFormat.SYSTEM,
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
        viewModelScope.launch {
            app.settingsRepository.backgroundBlurStrength.collect {
                _state.value = _state.value.copy(backgroundBlurStrength = it)
            }
        }
        viewModelScope.launch {
            app.settingsRepository.backgroundDimEnabled.collect {
                _state.value = _state.value.copy(backgroundDimEnabled = it)
            }
        }
        viewModelScope.launch {
            app.settingsRepository.backgroundDim.collect {
                _state.value = _state.value.copy(backgroundDim = it)
            }
        }
        viewModelScope.launch {
            app.settingsRepository.timeFormat.collect {
                _state.value = _state.value.copy(timeFormat = it)
            }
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

    fun setBackgroundBlurStrength(strength: Int) {
        viewModelScope.launch { app.settingsRepository.setBackgroundBlurStrength(strength) }
    }

    fun setBackgroundDim(strength: Int) {
        viewModelScope.launch { app.settingsRepository.setBackgroundDim(strength) }
    }

    fun setBackgroundDimEnabled(enabled: Boolean) {
        viewModelScope.launch { app.settingsRepository.setBackgroundDimEnabled(enabled) }
    }

    fun setTimeFormat(format: AppTimeFormat) {
        viewModelScope.launch { app.settingsRepository.setTimeFormat(format) }
    }

    fun export() {
        if (_state.value.exporting || _state.value.exportPath != null) return
        _state.value = _state.value.copy(exporting = true, message = null)
        viewModelScope.launch {
            val result = runCatching {
                // Same pipeline as the automatic daily backup: identical data and
                // format, saved into the fixed public folder Documents/Напоминания.
                val saved = BackupExporter.export(app, automatic = false)
                "${app.getString(com.reminders.app.R.string.backup_folder_path)}/${saved.fileName}"
            }
            _state.value = _state.value.copy(
                exporting = false,
                message = if (result.isFailure) "export_failed" else null,
                exportPath = result.getOrNull()
            )
        }
    }

    /**
     * Imports a backup from a user-selected JSON file (any directory the system
     * file picker can reach, e.g. Documents/Напоминания or a file received via a
     * messenger).
     *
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
                    // Validate the whole file (lists, reminders, completed entries
                    // and their list references) before touching the database, so a
                    // corrupt or unsuitable file can never destroy current data.
                    val data = BackupManager.parse(text)
                    val previous = if (replace) app.reminderRepository.getAll() else emptyList()
                    // Atomic restore of lists + reminders + completed occurrences.
                    app.reminderRepository.importBackup(data, replace)
                    previous.forEach {
                        ReminderScheduler.cancel(app, it.id)
                        ReminderScheduler.cancelNotification(app, it.id)
                    }
                    // Re-schedule everything that is now stored (idempotent for
                    // reminders that survived), and repair the list state.
                    app.reminderRepository.getAll()
                        .forEach { ReminderScheduler.schedule(app, it) }
                    app.reminderListRepository.ensureSystemList()
                    val selected = app.settingsRepository.getSelectedListIdSnapshot()
                    if (app.reminderListRepository.getById(selected) == null) {
                        app.settingsRepository.setSelectedListId(ReminderLists.SYSTEM_ID)
                    }
                    app.refreshWidget()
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
