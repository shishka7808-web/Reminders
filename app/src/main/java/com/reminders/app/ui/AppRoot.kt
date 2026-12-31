package com.reminders.app.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.Spring
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.compose.currentBackStackEntryAsState
import com.reminders.app.R
import com.reminders.app.RemindersApplication
import com.reminders.app.data.AppLanguage
import com.reminders.app.data.CompletedReminder
import com.reminders.app.data.Reminder
import com.reminders.app.data.ReminderList
import com.reminders.app.data.ThemeMode
import com.reminders.app.ui.screens.CreateReminderSheet
import com.reminders.app.ui.screens.MainScreen
import com.reminders.app.ui.screens.SettingsScreen
import com.reminders.app.ui.theme.RemindersTheme
import com.reminders.app.ui.components.LiquidBottomNavigation
import com.reminders.app.ui.components.ListDeleteDialog
import com.reminders.app.ui.components.ListEditDialog
import com.reminders.app.ui.components.ListsDrawer
import com.reminders.app.ui.components.Motion
import com.reminders.app.ui.components.UserBackground
import com.reminders.app.ui.components.BACKGROUND_DIM_MAX_ALPHA
import com.reminders.app.ui.components.WALLPAPER_BLUR_MAX_PX

import com.reminders.app.ui.glass.LocalAppBackdrop
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.runtime.collectAsState
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberCombinedBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop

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
        val backgroundBlurStrength by app.settingsRepository.backgroundBlurStrength.collectAsState(initial = 100)
        val backgroundDimEnabled by app.settingsRepository.backgroundDimEnabled.collectAsState(initial = false)
        val backgroundDim by app.settingsRepository.backgroundDim.collectAsState(initial = 0)
        val listVm: ReminderListViewModel = androidx.lifecycle.viewmodel.compose.viewModel(
            factory = ReminderListViewModel.Factory(app)
        )
        val listsVm: ListsViewModel = androidx.lifecycle.viewmodel.compose.viewModel(
            factory = ListsViewModel.Factory(app)
        )
        val lists by listsVm.lists.collectAsState()
        val selectedListId by listsVm.selectedListId.collectAsState()
        var showCreateSheet by remember { mutableStateOf(false) }
        var editReminder by remember { mutableStateOf<Reminder?>(null) }
        var editCompleted by remember { mutableStateOf<CompletedReminder?>(null) }
        // Reminder-lists side menu state.
        var showListsDrawer by remember { mutableStateOf(false) }
        var pendingDeleteList by remember { mutableStateOf<ReminderList?>(null) }
        var editingList by remember { mutableStateOf<ReminderList?>(null) }
        var showCreateListDialog by remember { mutableStateOf(false) }
        // Subtitle shown under the main title for custom lists (null = main list).
        val currentListName = lists.firstOrNull { it.id == selectedListId }
            ?.takeIf { !it.isSystem }?.name
        val onMainRoute = backStackEntry?.destination?.route == Routes.MAIN

        // Liquid Glass backdrop sources (io.github.kyant0 backdrop). The ambient
        // wallpaper/aurora layer and the scrolling screen content are each recorded
        // into a LayerBackdrop; the floating dock samples both, so it genuinely
        // refracts and blurs whatever lies beneath it — Apple-style Liquid Glass.
        val wallpaperBackdrop = rememberLayerBackdrop()
        val listBackdrop = rememberLayerBackdrop()
        val appBackdrop = rememberCombinedBackdrop(wallpaperBackdrop, listBackdrop)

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

        CompositionLocalProvider(LocalAppBackdrop provides appBackdrop) {
            UserBackground(
                uriString = backgroundUri,
                // The wallpaper and everything above it blur while the create sheet
                // or the lists drawer is open; the drawer panel itself stays sharp.
                backdropBlurRadius = if (showCreateSheet || showListsDrawer) 18f else 0f,
                wallpaperBlurRadiusPx =
                    if (backgroundBlur) backgroundBlurStrength / 100f * WALLPAPER_BLUR_MAX_PX else 0f,
                dimAlpha = if (backgroundDimEnabled) backgroundDim / 100f * BACKGROUND_DIM_MAX_ALPHA else 0f,
                backdrop = wallpaperBackdrop
            ) {
                Box(Modifier.fillMaxSize()) {
                    // The NavHost content is recorded as the list backdrop source, so
                    // the dock's refraction tracks the scrolling list live.
                    Box(Modifier.fillMaxSize().layerBackdrop(listBackdrop)) {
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
                                    selectedListId = selectedListId,
                                    currentListName = currentListName,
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
                        backdrop = appBackdrop,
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

                    // The lists menu button belongs to the screen content: while the
                    // drawer is open it stays in place behind the panel (blurred and
                    // dimmed with everything else), never floating above the menu.
                    if (onMainRoute) {
                        val menuInteraction = remember { MutableInteractionSource() }
                        val menuPressed by menuInteraction.collectIsPressedAsState()
                        val menuScale by animateFloatAsState(
                            targetValue = if (menuPressed) 0.9f else 1f,
                            animationSpec = Motion.press,
                            label = "lists menu scale"
                        )
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .statusBarsPadding()
                                .padding(end = 20.dp, top = 26.dp)
                                .size(40.dp)
                                .graphicsLayer { scaleX = menuScale; scaleY = menuScale }
                                .clip(CircleShape)
                                // Same look as the feature icons in Settings: a
                                // secondaryContainer glass circle with a soft
                                // primary border and a primary-tinted glyph.
                                .background(
                                    MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.70f)
                                )
                                .border(
                                    1.dp,
                                    MaterialTheme.colorScheme.primary.copy(alpha = 0.30f),
                                    CircleShape
                                )
                                .clickable(
                                    interactionSource = menuInteraction,
                                    indication = null
                                ) { showListsDrawer = !showListsDrawer },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Menu,
                                contentDescription = stringResource(R.string.lists_title),
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }
        }

        // ---- Reminder-lists side menu overlay ----
        // Rendered above the blurred content: the scrim darkens the background, the
        // panel slides in from the right and stays sharp. The menu is closed by
        // tapping outside of it (or with the system back gesture).
        BackHandler(enabled = showListsDrawer) { showListsDrawer = false }
        Box(Modifier.fillMaxSize()) {
            AnimatedVisibility(
                visible = showListsDrawer,
                enter = fadeIn(tween(220)),
                exit = fadeOut(tween(180))
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(MaterialTheme.colorScheme.scrim.copy(alpha = 0.45f))
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null
                        ) { showListsDrawer = false }
                )
            }
            AnimatedVisibility(
                visible = showListsDrawer,
                enter = slideInHorizontally(
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioNoBouncy,
                        stiffness = Spring.StiffnessMediumLow
                    )
                ) { it },
                exit = slideOutHorizontally(
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioNoBouncy,
                        stiffness = Spring.StiffnessMediumLow
                    )
                ) { it },
                modifier = Modifier.align(Alignment.CenterEnd)
            ) {
                ListsDrawer(
                    lists = lists,
                    selectedListId = selectedListId,
                    onSelect = { list ->
                        listsVm.selectList(list.id)
                        showListsDrawer = false
                    },
                    onEditList = { list -> editingList = list },
                    onRequestDelete = { list -> pendingDeleteList = list },
                    onCreateList = { showCreateListDialog = true }
                )
            }
        }

        // Swipe-to-delete confirmation: nothing is removed until "Удалить" is pressed.
        pendingDeleteList?.let { list ->
            ListDeleteDialog(
                list = list,
                onConfirm = {
                    listsVm.deleteList(list.id)
                    pendingDeleteList = null
                },
                onDismiss = { pendingDeleteList = null }
            )
        }

        // Create / edit reminder list dialog.
        if (showCreateListDialog || editingList != null) {
            ListEditDialog(
                initial = editingList,
                onDismiss = {
                    showCreateListDialog = false
                    editingList = null
                },
                onSubmit = { name, nameColorArgb, iconKey ->
                    val editing = editingList
                    if (editing != null) {
                        listsVm.updateList(
                            editing.copy(
                                name = name,
                                nameColorArgb = nameColorArgb,
                                iconKey = iconKey
                            )
                        )
                    } else {
                        listsVm.createList(name, nameColorArgb, iconKey)
                    }
                    showCreateListDialog = false
                    editingList = null
                }
            )
        }

        if (showCreateSheet) {
            // Scrim is animated with the sheet; the content itself remains visible
            // beneath it instead of being replaced by an opaque panel.
            CreateReminderSheet(
                app = app,
                currentListId = selectedListId,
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
