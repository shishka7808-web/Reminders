package com.reminders.app.ui

import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.Spring
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.compose.currentBackStackEntryAsState
import com.reminders.app.RemindersApplication
import com.reminders.app.data.AppLanguage
import com.reminders.app.data.CompletedReminder
import com.reminders.app.data.Reminder
import com.reminders.app.data.ThemeMode
import com.reminders.app.ui.screens.CreateReminderSheet
import com.reminders.app.ui.screens.MainScreen
import com.reminders.app.ui.screens.SettingsScreen
import com.reminders.app.ui.theme.RemindersTheme
import com.reminders.app.ui.components.LiquidBottomNavigation
import com.reminders.app.ui.components.UserBackground
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.runtime.collectAsState
import dev.chrisbanes.haze.hazeSource
import dev.chrisbanes.haze.rememberHazeState

object Routes {
    const val MAIN = "main"
    const val SETTINGS = "settings"
}

@Composable
fun AppRoot(
    app: RemindersApplication,
    themeMode: ThemeMode,
    onThemeChanged: (ThemeMode) -> Unit,
    onLanguageChanged: (AppLanguage) -> Unit,
) {
    RemindersTheme(themeMode = themeMode) {
        val navController = rememberNavController()
        val backStackEntry by navController.currentBackStackEntryAsState()
        val backgroundUri by app.settingsRepository.backgroundUri.collectAsState(initial = "")
        val backgroundBlur by app.settingsRepository.backgroundBlur.collectAsState(initial = false)
        val listVm: ReminderListViewModel = androidx.lifecycle.viewmodel.compose.viewModel(
            factory = ReminderListViewModel.Factory(app)
        )
        var showCreateSheet by remember { mutableStateOf(false) }
        var editReminder by remember { mutableStateOf<Reminder?>(null) }
        var editCompleted by remember { mutableStateOf<CompletedReminder?>(null) }
        val sheetVisibility by animateFloatAsState(
            targetValue = if (showCreateSheet) 1f else 0f,
            animationSpec = tween(260),
            label = "sheet backdrop"
        )

        LaunchedEffect(app) {
            app.settingsRepository.theme.collect {
                app.refreshWidget()
            }
        }

        // Both initial and subsequent widget requests are buffered until composition.
        LaunchedEffect(Unit) {
            for (request in app.createRequestChannel) {
                editReminder = null
                editCompleted = null
                showCreateSheet = true
            }
        }

        LaunchedEffect(Unit) {
            for (id in app.editRequestChannel) {
                val reminder = app.reminderRepository.getById(id) ?: continue
                editReminder = reminder
                editCompleted = null
                showCreateSheet = true
            }
        }

        UserBackground(
            uriString = backgroundUri,
            backdropBlurRadius = if (showCreateSheet) 18f else 0f,
            wallpaperBlur = backgroundBlur
        ) {
        // Haze 2: the NavHost content is the blur source for the floating dock,
        // giving it a live hardware backdrop blur while the list scrolls.
        val hazeState = rememberHazeState()
        Box(Modifier.fillMaxSize()) {
            Box(Modifier.fillMaxSize().hazeSource(hazeState)) {
            NavHost(
                navController = navController,
                startDestination = Routes.MAIN,
                enterTransition = { fadeIn(tween(210)) + slideInHorizontally(spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMediumLow)) { it / 7 } },
                exitTransition = { fadeOut(tween(180)) + slideOutHorizontally(tween(240)) { -it / 10 } },
                popEnterTransition = { fadeIn(tween(210)) + slideInHorizontally(spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMediumLow)) { -it / 10 } },
                popExitTransition = { fadeOut(tween(180)) + slideOutHorizontally(tween(240)) { it / 7 } },
            ) {
            composable(Routes.MAIN) {
                MainScreen(
                    viewModel = listVm,
                    onAddClick = {
                        editReminder = null
                        editCompleted = null
                        showCreateSheet = true
                    },
                    onEditReminder = { reminder ->
                        editReminder = reminder
                        editCompleted = null
                        showCreateSheet = true
                    },
                    onEditCompleted = { completed ->
                        editCompleted = completed
                        editReminder = null
                        showCreateSheet = true
                    },
                    onSettingsClick = { navController.navigate(Routes.SETTINGS) }
                )
            }
            composable(Routes.SETTINGS) {
                SettingsScreen(
                    app = app,
                    onBack = { navController.popBackStack() },
                    onThemeChanged = onThemeChanged,
                    onLanguageChanged = onLanguageChanged
                )
            }
            }
            }
            LiquidBottomNavigation(
                hazeState = hazeState,
                selected = if (backStackEntry?.destination?.route == Routes.SETTINGS) "settings" else "main",
                onHome = { navController.navigate(Routes.MAIN) { popUpTo(Routes.MAIN) { inclusive = false } } },
                onAdd = {
                    editReminder = null
                    editCompleted = null
                    showCreateSheet = true
                },
                onSettings = { navController.navigate(Routes.SETTINGS) },
                modifier = Modifier.align(Alignment.BottomCenter).navigationBarsPadding().padding(bottom = 16.dp)
            )
        }
        }

        if (showCreateSheet) {
            // Scrim is animated with the sheet; the content itself remains visible
            // beneath it instead of being replaced by an opaque panel.
            CreateReminderSheet(
                app = app,
                editReminder = editReminder,
                editCompleted = editCompleted,
                onDismiss = {
                    showCreateSheet = false
                    editReminder = null
                    editCompleted = null
                }
            )
        }
    }
}
