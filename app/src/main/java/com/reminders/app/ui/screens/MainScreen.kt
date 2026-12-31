package com.reminders.app.ui.screens

import com.reminders.app.ui.appLocale

import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.togetherWith
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.StarBorder
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.reminders.app.R
import com.reminders.app.alarm.ReminderScheduler
import com.reminders.app.data.CompletedReminder
import com.reminders.app.data.Reminder
import com.reminders.app.ui.ReminderFormatter
import com.reminders.app.ui.is24HourTimeFormat
import com.reminders.app.ui.ReminderListViewModel
import com.reminders.app.ui.components.Motion
import com.reminders.app.ui.components.auroraBrush
import com.reminders.app.ui.components.unifiedSurface
import com.reminders.app.ui.components.glassPill
import com.reminders.app.ui.components.glassSheenBrush
import com.reminders.app.ui.components.livingPress
import com.reminders.app.ui.glass.LiquidGlassBox
import com.reminders.app.ui.theme.StarGold
import com.reminders.app.ui.theme.StitchText
import java.time.ZoneId
import java.util.Locale
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

@Composable
fun MainScreen(
    viewModel: ReminderListViewModel,
    selectedListId: String,
    currentListName: String?,
    onAddClick: () -> Unit,
    onEditReminder: (Reminder) -> Unit,
    onEditCompleted: (CompletedReminder) -> Unit,
    onSettingsClick: () -> Unit
) {
    val allReminders by viewModel.reminders.collectAsStateWithLifecycle()
    val allCompleted by viewModel.completed.collectAsStateWithLifecycle()
    val completingOccurrences by viewModel.completingOccurrences.collectAsStateWithLifecycle()
    // Full isolation between lists: only the reminders (and completed occurrences)
    // belonging to the currently selected list are shown.
    val reminders = remember(allReminders, selectedListId) {
        allReminders.filter { it.listId == selectedListId }
    }
    val completed = remember(allCompleted, selectedListId) {
        allCompleted.filter { it.listId == selectedListId }
    }
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    var showClearDialog by remember { mutableStateOf(false) }
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val listState = rememberLazyListState()

    Box(modifier = Modifier.fillMaxSize()) {
        // The app-wide background (user wallpaper or the default ambient mesh)
        // is rendered once by UserBackground in AppRoot, behind every screen.
        // Drawing a second opaque backdrop here would cover the wallpaper.

        Column(modifier = Modifier.fillMaxSize().statusBarsPadding()) {
            Header(listName = currentListName)

            PermissionBanners()

            LazyColumn(
                state = listState,
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .navigationBarsPadding(),
                contentPadding = PaddingValues(
                    start = 20.dp,
                    end = 20.dp,
                    top = 4.dp,
                    bottom = 112.dp
                ),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // ---- Active section ----
                item(key = "active_header") {
                    SectionHeader(text = stringResource(R.string.section_active), count = reminders.size)
                }

                if (reminders.isEmpty()) {
                    item(key = "active_empty") {
                        SectionEmpty(text = stringResource(R.string.empty_active_title))
                    }
                } else {
                    items(reminders, key = { "a_${it.id}" }) { reminder ->
                        val occurrence = reminder.id to reminder.triggerAtEpoch
                        ReminderRow(
                            reminder = reminder,
                            completing = occurrence in completingOccurrences,
                            onComplete = { viewModel.completeWithAnimation(reminder.id, reminder.triggerAtEpoch) },
                            onToggleFavorite = { viewModel.toggleFavorite(reminder.id, !reminder.isFavorite) },
                            onEdit = { onEditReminder(reminder) },
                            modifier = Modifier.animateItem()
                        )
                    }
                }

                // ---- Completed section ----
                item(key = "completed_header") {
                    Spacer(Modifier.height(24.dp))
                    SectionHeader(
                        text = stringResource(R.string.section_completed),
                        count = completed.size,
                        trailingAction = if (completed.isNotEmpty()) {
                            { showClearDialog = true }
                        } else null
                    )
                }

                if (completed.isEmpty()) {
                    item(key = "completed_empty") {
                        SectionEmpty(text = stringResource(R.string.empty_completed))
                    }
                } else {
                    items(completed, key = { "c_${it.id}" }) { item ->
                        val deletedMsg = stringResource(R.string.deleted_undo)
                        val undoLabel = stringResource(R.string.undo)
                        CompletedRow(
                            item,
                            onEdit = { onEditCompleted(item) },
                            onDelete = {
                                viewModel.deleteCompleted(item.id)
                                scope.launch {
                                    snackbarHostState.currentSnackbarData?.dismiss()
                                    val result = snackbarHostState.showSnackbar(
                                        message = deletedMsg,
                                        actionLabel = undoLabel
                                    )
                                    if (result == androidx.compose.material3.SnackbarResult.ActionPerformed) {
                                        viewModel.undoDeleteCompleted()
                                    }
                                }
                            },
                            modifier = Modifier.animateItem()
                        )
                    }
                }
            }
        }

        // Undo snackbar.
        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier.align(Alignment.BottomCenter).navigationBarsPadding().padding(bottom = 96.dp)
        )
    }

    // Clear-confirmation dialog.
    if (showClearDialog) {
        AlertDialog(
            onDismissRequest = { showClearDialog = false },
            shape = RoundedCornerShape(32.dp),
            containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.92f),
            title = { Text(stringResource(R.string.clear_completed_title)) },
            text = { Text(stringResource(R.string.clear_completed_message)) },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.clearCompleted()
                    showClearDialog = false
                }) { Text(stringResource(R.string.clear_completed)) }
            },
            dismissButton = {
                TextButton(onClick = { showClearDialog = false }) {
                    Text(stringResource(R.string.cancel))
                }
            }
        )
    }
}

