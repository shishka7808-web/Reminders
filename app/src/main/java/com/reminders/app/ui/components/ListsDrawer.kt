package com.reminders.app.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Work
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.platform.LocalConfiguration
import com.reminders.app.R
import com.reminders.app.data.ListIcons
import com.reminders.app.data.ReminderList
import com.reminders.app.ui.theme.StitchText
import kotlin.math.abs

/**
 * Reminder-lists side menu: a right-anchored glass panel (~half the screen width)
 * with the list of lists, a "+" button and swipe-to-delete (with confirmation —
 * the swipe alone never deletes). All styling reuses the app's Stitch Liquid
 * Glass materials, the violet accent and the existing dialog/row patterns.
 */

/** Name color swatches — every color comes from the app's existing palette (theme/Color.kt). */
val ListNamePalette = listOf(
    0xFF7C4DFF, // OrbViolet
    0xFFB388FF, // OrbLavender
    0xFF6366F1, // ambient indigo
    0xFF38BDF8, // ambient sky
    0xFFC084FC, // ambient violet
    0xFFFF6FB9, // OrbPink
    0xFFFF7A59, // OrbCoral
    0xFFFFC93C  // StarGold
)

/** Maps a stored icon key to its Material vector. */
fun listIconVector(key: String): ImageVector = when (key) {
    ListIcons.CHECK -> Icons.Filled.Check
    ListIcons.WORK -> Icons.Filled.Work
    ListIcons.SHOPPING -> Icons.Filled.ShoppingCart
    ListIcons.HOME -> Icons.Filled.Home
    ListIcons.FAVORITE -> Icons.Filled.Favorite
    ListIcons.STAR -> Icons.Filled.Star
    ListIcons.CLOCK -> Icons.Filled.Schedule
    ListIcons.FLAG -> Icons.Filled.Flag
    ListIcons.SCHOOL -> Icons.Filled.School
    else -> Icons.Filled.Work
}

/**
 * A list icon rendered with the app's violet accent. The icon color never depends
 * on the list's name color; the system list always shows a check mark.
 */
@Composable
fun ListIconView(
    iconKey: String,
    modifier: Modifier = Modifier,
    size: Dp = 20.dp
) {
    Icon(
        imageVector = listIconVector(iconKey),
        contentDescription = null,
        tint = MaterialTheme.colorScheme.primary,
        modifier = modifier.size(size)
    )
}

/** Side-menu width: about half of the screen, clamped to a usable range. */
@Composable
fun listsDrawerWidth(): Dp {
    val screenWidthDp = LocalConfiguration.current.screenWidthDp
    return (screenWidthDp * 0.5f).dp.coerceIn(240.dp, 400.dp)
}

@Composable
fun ListsDrawer(
    lists: List<ReminderList>,
    selectedListId: String,
    onSelect: (ReminderList) -> Unit,
    onEditList: (ReminderList) -> Unit,
    onRequestDelete: (ReminderList) -> Unit,
    onCreateList: () -> Unit,
    modifier: Modifier = Modifier
) {
    val shape = RoundedCornerShape(topStart = 32.dp, bottomStart = 32.dp)
    // Resolved outside the draw scope: the theme helper is @Composable.
    val borderColor = stitchSheetTopBorderColor().copy(alpha = 0.5f)
    Column(
        modifier = modifier
            .fillMaxHeight()
            .width(listsDrawerWidth())
            .clip(shape)
            .background(stitchSheetBrush())
            .background(glassSheenBrush())
            // Outline on three sides only (top, left, bottom): the drawer is glued
            // to the right screen edge, so no stroke is drawn there.
            .drawBehind {
                val r = 32.dp.toPx()
                val w = size.width
                val h = size.height
                val path = Path().apply {
                    moveTo(w, 0f)
                    lineTo(r, 0f)
                    // Top-left corner: (r, 0) -> (0, r).
                    arcTo(Rect(0f, 0f, 2f * r, 2f * r), 270f, -90f, false)
                    lineTo(0f, h - r)
                    // Bottom-left corner: (0, h - r) -> (r, h).
                    arcTo(Rect(0f, h - 2f * r, 2f * r, h), 180f, -90f, false)
                    lineTo(w, h)
                }
                drawPath(
                    path = path,
                    color = borderColor,
                    style = Stroke(width = 1.dp.toPx(), cap = StrokeCap.Butt)
                )
            }
            // Consume taps inside the panel so they never fall through to the
            // scrim behind it: the menu closes only when tapping outside of it.
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null
            ) {}
    ) {
        // Top padding keeps the floating menu button (drawn above the panel) clear
        // of the centered title.
        Spacer(Modifier.height(84.dp))
        Text(
            text = stringResource(R.string.lists_title),
            style = StitchText.headlineMd,
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(16.dp))
        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(horizontal = 12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            items(lists, key = { it.id }) { list ->
                ListRow(
                    list = list,
                    selected = list.id == selectedListId,
                    onClick = { onSelect(list) },
                    onEdit = { onEditList(list) },
                    onDelete = { onRequestDelete(list) }
                )
            }
        }
        // Bottom "+" button (Stitch .liquid-glass-primary treatment, circular).
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 8.dp, bottom = 24.dp),
            contentAlignment = Alignment.Center
        ) {
            val interaction = remember { MutableInteractionSource() }
            val pressed by interaction.collectIsPressedAsState()
            val scale by animateFloatAsState(
                targetValue = if (pressed) 0.92f else 1f,
                animationSpec = Motion.press,
                label = "add list scale"
            )
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .graphicsScale(scale)
                    .clip(CircleShape)
                    .background(stitchPrimaryBrush())
                    .clickable(
                        interactionSource = interaction,
                        indication = null
                    ) { onCreateList() },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Filled.Add,
                    contentDescription = stringResource(R.string.create_list_title),
                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.size(24.dp)
                )
            }
        }
    }
}

