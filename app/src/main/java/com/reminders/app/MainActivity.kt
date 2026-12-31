package com.reminders.app

import android.Manifest
import android.content.Context
import android.content.Intent
import android.app.LocaleManager
import android.content.pm.PackageManager
import android.os.LocaleList
import com.reminders.app.alarm.NotificationHelper
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.lifecycle.lifecycleScope
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatDelegate
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.core.content.ContextCompat
import com.reminders.app.alarm.ReminderScheduler
import com.reminders.app.data.AppLanguage
import com.reminders.app.data.ThemeMode
import com.reminders.app.ui.AppRoot
import com.reminders.app.widget.RemindersWidgetProvider
import com.reminders.app.widget.RemindersWidgetService
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import java.util.Locale

class MainActivity : ComponentActivity() {

    private val app: RemindersApplication by lazy { RemindersApplication.from(this) }

    private val notificationPermissionLauncher =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { /* granted or not */ }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        applyPersistedLocale()
        applyPersistedTheme()
        enableEdgeToEdge()
        requestNotificationPermissionIfNeeded()

        if (savedInstanceState == null) handleWidgetIntent(intent)

        // Re-inflate already-placed widgets: after an app update the launcher can
        // keep showing the previous layout/wiring until the next host update.
        // Runs off the main thread and never propagates exceptions: a widget
        // problem must never prevent the app from starting.
        lifecycleScope.launch(kotlinx.coroutines.Dispatchers.IO) {
            runCatching {
                RemindersWidgetProvider.updateAll(this@MainActivity)
                RemindersWidgetService.requestRefresh(this@MainActivity)
            }
        }

        setContent {
            var themeMode by remember {
                mutableStateOf(runBlocking { app.settingsRepository.getThemeSnapshot() })
            }

            AppRoot(
                app = app,
                themeMode = themeMode,
                onThemeChanged = { newMode ->
                    themeMode = newMode
                    applyThemeMode(newMode)
                },
                onLanguageChanged = { newLanguage ->
                    applyLocale(newLanguage)
                }
            )
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleWidgetIntent(intent)
    }

    private fun handleWidgetIntent(intent: Intent?) {
        if (intent == null) return
        val reminderId = intent.getStringExtra(EXTRA_OPEN_REMINDER_ID)
        if (!reminderId.isNullOrBlank()) {
            app.editRequestChannel.trySend(reminderId)
        } else if (intent.getBooleanExtra(EXTRA_OPEN_CREATE, false)) {
            app.createRequestChannel.trySend(Unit)
        }
        intent.removeExtra(EXTRA_OPEN_REMINDER_ID)
        intent.removeExtra(EXTRA_OPEN_CREATE)
    }

    override fun onResume() {
        super.onResume()
        // Re-check exact-alarm access whenever the app returns to the foreground
        // (e.g. after the user granted "Alarms & reminders" in settings) and restore
        // the schedule so reminders fire while the device is idle.
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && ReminderScheduler.canScheduleExact(this)) {
            app.applicationScope.launch {
                app.reminderRepository.getAll()
                    .forEach { ReminderScheduler.schedule(app, it) }
            }
        }
    }

    /** Requests POST_NOTIFICATIONS on Android 13+ (API 33+). */
    private fun requestNotificationPermissionIfNeeded() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                this, Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) {
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }

    private fun applyPersistedLocale() {
        val language = runBlocking { app.settingsRepository.getLanguageSnapshot() }
        applyLocale(language)
    }

    private fun applyLocale(language: AppLanguage) {
        // Platform per-app locales (API 33+; minSdk here is 34): persisted
        // system-wide and applied to every component of the app. AppCompat's
        // setApplicationLocales only reaches AppCompat activities, and this app
        // uses a plain ComponentActivity with a platform theme.
        val locales = when (language) {
            AppLanguage.RUSSIAN -> LocaleList.forLanguageTags("ru")
            AppLanguage.ENGLISH -> LocaleList.forLanguageTags("en")
            AppLanguage.SYSTEM -> LocaleList()
        }
        getSystemService(LocaleManager::class.java).setApplicationLocales(locales)
        // Channel name/description and widget text follow the new locale.
        NotificationHelper(this).createChannel()
        app.refreshWidget()
    }

    private fun applyPersistedTheme() {
        val mode = runBlocking { app.settingsRepository.getThemeSnapshot() }
        applyThemeMode(mode)
    }

    private fun applyThemeMode(mode: ThemeMode) {
        AppCompatDelegate.setDefaultNightMode(
            when (mode) {
                ThemeMode.LIGHT -> AppCompatDelegate.MODE_NIGHT_NO
                ThemeMode.DARK -> AppCompatDelegate.MODE_NIGHT_YES
                ThemeMode.SYSTEM -> AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM
            }
        )
    }

    companion object {
        const val EXTRA_OPEN_CREATE = "extra_open_create"
        const val EXTRA_OPEN_REMINDER_ID = "extra_open_reminder_id"

        fun start(context: Context) {
            context.startActivity(
                Intent(context, MainActivity::class.java).apply {
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                }
            )
        }
    }
}
