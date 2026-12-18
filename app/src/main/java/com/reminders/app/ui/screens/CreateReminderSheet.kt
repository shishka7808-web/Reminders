package com.reminders.app.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.Spring
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.animation.animateContentSize
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.StarBorder
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.ui.draw.scale
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.reminders.app.R
import com.reminders.app.RemindersApplication
import com.reminders.app.data.CompletedReminder
import com.reminders.app.data.Reminder
import com.reminders.app.data.repeatIntervalLabel
import com.reminders.app.ui.CreateReminderViewModel
import com.reminders.app.ui.CreateReminderViewModelFactory
import com.reminders.app.ui.components.unifiedSurface
import com.reminders.app.ui.components.ReminderDateDialog
import com.reminders.app.ui.components.ReminderTimeDialog
import com.reminders.app.ui.components.livingPress
import com.reminders.app.ui.theme.StarGold
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZonedDateTime
import java.util.Locale

/**
 * Bottom sheet for creating / editing a reminder.
 * Appears from the bottom, dismisses on scrim tap, swipe down, or back.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CreateReminderSheet(
    app: RemindersApplication,
    editReminder: Reminder? = null,
    editCompleted: CompletedReminder? = null,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val viewModel: CreateReminderViewModel = viewModel(factory = CreateReminderViewModelFactory(app))
    val state by viewModel.state.collectAsState()

    var showDatePicker by remember { mutableStateOf(false) }
    var showTimePicker by remember { mutableStateOf(false) }

    // Reset, then load edit data if we're in edit mode.
    LaunchedEffect(editReminder, editCompleted) {
        viewModel.reset()
        if (editReminder != null) {
            viewModel.loadForEdit(editReminder)
        } else if (editCompleted != null) {
            viewModel.loadForEditCompleted(editCompleted)
        }
    }

    LaunchedEffect(state.saved) {
        if (state.saved) {
            viewModel.reset()
            onDismiss()
        }
    }

    val zoneId = remember { ZoneId.systemDefault() }
    val triggerDate = remember(state.triggerAtEpoch) {
        Instant.ofEpochMilli(state.triggerAtEpoch).atZone(zoneId).toLocalDate()
    }
    val triggerTime = remember(state.triggerAtEpoch) {
        Instant.ofEpochMilli(state.triggerAtEpoch).atZone(zoneId).toLocalTime()
    }
    val accent = sheetAccent()
    val onAccent = if (MaterialTheme.colorScheme.background.luminance() < 0.5f) Color(0xFF261943) else Color.White

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        // Keep the sheet translucent so the root backdrop blur remains visible
        // through its material instead of becoming a flat white panel.
        containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.78f),
        scrimColor = Color.Black.copy(alpha = 0.46f),
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        dragHandle = {
            // Thin translucent drag handle.
            Spacer(Modifier.height(8.dp))
            Box(
                modifier = Modifier
                    .size(width = 40.dp, height = 4.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.3f))
            )
            Spacer(Modifier.height(8.dp))
        }
    ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .animateContentSize(
                        animationSpec = spring(
                            dampingRatio = Spring.DampingRatioNoBouncy,
                            stiffness = Spring.StiffnessMediumLow
                        )
                    )
                    .verticalScroll(rememberScrollState())
                    .imePadding()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 24.dp)
            ) {
            Text(
                text = stringResource(
                    if (state.isEditing) R.string.edit_title else R.string.create_title
                ),
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(Modifier.height(16.dp))

            // Title + favorite: one aligned row, matching the compact system-control layout.
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = state.title,
                    onValueChange = viewModel::onTitleChange,
                    label = { Text(stringResource(R.string.label_name)) },
                    placeholder = { Text(stringResource(R.string.hint_name)) },
                    modifier = Modifier.weight(1f),
                    singleLine = true,
                    shape = RoundedCornerShape(20.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = accent,
                        focusedLabelColor = accent,
                        cursorColor = accent,
                        unfocusedBorderColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.55f)
                    )
                )
                val favoriteInteraction = remember { MutableInteractionSource() }
                val favoritePressed by favoriteInteraction.collectIsPressedAsState()
                val favoriteScale by animateFloatAsState(
                    targetValue = if (favoritePressed) 0.86f else 1f,
                    animationSpec = spring(dampingRatio = 0.62f, stiffness = 700f),
                    label = "favorite scale"
                )
                Box(
                    modifier = Modifier
                        .size(58.dp)
                        .scale(favoriteScale)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.78f))
                        .clickable(
                            interactionSource = favoriteInteraction,
                            indication = null
                        ) { viewModel.onFavoriteChange(!state.isFavorite) },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (state.isFavorite) Icons.Filled.Star else Icons.Outlined.StarBorder,
                        contentDescription = stringResource(R.string.favorite),
                        tint = if (state.isFavorite) StarGold else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Spacer(Modifier.height(12.dp))

            // Date + Time in a row
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                GlassPickerRow(
                    label = stringResource(R.string.label_date),
                    value = formatDate(triggerDate),
                    onClick = { showDatePicker = true },
                    modifier = Modifier.weight(1f)
                )
                GlassPickerRow(
                    label = stringResource(R.string.label_time),
                    value = formatTime(triggerTime),
                    onClick = { showTimePicker = true },
                    modifier = Modifier.weight(1f)
                )
            }

            Spacer(Modifier.height(12.dp))

            // Repeat toggle + interval
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.label_repeat),
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    if (state.repeatEnabled) {
                        Text(
                            text = repeatIntervalLabel(state.repeatIntervalHours, Locale.getDefault()),
                            style = MaterialTheme.typography.bodyMedium,
                            color = accent
                        )
                    }
                }
                Switch(
                    checked = state.repeatEnabled,
                    onCheckedChange = viewModel::onRepeatEnabledChange,
                    colors = SwitchDefaults.colors(checkedTrackColor = accent, checkedBorderColor = accent, checkedThumbColor = Color.White)
                )
            }

            AnimatedVisibility(
                visible = state.repeatEnabled,
                enter = expandVertically(animationSpec = spring(dampingRatio = 0.8f, stiffness = 350f)) + fadeIn(),
                exit = shrinkVertically(animationSpec = spring(stiffness = 400f)) + fadeOut()
            ) {
                Column {
                Spacer(Modifier.height(8.dp))
                // Interval slider (1..24 hours; 24 = daily).
                Text(
                    text = stringResource(R.string.repeat_interval),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Slider(
                    value = state.repeatIntervalHours.toFloat(),
                    onValueChange = { viewModel.onRepeatIntervalChange(it.toInt()) },
                    valueRange = 1f..24f,
                    steps = 22,
                    colors = SliderDefaults.colors(thumbColor = accent, activeTrackColor = accent, activeTickColor = Color.White.copy(alpha = 0.6f))
                )
                Text(
                    text = repeatIntervalLabel(state.repeatIntervalHours, Locale.getDefault()),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Spacer(Modifier.height(8.dp))
                Text(
                    text = stringResource(R.string.repeat_count) + ": ${state.repeatCount}",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Slider(
                    value = state.repeatCount.toFloat(),
                    onValueChange = { viewModel.onRepeatCountChange(it.toInt()) },
                    valueRange = 1f..30f,
                    steps = 28,
                    colors = SliderDefaults.colors(thumbColor = accent, activeTrackColor = accent, activeTickColor = Color.White.copy(alpha = 0.6f))
                )
                }
            }

            Spacer(Modifier.height(8.dp))

            // Save row; favorite is placed beside the title field above.
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Spacer(Modifier.weight(1f))
                if (state.errorMessage != null) {
                    Text(
                        text = resolveError(state.errorMessage!!),
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            }

            Spacer(Modifier.height(12.dp))

            // Save button with plus icon
            val saveInteraction = remember { MutableInteractionSource() }
            Button(
                onClick = viewModel::save,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .livingPress(saveInteraction),
                interactionSource = saveInteraction,
                shape = RoundedCornerShape(18.dp),
                colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = onAccent),
                contentPadding = PaddingValues(0.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Filled.Add,
                        contentDescription = null,
                        tint = onAccent
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.save),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = onAccent
                    )
                }
            }
        }
    }

    if (showDatePicker) {
        ReminderDateDialog(
            initialDate = triggerDate,
            today = LocalDate.now(zoneId),
            onDismiss = { showDatePicker = false },
            onConfirm = { pickedDate ->
                val offset = Instant.ofEpochMilli(state.triggerAtEpoch).atZone(zoneId).offset
                val instant = ZonedDateTime.ofLocal(pickedDate.atTime(triggerTime), zoneId, offset).toInstant()
                viewModel.onTimeChange(instant.toEpochMilli())
                showDatePicker = false
            }
        )
    }

    if (showTimePicker) {
        ReminderTimeDialog(
            initialTime = triggerTime,
            onDismiss = { showTimePicker = false },
            onConfirm = { newTime ->
                if (newTime.hour != triggerTime.hour || newTime.minute != triggerTime.minute) {
                    val offset = Instant.ofEpochMilli(state.triggerAtEpoch).atZone(zoneId).offset
                    val instant = ZonedDateTime.ofLocal(triggerDate.atTime(newTime), zoneId, offset).toInstant()
                    viewModel.onTimeChange(instant.toEpochMilli())
                }
                showTimePicker = false
            }
        )
    }
}

@Composable
private fun sheetAccent(): Color = if (MaterialTheme.colorScheme.background.luminance() < 0.5f) Color(0xFFC5ADFF) else Color(0xFF7253BF)

@Composable
private fun GlassPickerRow(
    label: String,
    value: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val interaction = remember { MutableInteractionSource() }
    Column(
        modifier = modifier
            .livingPress(interaction)
            .unifiedSurface(cornerRadius = 20.dp, shadowElevation = 3.dp)
            .clickable(
                interactionSource = interaction,
                indication = null
            ) { onClick() }
            .padding(horizontal = 14.dp, vertical = 12.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.height(2.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

@Composable
private fun resolveError(key: String): String = when (key) {
    "error_empty_name" -> stringResource(R.string.error_empty_name)
    "error_past_time" -> stringResource(R.string.error_past_time)
    "error_save_failed" -> stringResource(R.string.error_save_failed)
    else -> key
}

private fun formatDate(date: LocalDate): String =
    date.format(java.time.format.DateTimeFormatter.ofPattern("d MMM yyyy", Locale.getDefault()))

private fun formatTime(time: LocalTime): String =
    time.format(java.time.format.DateTimeFormatter.ofPattern("HH:mm", Locale.getDefault()))
