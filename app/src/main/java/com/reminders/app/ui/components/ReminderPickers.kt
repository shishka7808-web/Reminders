package com.reminders.app.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.KeyboardDoubleArrowLeft
import androidx.compose.material.icons.filled.KeyboardDoubleArrowRight
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.reminders.app.R
import com.reminders.app.ui.appLocale
import java.time.LocalDate
import java.time.LocalTime
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.time.format.TextStyle
import java.time.temporal.WeekFields
import java.util.Locale

@Composable
internal fun Modifier.livingPress(interactionSource: MutableInteractionSource): Modifier {
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.94f else 1f,
        animationSpec = Motion.press,
        label = "press scale"
    )
    return graphicsLayer { scaleX = scale; scaleY = scale }
}

@Composable
fun ReminderDateDialog(
    initialDate: LocalDate,
    today: LocalDate,
    onDismiss: () -> Unit,
    onConfirm: (LocalDate) -> Unit
) {
    var selectedDate by remember { mutableStateOf(initialDate) }
    var month by remember { mutableStateOf(YearMonth.from(initialDate)) }
    // Observable, configuration-backed locale (fixes lint NonObservableLocale:
    // reading Locale.getDefault() directly in a composable is not observable).
    val locale = appLocale()
    val firstDay = WeekFields.of(locale).firstDayOfWeek
    val accent = pickerAccent()

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(28.dp),
        containerColor = MaterialTheme.colorScheme.surface,
        title = { Text(stringResource(R.string.pick_date)) },
        text = {
            Column {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                    IconButton(onClick = { month = month.minusYears(1) }) {
                        Icon(Icons.Default.KeyboardDoubleArrowLeft, stringResource(R.string.previous_year))
                    }
                    IconButton(onClick = { month = month.minusMonths(1) }) {
                        Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, stringResource(R.string.previous_month))
                    }
                    Text(
                        month.format(DateTimeFormatter.ofPattern("LLLL yyyy", locale)),
                        modifier = Modifier.weight(1f),
                        style = MaterialTheme.typography.titleSmall,
                        textAlign = TextAlign.Center
                    )
                    IconButton(onClick = { month = month.plusMonths(1) }) {
                        Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, stringResource(R.string.next_month))
                    }
                    IconButton(onClick = { month = month.plusYears(1) }) {
                        Icon(Icons.Default.KeyboardDoubleArrowRight, stringResource(R.string.next_year))
                    }
                }
                Row(Modifier.fillMaxWidth()) {
                    repeat(7) { index ->
                        Text(
                            firstDay.plus(index.toLong()).getDisplayName(TextStyle.SHORT_STANDALONE, locale),
                            Modifier.weight(1f),
                            textAlign = TextAlign.Center,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Spacer(Modifier.height(8.dp))
                AnimatedContent(
                    targetState = month,
                    transitionSpec = {
                        val direction = if (targetState > initialState) 1 else -1
                        (slideInHorizontally(spring(dampingRatio = 0.85f, stiffness = 350f)) { direction * it / 3 } + fadeIn()) togetherWith
                            (slideOutHorizontally(spring(dampingRatio = 0.9f, stiffness = 400f)) { -direction * it / 3 } + fadeOut())
                    },
                    label = "calendar month"
                ) { displayedMonth ->
                    val offset = (displayedMonth.atDay(1).dayOfWeek.value - firstDay.value + 7) % 7
                    Column {
                        // Six fixed rows keep the dialog stable as months change.
                        repeat(6) { week ->
                            Row(Modifier.fillMaxWidth()) {
                                repeat(7) { dayOfWeek ->
                                    val day = week * 7 + dayOfWeek - offset + 1
                                    Box(Modifier.weight(1f).height(40.dp), contentAlignment = Alignment.Center) {
                                        if (day in 1..displayedMonth.lengthOfMonth()) {
                                            val date = displayedMonth.atDay(day)
                                            val isSelected = date == selectedDate
                                            val isToday = date == today
                                            val background by animateColorAsState(if (isSelected) accent else Color.Transparent, label = "day background")
                                            val foreground by animateColorAsState(if (isSelected) pickerOnAccent() else MaterialTheme.colorScheme.onSurface, label = "day foreground")
                                            val outline = if (isSelected) pickerOnAccent() else accent
                                            val interaction = remember { MutableInteractionSource() }
                                            Box(
                                                modifier = Modifier.size(36.dp)
                                                    .livingPress(interaction)
                                                    .background(background, CircleShape)
                                                    .border(BorderStroke(if (isToday) 1.5.dp else 0.dp, outline), CircleShape)
                                                    .clickable(interactionSource = interaction, indication = null) { selectedDate = date }
                                                    .semantics {
                                                        selected = isSelected
                                                        contentDescription = date.format(DateTimeFormatter.ofLocalizedDate(FormatStyle.FULL).withLocale(locale))
                                                    },
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Text(day.toString(), color = foreground, style = MaterialTheme.typography.bodyMedium)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = { onConfirm(selectedDate) }) { Text(stringResource(R.string.ok), color = accent) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel), color = accent) } }
    )
}

@Composable
fun ReminderTimeDialog(
    initialTime: LocalTime,
    is24: Boolean = true,
    onDismiss: () -> Unit,
    onConfirm: (LocalTime) -> Unit
) {
    var hour by remember {
        mutableStateOf(
            if (is24) "%02d".format(Locale.ROOT, initialTime.hour)
            else (initialTime.hour % 12).let { if (it == 0) 12 else it }.toString()
        )
    }
    var minute by remember { mutableStateOf("%02d".format(Locale.ROOT, initialTime.minute)) }
    var pm by remember { mutableStateOf(initialTime.hour >= 12) }
    val hoursValue = hour.toIntOrNull()
    val minutesValue = minute.toIntOrNull()
    val valid = minutesValue != null && minutesValue in 0..59 &&
        (if (is24) hoursValue != null && hoursValue in 0..23
        else hoursValue != null && hoursValue in 1..12)
    val accent = pickerAccent()

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(28.dp),
        containerColor = MaterialTheme.colorScheme.surface,
        title = { Text(stringResource(R.string.pick_time)) },
        text = {
            Column {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(
                        value = hour,
                        onValueChange = { if (it.length <= 2 && it.all { c -> c in '0'..'9' }) hour = it },
                        modifier = Modifier.weight(1f),
                        label = { Text(stringResource(R.string.hour)) },
                        shape = RoundedCornerShape(16.dp),
                        singleLine = true,
                        isError = hour.isNotEmpty() && (
                            hoursValue == null ||
                                (if (is24) hoursValue !in 0..23 else hoursValue !in 1..12)
                            ),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = accent, focusedLabelColor = accent, cursorColor = accent)
                    )
                    Text(":", style = MaterialTheme.typography.headlineSmall)
                    OutlinedTextField(
                        value = minute,
                        onValueChange = { if (it.length <= 2 && it.all { c -> c in '0'..'9' }) minute = it },
                        modifier = Modifier.weight(1f),
                        label = { Text(stringResource(R.string.minute)) },
                        shape = RoundedCornerShape(16.dp),
                        singleLine = true,
                        isError = minute.isNotEmpty() && (minutesValue == null || minutesValue !in 0..59),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = accent, focusedLabelColor = accent, cursorColor = accent)
                    )
                }
                if (!is24) {
                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        TextButton(onClick = { pm = false }) {
                            Text(
                                stringResource(R.string.time_am),
                                color = if (!pm) accent else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f),
                                style = MaterialTheme.typography.labelLarge
                            )
                        }
                        TextButton(onClick = { pm = true }) {
                            Text(
                                stringResource(R.string.time_pm),
                                color = if (pm) accent else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f),
                                style = MaterialTheme.typography.labelLarge
                            )
                        }
                    }
                }
                if (!valid) {
                    Spacer(Modifier.height(8.dp))
                    Text(stringResource(R.string.time_invalid), color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                }
            }
        },
        confirmButton = {
            TextButton(enabled = valid, onClick = {
                val h = hoursValue
                val m = minutesValue
                if (h != null && m != null) {
                    val hour24 = if (is24) h else when {
                        pm && h != 12 -> h + 12
                        !pm && h == 12 -> 0
                        else -> h
                    }
                    onConfirm(LocalTime.of(hour24, m))
                }
            }) { Text(stringResource(R.string.ok), color = if (valid) accent else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f)) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel), color = accent) } }
    )
}

@Composable
private fun pickerAccent(): Color = MaterialTheme.colorScheme.primary

@Composable
private fun pickerOnAccent(): Color = MaterialTheme.colorScheme.onPrimary
