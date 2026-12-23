package com.reminders.app.ui

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalConfiguration
import java.util.Locale

/**
 * Locale the app UI is currently rendered in.
 *
 * Reads the locale from the active configuration instead of [Locale.getDefault]:
 * with per-app locales (Android 13+) the JVM-wide default is not guaranteed to
 * follow the app's locale, while the configuration always does. Date and
 * repeat labels formatted with it therefore switch language together with the
 * rest of the UI, live.
 */
@Composable
fun appLocale(): Locale = pickLocale(LocalConfiguration.current.locales)

/** Same as [appLocale] for non-composable contexts (services, receivers). */
fun contextAppLocale(context: Context): Locale =
    pickLocale(context.resources.configuration.locales)

private fun pickLocale(locales: android.os.LocaleList?): Locale =
    if (locales != null && !locales.isEmpty) locales.get(0) else Locale.getDefault()