private fun androidx.compose.ui.graphics.Color.luminance(): Float =
    (0.299f * red + 0.587f * green + 0.114f * blue)

@Composable
private fun PermissionBanners() {
    val context = LocalContext.current

    // Notification permission (Android 13+).
    val needsNotifications = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
        androidx.core.content.ContextCompat.checkSelfPermission(
            context, android.Manifest.permission.POST_NOTIFICATIONS
        ) != android.content.pm.PackageManager.PERMISSION_GRANTED

    // Exact alarm special access (Android 12+).
    val needsExact = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
        !ReminderScheduler.canScheduleExact(context)

    if (needsNotifications) {
        Banner(
            text = stringResource(R.string.permission_notifications_msg),
            onAction = {
                val intent = Intent(android.provider.Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
                    putExtra(android.provider.Settings.EXTRA_APP_PACKAGE, context.packageName)
                }
                context.startActivity(intent)
            }
        )
    }

    if (needsExact) {
        Banner(
            text = stringResource(R.string.permission_exact_alarm_msg),
            onAction = {
                val intent = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM).apply {
                        data = Uri.parse("package:${context.packageName}")
                    }
                } else {
                    Intent(Settings.ACTION_SETTINGS)
                }
                context.startActivity(intent)
            }
        )
    }
}

@Composable
private fun Banner(
    text: String,
    onAction: () -> Unit
) {
    AnimatedVisibility(
        visible = true,
        enter = fadeIn(tween(220)) + expandVertically(
            animationSpec = spring(
                dampingRatio = Spring.DampingRatioMediumBouncy,
                stiffness = Spring.StiffnessMediumLow
            )
        ),
        exit = fadeOut(tween(160)) + shrinkVertically(tween(180))
    ) {
        LiquidGlassBox(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 4.dp),
            cornerRadius = 24.dp,
            spec = 0.4f
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = text,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f)
                )
                TextButton(onClick = onAction) {
                    Text(stringResource(R.string.permission_open_settings))
                }
            }
        }
    }
}

/**
 * Stitch home header: the display-lg-mobile title over the ambient backdrop with an
 * optional secondary line naming the currently open custom list. The subtitle is a
 * bit smaller and less accented than the title, disappears for the main list, and
 * animates in/out and across list switches.
 */
