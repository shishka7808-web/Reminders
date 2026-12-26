package com.reminders.app.data

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.settingsDataStore by preferencesDataStore(name = "settings")

enum class ThemeMode { LIGHT, DARK, SYSTEM }

enum class AppLanguage { SYSTEM, RUSSIAN, ENGLISH }

/**
 * User preferences persisted with DataStore:
 * - language (system / russian / english)
 * - theme (light / dark / system)
 * - notification sound URI (empty = system default)
 */
class SettingsRepository(private val context: Context) {

    private object Keys {
        val LANGUAGE = stringPreferencesKey("language")
        val THEME = stringPreferencesKey("theme")
        val SOUND = stringPreferencesKey("sound_uri")
        val BACKGROUND = stringPreferencesKey("background_uri")
        val BACKGROUND_BLUR = booleanPreferencesKey("background_blur")
    }

    val language: Flow<AppLanguage> = context.settingsDataStore.data.map { p ->
        runCatching { AppLanguage.valueOf(p[Keys.LANGUAGE] ?: "") }
            .getOrDefault(AppLanguage.SYSTEM)
    }

    val theme: Flow<ThemeMode> = context.settingsDataStore.data.map { p ->
        runCatching { ThemeMode.valueOf(p[Keys.THEME] ?: "") }
            .getOrDefault(ThemeMode.SYSTEM)
    }

    val soundUri: Flow<String> = context.settingsDataStore.data.map { p ->
        p[Keys.SOUND] ?: ""
    }

    val backgroundUri: Flow<String> = context.settingsDataStore.data.map { p ->
        p[Keys.BACKGROUND] ?: ""
    }

    /** Whether the app background image is blurred. Defaults to false. */
    val backgroundBlur: Flow<Boolean> = context.settingsDataStore.data.map { p ->
        p[Keys.BACKGROUND_BLUR] ?: false
    }

    suspend fun setLanguage(language: AppLanguage) {
        context.settingsDataStore.edit { it[Keys.LANGUAGE] = language.name }
    }

    suspend fun setTheme(mode: ThemeMode) {
        context.settingsDataStore.edit { it[Keys.THEME] = mode.name }
    }

    suspend fun setSoundUri(uri: String) {
        context.settingsDataStore.edit { it[Keys.SOUND] = uri }
    }

    suspend fun setBackgroundUri(uri: String) {
        context.settingsDataStore.edit { it[Keys.BACKGROUND] = uri }
    }

    suspend fun setBackgroundBlur(enabled: Boolean) {
        context.settingsDataStore.edit { it[Keys.BACKGROUND_BLUR] = enabled }
    }

    suspend fun getLanguageSnapshot(): AppLanguage {
        val p = context.settingsDataStore.data.first()
        return runCatching { AppLanguage.valueOf(p[Keys.LANGUAGE] ?: "") }
            .getOrDefault(AppLanguage.SYSTEM)
    }

    suspend fun getThemeSnapshot(): ThemeMode {
        val p = context.settingsDataStore.data.first()
        return runCatching { ThemeMode.valueOf(p[Keys.THEME] ?: "") }
            .getOrDefault(ThemeMode.SYSTEM)
    }

    suspend fun getSoundSnapshot(): String =
        context.settingsDataStore.data.first()[Keys.SOUND] ?: ""

    suspend fun getBackgroundSnapshot(): String =
        context.settingsDataStore.data.first()[Keys.BACKGROUND] ?: ""

    suspend fun getBackgroundBlurSnapshot(): Boolean =
        context.settingsDataStore.data.first()[Keys.BACKGROUND_BLUR] ?: false
}
