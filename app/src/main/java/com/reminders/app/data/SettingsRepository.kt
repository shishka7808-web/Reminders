package com.reminders.app.data

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.settingsDataStore by preferencesDataStore(name = "settings")

enum class ThemeMode { LIGHT, DARK, SYSTEM }

enum class AppLanguage { SYSTEM, RUSSIAN, ENGLISH }

/** Clock display preference for reminder times (creation sheet, lists, widget). */
enum class AppTimeFormat { SYSTEM, H24, H12 }

/**
 * User preferences persisted with DataStore:
 * - language (system / russian / english)
 * - theme (light / dark / system)
 * - notification sound URI (empty = system default)
 * - currently selected reminder list (persisted across restarts)
 */
class SettingsRepository(private val context: Context) {

    private object Keys {
        val LANGUAGE = stringPreferencesKey("language")
        val THEME = stringPreferencesKey("theme")
        val SOUND = stringPreferencesKey("sound_uri")
        val BACKGROUND = stringPreferencesKey("background_uri")
        val BACKGROUND_BLUR = booleanPreferencesKey("background_blur")
        val BACKGROUND_DIM_ENABLED = booleanPreferencesKey("background_dim_enabled")
        val BACKGROUND_BLUR_STRENGTH = intPreferencesKey("background_blur_strength")
        val BACKGROUND_DIM = intPreferencesKey("background_dim")
        val TIME_FORMAT = stringPreferencesKey("time_format")
        val WIDGET_LIST_ID = stringPreferencesKey("widget_list_id")
        val SELECTED_LIST = stringPreferencesKey("selected_list_id")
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

    /**
     * Wallpaper blur strength in percent (0..100). Scales the blur radius linearly;
     * 100 = the classic fixed blur. Defaults to 100 so existing looks are kept.
     */
    val backgroundBlurStrength: Flow<Int> = context.settingsDataStore.data.map { p ->
        (p[Keys.BACKGROUND_BLUR_STRENGTH] ?: 100).coerceIn(0, 100)
    }

    /**
     * Whether the background dimming overlay is enabled. Defaults to false.
     */
    val backgroundDimEnabled: Flow<Boolean> = context.settingsDataStore.data.map { p ->
        p[Keys.BACKGROUND_DIM_ENABLED] ?: false
    }

    /**
     * Background dimming strength in percent (0..100): a black overlay drawn
     * above the wallpaper, below the UI content. Only applied while enabled.
     */
    val backgroundDim: Flow<Int> = context.settingsDataStore.data.map { p ->
        (p[Keys.BACKGROUND_DIM] ?: 50).coerceIn(0, 100)
    }

    /** Clock display format for reminder times. Defaults to the system one. */
    val timeFormat: Flow<AppTimeFormat> = context.settingsDataStore.data.map { p ->
        runCatching { AppTimeFormat.valueOf(p[Keys.TIME_FORMAT] ?: "") }
            .getOrDefault(AppTimeFormat.SYSTEM)
    }

    /** The reminder list currently shown by the home-screen widget. */
    val widgetListId: Flow<String> = context.settingsDataStore.data.map { p ->
        p[Keys.WIDGET_LIST_ID]?.takeIf { it.isNotBlank() } ?: ReminderLists.SYSTEM_ID
    }

    /**
     * The id of the reminder list currently open on the main screen. Falls back to
     * the protected main list when unset or when the stored list no longer exists.
     */
    val selectedListId: Flow<String> = context.settingsDataStore.data.map { p ->
        p[Keys.SELECTED_LIST]?.takeIf { it.isNotBlank() } ?: ReminderLists.SYSTEM_ID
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

    suspend fun setBackgroundBlurStrength(strength: Int) {
        context.settingsDataStore.edit { it[Keys.BACKGROUND_BLUR_STRENGTH] = strength.coerceIn(0, 100) }
    }

    suspend fun setBackgroundDim(strength: Int) {
        context.settingsDataStore.edit { it[Keys.BACKGROUND_DIM] = strength.coerceIn(0, 100) }
    }

    suspend fun setBackgroundDimEnabled(enabled: Boolean) {
        context.settingsDataStore.edit { it[Keys.BACKGROUND_DIM_ENABLED] = enabled }
    }

    suspend fun setTimeFormat(format: AppTimeFormat) {
        context.settingsDataStore.edit { it[Keys.TIME_FORMAT] = format.name }
    }

    suspend fun setWidgetListId(id: String) {
        context.settingsDataStore.edit { it[Keys.WIDGET_LIST_ID] = id }
    }

    suspend fun getTimeFormatSnapshot(): AppTimeFormat {
        val p = context.settingsDataStore.data.first()
        return runCatching { AppTimeFormat.valueOf(p[Keys.TIME_FORMAT] ?: "") }
            .getOrDefault(AppTimeFormat.SYSTEM)
    }

    suspend fun getWidgetListIdSnapshot(): String =
        context.settingsDataStore.data.first()[Keys.WIDGET_LIST_ID]
            ?.takeIf { it.isNotBlank() } ?: ReminderLists.SYSTEM_ID

    suspend fun setSelectedListId(id: String) {
        context.settingsDataStore.edit { it[Keys.SELECTED_LIST] = id }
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

    suspend fun getSelectedListIdSnapshot(): String =
        context.settingsDataStore.data.first()[Keys.SELECTED_LIST]
            ?.takeIf { it.isNotBlank() } ?: ReminderLists.SYSTEM_ID
}