@Composable
private fun Header(listName: String?) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 20.dp, end = 20.dp, top = 32.dp, bottom = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = stringResource(R.string.reminders_title),
            style = StitchText.displayLgMobile,
            color = MaterialTheme.colorScheme.onBackground
        )
        AnimatedVisibility(
            visible = listName != null,
            enter = fadeIn(tween(240)) + expandVertically(
                animationSpec = spring(dampingRatio = 0.8f, stiffness = 350f)
            ),
            exit = fadeOut(tween(160)) + shrinkVertically(spring(stiffness = 400f))
        ) {
            AnimatedContent(
                targetState = listName ?: "",
                transitionSpec = {
                    fadeIn(tween(200)) togetherWith fadeOut(tween(140))
                },
                label = "list subtitle"
            ) { name ->
                Text(
                    text = stringResource(R.string.header_list_subtitle, name),
                    style = StitchText.titleMd,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun SectionHeader(
    text: String,
    count: Int,
    trailingAction: (() -> Unit)? = null
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 4.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = text,
            style = StitchText.titleMd,
            color = MaterialTheme.colorScheme.onBackground
        )
        if (count > 0) {
            Spacer(Modifier.width(8.dp))
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.12f))
                    .padding(horizontal = 7.dp, vertical = 2.dp)
                ) {
                Text(
                    text = "$count",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }
        Spacer(Modifier.weight(1f))
        if (trailingAction != null) {
            TextButton(onClick = trailingAction) {
                Icon(
                    imageVector = Icons.Filled.DeleteSweep,
                    contentDescription = stringResource(R.string.clear_completed),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(4.dp))
                Text(
                    text = stringResource(R.string.clear_completed),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun SectionEmpty(text: String) {
    LiquidGlassBox(
        modifier = Modifier.fillMaxWidth(),
        cornerRadius = 24.dp,
        spec = 0.35f
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 24.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = text,
                style = StitchText.bodyMd,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun ReminderRow(
    reminder: Reminder,
    completing: Boolean,
    onComplete: () -> Unit,
    onToggleFavorite: () -> Unit,
    onEdit: () -> Unit,
    modifier: Modifier = Modifier
) {
    var rowVisible by remember(reminder.id) { mutableStateOf(false) }
    LaunchedEffect(reminder.id) { rowVisible = true }
    val starScale = remember(reminder.id) { Animatable(1f) }
    val scope = rememberCoroutineScope()

    val rowAlpha by animateFloatAsState(
        targetValue = if (completing) 0.8f else 1f,
        animationSpec = tween(400)
    )
    val circleProgress by animateFloatAsState(
        targetValue = if (completing) 1f else 0f,
        animationSpec = tween(400)
    )
    val strike = if (completing) TextDecoration.LineThrough else TextDecoration.None

    var dragOffset by remember(reminder.id, reminder.triggerAtEpoch) { mutableStateOf(0f) }
    val dismissThreshold = 180f
    val animatedOffset by animateFloatAsState(
        targetValue = dragOffset,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMediumLow
        )
    )

    AnimatedVisibility(
        visible = rowVisible,
        enter = fadeIn(tween(260)) + slideInVertically(
            initialOffsetY = { 16 },
            animationSpec = spring(
                dampingRatio = Spring.DampingRatioMediumBouncy,
                stiffness = Spring.StiffnessMediumLow
            )
        ) + scaleIn(initialScale = 0.985f),
        exit = fadeOut(tween(500)) + shrinkVertically(tween(500)),
        modifier = modifier
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .pointerInput(reminder.id, reminder.triggerAtEpoch) {
                    detectHorizontalDragGestures(
                        onDragStart = { dragOffset = 0f },
                        onDragEnd = {
                            if (!completing && kotlin.math.abs(dragOffset) > dismissThreshold) {
                                onComplete()
                            }
                            dragOffset = 0f
                        },
                        onHorizontalDrag = { _, dragAmount ->
                            dragOffset = (dragOffset + dragAmount).coerceIn(-400f, 400f)
                        },
                        onDragCancel = { dragOffset = 0f }
                    )
                }
        ) {
            // Stitch card-elevated material for the row.
            LiquidGlassBox(
                modifier = Modifier
                    .matchParentSize()
                    .graphicsLayer {
                        alpha = rowAlpha
                        translationX = animatedOffset
                    },
                cornerRadius = 24.dp
            ) { }

            // Swipe background hint (check icon for completion).
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .fillMaxHeight()
                    .graphicsLayer { alpha = (kotlin.math.abs(animatedOffset) / 80f).coerceIn(0f, 1f) }
                    .clip(RoundedCornerShape(22.dp))
                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)),
                contentAlignment = Alignment.CenterStart
            ) {
                Icon(
                    imageVector = Icons.Filled.Check,
                    contentDescription = stringResource(R.string.notification_complete),
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(start = 20.dp)
                )
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .graphicsLayer {
                        alpha = rowAlpha
                        translationX = animatedOffset
                    }
                    .padding(horizontal = 16.dp, vertical = 16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
            CompletionCircle(
                progress = circleProgress,
                onClick = {
                    if (!completing) onComplete()
                }
            )

            Spacer(Modifier.width(14.dp))

            Column(
                modifier = Modifier
                    .weight(1f)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null
                    ) { onEdit() }
            ) {
                Text(
                    text = reminder.title,
                    style = StitchText.titleMd,
                    color = MaterialTheme.colorScheme.onSurface,
                    textDecoration = strike
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = ReminderFormatter.formatDetails(
                        reminder,
                        appLocale(),
                        ZoneId.systemDefault(),
                        is24HourTimeFormat()
                    ),
                    style = StitchText.bodyMd,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    // Long repeat labels ("Every 12 hours", "Каждые 3 месяца")
                    // wrap onto a second line instead of being cut off.
                    maxLines = 2
                )
            }

            Spacer(Modifier.width(8.dp))

            Box(
                modifier = Modifier
                    .size(40.dp)
                    .scale(starScale.value)
                    .clip(CircleShape)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null
                    ) {
                        scope.launch {
                            starScale.snapTo(0.8f)
                            starScale.animateTo(1f, spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium))
                        }
                        onToggleFavorite()
                    },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (reminder.isFavorite) Icons.Filled.Star else Icons.Outlined.StarBorder,
                    contentDescription = stringResource(R.string.favorite),
                    tint = if (reminder.isFavorite) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        }
    }
}

@Composable
private fun CompletedRow(
    item: CompletedReminder,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier
) {
    var rowVisible by remember(item.id) { mutableStateOf(false) }
    LaunchedEffect(item.id) { rowVisible = true }
    var dragOffset by remember(item.id) { mutableStateOf(0f) }
    val dismissThreshold = 180f

    // When not actively dragging, animate the offset back to 0.
    val animatedOffset by animateFloatAsState(
        targetValue = dragOffset,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMediumLow
        )
    )

    AnimatedVisibility(
        visible = rowVisible,
        enter = fadeIn(tween(220)) + slideInVertically(
            initialOffsetY = { 12 },
            animationSpec = spring(
                dampingRatio = Spring.DampingRatioMediumBouncy,
                stiffness = Spring.StiffnessMediumLow
            )
        ),
        exit = fadeOut(tween(180)) + shrinkVertically(tween(220)),
        modifier = modifier
    ) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .pointerInput(item.id) {
                detectHorizontalDragGestures(
                    onDragStart = { dragOffset = 0f },
                    onDragEnd = {
                        if (kotlin.math.abs(dragOffset) > dismissThreshold) {
                            onDelete()
                        }
                        dragOffset = 0f
                    },
                    onHorizontalDrag = { _, dragAmount ->
                        dragOffset = (dragOffset + dragAmount).coerceIn(-400f, 400f)
                    },
                    onDragCancel = { dragOffset = 0f }
                )
            }
    ) {
        // Real liquid glass backdrop for the completed row.
            LiquidGlassBox(
                modifier = Modifier
                    .matchParentSize()
                    .graphicsLayer { translationX = animatedOffset },
            cornerRadius = 24.dp
            ) { }

        // Swipe background hint (trash icon).
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight()
                .graphicsLayer { alpha = (kotlin.math.abs(animatedOffset) / 80f).coerceIn(0f, 1f) }
                .clip(RoundedCornerShape(20.dp))
                .background(MaterialTheme.colorScheme.error.copy(alpha = 0.3f)),
            contentAlignment = Alignment.CenterEnd
        ) {
            Icon(
                imageVector = Icons.Filled.Delete,
                contentDescription = stringResource(R.string.delete),
                tint = MaterialTheme.colorScheme.error,
                modifier = Modifier.padding(end = 20.dp)
            )
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .graphicsLayer { translationX = animatedOffset }
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null
                ) { onEdit() }
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Small check badge.
            Box(
                modifier = Modifier
                    .size(24.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.2f)),
                contentAlignment = Alignment.Center
            ) {
                Text("✓", color = MaterialTheme.colorScheme.primary, fontSize = 14.sp)
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = item.title,
                    style = StitchText.titleMd,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f),
                    textDecoration = TextDecoration.LineThrough,
                )
                Spacer(Modifier.height(3.dp))
                Text(
                    text = ReminderFormatter.formatDateTime(
                        item.triggerAtEpoch,
                        appLocale(),
                        ZoneId.systemDefault(),
                        is24HourTimeFormat()
                    ),
                    style = StitchText.bodyMd,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1
                )
            }
            if (item.isFavorite) {
                Spacer(Modifier.width(8.dp))
                Icon(
                    imageVector = Icons.Filled.Star,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
    }
}