private fun Modifier.graphicsScale(scale: Float): Modifier =
    graphicsLayer { scaleX = scale; scaleY = scale }

/**
 * One list row. Custom lists support swipe-to-delete (shows a confirmation dialog,
 * never deletes immediately) and long-press to edit/rename. The system list has
 * neither gesture and always shows the check icon and the localized name.
 */
@Composable
private fun ListRow(
    list: ReminderList,
    selected: Boolean,
    onClick: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    var dragOffset by remember(list.id) { mutableStateOf(0f) }
    val dismissThreshold = 140f
    val animatedOffset by animateFloatAsState(
        targetValue = dragOffset,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "list row swipe"
    )
    val selectedColor by animateColorAsState(
        targetValue = if (selected) MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)
        else Color.Transparent,
        animationSpec = tween(220),
        label = "list row selection"
    )
    val nameColor = if (list.nameColorArgb != 0L) {
        Color(list.nameColorArgb.toInt())
    } else {
        MaterialTheme.colorScheme.onSurface
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .then(
                if (list.isSystem) Modifier else Modifier.pointerInputSwipe(list.id) {
                    detectHorizontalDragGestures(
                        onDragStart = { dragOffset = 0f },
                        onDragEnd = {
                            if (abs(dragOffset) > dismissThreshold) onDelete()
                            dragOffset = 0f
                        },
                        onHorizontalDrag = { _, dragAmount ->
                            dragOffset = (dragOffset + dragAmount).coerceIn(-300f, 300f)
                        },
                        onDragCancel = { dragOffset = 0f }
                    )
                }
            )
    ) {
        // Swipe-to-delete hint (custom lists only).
        if (!list.isSystem) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp)
                    .graphicsAlpha((abs(animatedOffset) / 80f).coerceIn(0f, 1f))
                    .clip(RoundedCornerShape(16.dp))
                    .background(MaterialTheme.colorScheme.error.copy(alpha = 0.3f)),
                contentAlignment = Alignment.CenterEnd
            ) {
                Icon(
                    imageVector = Icons.Filled.Delete,
                    contentDescription = stringResource(R.string.delete),
                    tint = MaterialTheme.colorScheme.error,
                    modifier = Modifier.padding(end = 16.dp)
                )
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .graphicsTranslate(if (list.isSystem) 0f else animatedOffset)
                .clip(RoundedCornerShape(16.dp))
                .background(selectedColor)
                .combinedClickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onClick,
                    onLongClick = { if (!list.isSystem) onEdit() }
                )
                .padding(horizontal = 12.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Icon badge mirrors the settings rows: 40px secondary-container circle.
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.70f))
                    .border(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.30f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                ListIconView(
                    iconKey = if (list.isSystem) ListIcons.SYSTEM_KEY else list.iconKey,
                    size = 18.dp
                )
            }
            Spacer(Modifier.width(12.dp))
            Text(
                text = if (list.isSystem) stringResource(R.string.list_main) else list.name,
                style = StitchText.bodyLg,
                color = nameColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

private fun Modifier.pointerInputSwipe(
    key: Any,
    block: suspend androidx.compose.ui.input.pointer.PointerInputScope.() -> Unit
): Modifier = pointerInput(key, block)

private fun Modifier.graphicsTranslate(offsetPx: Float): Modifier =
    graphicsLayer { translationX = offsetPx }

private fun Modifier.graphicsAlpha(alphaValue: Float): Modifier =
    graphicsLayer { alpha = alphaValue }

/**
 * Create / edit list dialog: name (with empty-name validation), name color palette
 * and icon picker. Icons are always rendered with the app violet; the chosen name
 * color never affects them.
 */
@Composable
fun ListEditDialog(
    /** Null when creating a new list; non-null when editing an existing one. */
    initial: ReminderList?,
    onDismiss: () -> Unit,
    onSubmit: (name: String, nameColorArgb: Long, iconKey: String) -> Unit
) {
    var name by remember(initial) { mutableStateOf(initial?.name ?: "") }
    var colorArgb by remember(initial) {
        mutableStateOf(initial?.nameColorArgb?.takeIf { it != 0L } ?: ListNamePalette.first().toLong())
    }
    var iconKey by remember(initial) {
        mutableStateOf(
            initial?.iconKey?.takeIf { ListIcons.isValid(it) && it != ListIcons.CHECK }
                ?: ListIcons.CUSTOM_KEYS.first()
        )
    }
    var nameError by remember { mutableStateOf(false) }
    val accent = MaterialTheme.colorScheme.primary

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(28.dp),
        containerColor = MaterialTheme.colorScheme.surface,
        title = {
            Text(
                text = stringResource(if (initial == null) R.string.create_list_title else R.string.edit_list_title),
                style = StitchText.headlineMd,
                color = MaterialTheme.colorScheme.onSurface
            )
        },
        text = {
            Column {
                OutlinedTextField(
                    value = name,
                    onValueChange = {
                        name = it
                        nameError = false
                    },
                    label = { Text(stringResource(R.string.list_name_label)) },
                    placeholder = { Text(stringResource(R.string.list_name_hint)) },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    isError = nameError,
                    shape = RoundedCornerShape(20.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = accent,
                        focusedLabelColor = accent,
                        cursorColor = accent,
                        unfocusedBorderColor = stitchInputBorderColor(),
                        unfocusedContainerColor = stitchInputFillColor(),
                        focusedContainerColor = stitchInputFillColor()
                    )
                )
                if (nameError) {
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = stringResource(R.string.error_empty_list_name),
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall
                    )
                }

                Spacer(Modifier.height(16.dp))
                Text(
                    text = stringResource(R.string.list_name_color),
                    style = StitchText.labelSm,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(8.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    ListNamePalette.forEach { colorInt ->
                        val color = Color(colorInt)
                        val isSelected = colorInt.toLong() == colorArgb
                        val interaction = remember { MutableInteractionSource() }
                        Box(
                            modifier = Modifier
                                .size(30.dp)
                                .graphicsScale(if (isSelected) 1.12f else 1f)
                                .clip(CircleShape)
                                .background(color)
                                .border(
                                    width = if (isSelected) 2.5.dp else 1.dp,
                                    color = if (isSelected) MaterialTheme.colorScheme.onSurface
                                    else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f),
                                    shape = CircleShape
                                )
                                .clickable(
                                    interactionSource = interaction,
                                    indication = null
                                ) { colorArgb = colorInt.toLong() }
                        )
                    }
                }

                Spacer(Modifier.height(16.dp))
                Text(
                    text = stringResource(R.string.list_icon_label),
                    style = StitchText.labelSm,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(8.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    ListIcons.CUSTOM_KEYS.forEach { key ->
                        val isSelected = key == iconKey
                        val interaction = remember { MutableInteractionSource() }
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(
                                    if (isSelected) MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)
                                    else Color.Transparent
                                )
                                .border(
                                    width = 1.dp,
                                    color = if (isSelected) accent
                                    else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
                                    shape = RoundedCornerShape(14.dp)
                                )
                                .clickable(
                                    interactionSource = interaction,
                                    indication = null
                                ) { iconKey = key },
                            contentAlignment = Alignment.Center
                        ) {
                            // Every list icon uses the app's violet accent.
                            ListIconView(iconKey = key, size = 22.dp)
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                if (name.isBlank()) {
                    nameError = true
                } else {
                    onSubmit(name.trim(), colorArgb, iconKey)
                }
            }) {
                Text(
                    text = stringResource(if (initial == null) R.string.list_create else R.string.list_save),
                    color = accent
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.cancel), color = accent)
            }
        }
    )
}

/**
 * Swipe-delete confirmation dialog. Shows the list name and warns that all of its
 * reminders will be permanently deleted; nothing is removed until "Удалить" is
 * pressed.
 */
@Composable
fun ListDeleteDialog(
    list: ReminderList,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    val displayName = if (list.isSystem) stringResource(R.string.list_main) else list.name
    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(32.dp),
        containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.92f),
        title = { Text(stringResource(R.string.list_delete_title, displayName)) },
        text = { Text(stringResource(R.string.list_delete_message)) },
        confirmButton = {
            TextButton(onClick = onConfirm) {
                Text(
                    text = stringResource(R.string.delete),
                    color = MaterialTheme.colorScheme.error
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.cancel))
            }
        }
    )
}
