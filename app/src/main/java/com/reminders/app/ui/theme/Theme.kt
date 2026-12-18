package com.reminders.app.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.animation.animateColorAsState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import com.reminders.app.data.ThemeMode

private val DarkColors = darkColorScheme(
    primary = AccentBlue,
    onPrimary = InkBackground,
    secondary = AccentViolet,
    onSecondary = InkBackground,
    background = InkBackground,
    onBackground = TextPrimary,
    surface = InkSurface,
    onSurface = TextPrimary,
    surfaceVariant = GlassHighlight,
    onSurfaceVariant = TextSecondary,
    outline = GlassBorderStrong
)

private val LightColors = lightColorScheme(
    primary = LightAccentBlue,
    onPrimary = LightSurface,
    secondary = LightAccentBlue,
    onSecondary = LightSurface,
    background = LightBackground,
    onBackground = LightTextPrimary,
    surface = LightSurface,
    onSurface = LightTextPrimary,
    surfaceVariant = LightSurface,
    onSurfaceVariant = LightTextSecondary,
    outline = Color_LightBorder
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
    val target = if (darkTheme) DarkColors else LightColors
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