@Composable
private fun CompletionCircle(
    progress: Float,
    onClick: () -> Unit
) {
    val accent = MaterialTheme.colorScheme.primary
    val checkColor = MaterialTheme.colorScheme.onPrimary
    Box(
        modifier = Modifier
            .size(28.dp)
            .clip(CircleShape)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null
            ) { onClick() },
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.size(28.dp)) {
            val strokeWidth = 2.dp.toPx()
            drawCircle(
                color = accent.copy(alpha = 0.4f),
                radius = (size.minDimension - strokeWidth) / 2f,
                style = Stroke(width = strokeWidth)
            )
            if (progress > 0f) {
                drawCircle(
                    color = accent,
                    radius = size.minDimension / 2f * progress
                )
            }
            if (progress > 0.5f) {
                // Simple check mark
                val c = this.center
                drawLine(
                    color = checkColor.copy(alpha = ((progress - 0.5f) * 2f).coerceIn(0f, 1f)),
                    start = Offset(c.x - 5.dp.toPx(), c.y),
                    end = Offset(c.x - 1.dp.toPx(), c.y + 4.dp.toPx()),
                    strokeWidth = 2.dp.toPx()
                )
                drawLine(
                    color = checkColor.copy(alpha = ((progress - 0.5f) * 2f).coerceIn(0f, 1f)),
                    start = Offset(c.x - 1.dp.toPx(), c.y + 4.dp.toPx()),
                    end = Offset(c.x + 6.dp.toPx(), c.y - 4.dp.toPx()),
                    strokeWidth = 2.dp.toPx()
                )
            }
        }
    }
}

@Composable
private fun glassPanelBrushForBar(): Brush {
    val c = MaterialTheme.colorScheme
    return Brush.verticalGradient(
        colors = listOf(
            c.surface.copy(alpha = 0.78f),
            c.surface.copy(alpha = 0.5f),
            c.surface.copy(alpha = 0.66f)
        )
    )
}

@Composable
private fun BarIconButton(
    icon: @Composable () -> Unit,
    onClick: () -> Unit,
    dark: Boolean,
    gradient: Boolean = false
) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.85f else 1f,
        animationSpec = Motion.press,
        label = "dock scale"
    )
    val gradientBrush: Brush = if (gradient) {
        Brush.linearGradient(
            listOf(
                com.reminders.app.ui.theme.OrbViolet,
                com.reminders.app.ui.theme.OrbLavender
            )
        )
    } else {
        Brush.linearGradient(listOf(Color.Transparent, Color.Transparent))
    }
    Box(
        modifier = Modifier
            .size(44.dp)
            .scale(scale)
            .clip(CircleShape)
            .background(gradientBrush)
            .clickable(
                interactionSource = interactionSource,
                indication = null
            ) { onClick() },
        contentAlignment = Alignment.Center
    ) {
        icon()
    }
}
