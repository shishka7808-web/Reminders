package com.reminders.app.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.animation.animateColorAsState
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import com.reminders.app.data.ThemeMode

/** Google Stitch light scheme — 30 roles, verbatim from the Stitch export. */
private val StitchLightScheme: ColorScheme = lightColorScheme(
    primary = StitchLight.primary,
    onPrimary = StitchLight.onPrimary,
    primaryContainer = StitchLight.primaryContainer,
    onPrimaryContainer = StitchLight.onPrimaryContainer,
    secondary = StitchLight.secondary,
    onSecondary = StitchLight.onSecondary,
    secondaryContainer = StitchLight.secondaryContainer,
    onSecondaryContainer = StitchLight.onSecondaryContainer,
    tertiary = StitchLight.tertiary,
    onTertiary = StitchLight.onTertiary,
    tertiaryContainer = StitchLight.tertiaryContainer,
    onTertiaryContainer = StitchLight.onTertiaryContainer,
    error = StitchLight.error,
    onError = StitchLight.onError,
    errorContainer = StitchLight.errorContainer,
    onErrorContainer = StitchLight.onErrorContainer,
    background = StitchLight.background,
    onBackground = StitchLight.onBackground,
    surface = StitchLight.surface,
    onSurface = StitchLight.onSurface,
    surfaceDim = StitchLight.surfaceDim,
    surfaceBright = StitchLight.surfaceBright,
    surfaceContainerLowest = StitchLight.surfaceContainerLowest,
    surfaceContainerLow = StitchLight.surfaceContainerLow,
    surfaceContainer = StitchLight.surfaceContainer,
    surfaceContainerHigh = StitchLight.surfaceContainerHigh,
    surfaceContainerHighest = StitchLight.surfaceContainerHighest,
    surfaceVariant = StitchLight.surfaceVariant,
    onSurfaceVariant = StitchLight.onSurfaceVariant,
    outline = StitchLight.outline,
    outlineVariant = StitchLight.outlineVariant,
    inverseSurface = StitchLight.inverseSurface,
    inverseOnSurface = StitchLight.inverseOnSurface,
    inversePrimary = StitchLight.inversePrimary,
    scrim = StitchLight.scrim
)

/** Google Stitch dark scheme — 30 roles, verbatim from the Stitch export. */
private val StitchDarkScheme: ColorScheme = darkColorScheme(
    primary = StitchDark.primary,
    onPrimary = StitchDark.onPrimary,
    primaryContainer = StitchDark.primaryContainer,
    onPrimaryContainer = StitchDark.onPrimaryContainer,
    secondary = StitchDark.secondary,
    onSecondary = StitchDark.onSecondary,
    secondaryContainer = StitchDark.secondaryContainer,
    onSecondaryContainer = StitchDark.onSecondaryContainer,
    tertiary = StitchDark.tertiary,
    onTertiary = StitchDark.onTertiary,
    tertiaryContainer = StitchDark.tertiaryContainer,
    onTertiaryContainer = StitchDark.onTertiaryContainer,
    error = StitchDark.error,
    onError = StitchDark.onError,
    errorContainer = StitchDark.errorContainer,
    onErrorContainer = StitchDark.onErrorContainer,
    background = StitchDark.background,
    onBackground = StitchDark.onBackground,
    surface = StitchDark.surface,
    onSurface = StitchDark.onSurface,
    surfaceDim = StitchDark.surfaceDim,
    surfaceBright = StitchDark.surfaceBright,
    surfaceContainerLowest = StitchDark.surfaceContainerLowest,
    surfaceContainerLow = StitchDark.surfaceContainerLow,
    surfaceContainer = StitchDark.surfaceContainer,
    surfaceContainerHigh = StitchDark.surfaceContainerHigh,
    surfaceContainerHighest = StitchDark.surfaceContainerHighest,
    surfaceVariant = StitchDark.surfaceVariant,
    onSurfaceVariant = StitchDark.onSurfaceVariant,
    outline = StitchDark.outline,
    outlineVariant = StitchDark.outlineVariant,
    inverseSurface = StitchDark.inverseSurface,
    inverseOnSurface = StitchDark.inverseOnSurface,
    inversePrimary = StitchDark.inversePrimary,
    scrim = StitchDark.scrim
)

@Composable
fun RemindersTheme(
    themeMode: ThemeMode,
    content: @Composable () -> Unit
) {
    val darkTheme = when (themeMode) {
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
    }
    val target = if (darkTheme) StitchDarkScheme else StitchLightScheme
    val colorScheme = target.copy(
        primary = animateColorAsState(target.primary, label = "primary").value,
        background = animateColorAsState(target.background, label = "background").value,
        surface = animateColorAsState(target.surface, label = "surface").value,
        onSurface = animateColorAsState(target.onSurface, label = "onSurface").value,
        onBackground = animateColorAsState(target.onBackground, label = "onBackground").value,
        onSurfaceVariant = animateColorAsState(target.onSurfaceVariant, label = "onSurfaceVariant").value
    )
    MaterialTheme(
        colorScheme = colorScheme,
        typography = AppTypography,
        content = content
    )
}