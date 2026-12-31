package com.reminders.app.ui.screens

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.Spring
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.animation.animateContentSize
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.BlurOn
import androidx.compose.material.icons.filled.Contrast
import androidx.compose.material.icons.filled.Download

import androidx.compose.material.icons.filled.HideImage
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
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
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.reminders.app.R
import com.reminders.app.RemindersApplication
import com.reminders.app.data.AppTimeFormat
import com.reminders.app.data.AppLanguage
import com.reminders.app.data.ThemeMode
import com.reminders.app.ui.SettingsViewModel
import com.reminders.app.ui.SettingsViewModelFactory
import com.reminders.app.ui.components.unifiedSurface
import com.reminders.app.ui.components.livingPress
import com.reminders.app.ui.components.stitchGlassTile
import com.reminders.app.ui.components.StitchToggle
import com.reminders.app.ui.theme.StitchText
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    app: RemindersApplication,
    onBack: () -> Unit,
    onThemeChanged: (ThemeMode) -> Unit,
    onLanguageChanged: (AppLanguage) -> Unit
) {
    val viewModel: SettingsViewModel = viewModel(factory = SettingsViewModelFactory(app))
    val state by viewModel.state
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    var showImportDialog by remember { mutableStateOf(false) }
    var showLanguageDialog by remember { mutableStateOf(false) }
    var showThemeDialog by remember { mutableStateOf(false) }
    var showTimeFormatDialog by remember { mutableStateOf(false) }
    var exportPath by remember { mutableStateOf<String?>(null) }
    var pendingImportUri by remember { mutableStateOf<Uri?>(null) }
    val backgroundLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            }
            viewModel.setBackground(uri.toString())
        }
    }

    // Ringtone picker (via StartActivityForResult for maximum compatibility).
    val ringtoneLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        val uri = result.data?.getParcelableExtra<Uri>(
            android.media.RingtoneManager.EXTRA_RINGTONE_PICKED_URI
        )
        if (uri != null) viewModel.setSound(uri.toString())
    }

    // File picker for import
    val importLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            pendingImportUri = uri
            showImportDialog = true
        }
    }

    // Resolve the message key to a localized string in composable scope.
    val currentMessage = state.message?.let { resolveMessage(it) }
    LaunchedEffect(state.exportPath) { if (state.exportPath != null) exportPath = state.exportPath }

    // Show message as snackbar
    LaunchedEffect(currentMessage) {
        if (currentMessage != null) {
            snackbarHostState.showSnackbar(currentMessage)
            viewModel.clearMessage()
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize()) {
        // Top bar: Stitch glass-tile back button (left) with the headline-lg
        // title strictly centred horizontally.
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(start = 20.dp, end = 20.dp, top = 24.dp, bottom = 8.dp),
            contentAlignment = Alignment.Center
        ) {
            val backInteraction = remember { MutableInteractionSource() }
            val backPressed by backInteraction.collectIsPressedAsState()
            val backScale by animateFloatAsState(
                targetValue = if (backPressed) 0.95f else 1f,
                animationSpec = androidx.compose.animation.core.tween(
                    durationMillis = 120,
                    easing = com.reminders.app.ui.theme.StitchMotion.StateChange
                ),
                label = "back scale"
            )
            Box(
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .size(40.dp)
                    .scaleCompat(backScale)
                    .stitchGlassTile(cornerRadius = 9999.dp)
                    .clickable(
                        interactionSource = backInteraction,
                        indication = null,
                        onClick = onBack
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = stringResource(R.string.back),
                    tint = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.size(18.dp)
                )
            }
            Text(
                text = stringResource(R.string.settings_title),
                style = StitchText.headlineLg,
                color = MaterialTheme.colorScheme.onSurface
            )
        }

        Column(
            modifier = Modifier
                .weight(1f)
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 132.dp)
        ) {
            // Language
            SectionTitle(stringResource(R.string.section_appearance))
            SettingsGroup {
                Box {
                SettingsRow(
                    icon = { StitchRowIcon(Icons.Filled.Language) },
                    title = stringResource(R.string.section_language),
                    value = when (state.language) {
                        AppLanguage.RUSSIAN -> stringResource(R.string.language_ru)
                        AppLanguage.ENGLISH -> stringResource(R.string.language_en)
                        AppLanguage.SYSTEM -> stringResource(R.string.theme_system)
                    },
                    onClick = { showLanguageDialog = !showLanguageDialog }
                )
                if (showLanguageDialog) ChoiceGlassMenu(
                    title = stringResource(R.string.section_language),
                    options = listOf(AppLanguage.RUSSIAN to stringResource(R.string.language_ru), AppLanguage.ENGLISH to stringResource(R.string.language_en), AppLanguage.SYSTEM to stringResource(R.string.theme_system)),
                    selected = state.language,
                    onSelect = { viewModel.setLanguage(it) { onLanguageChanged(it) }; showLanguageDialog = false },
                    onDismiss = { showLanguageDialog = false }
                )
                }
                GroupDivider()
                Box {
                SettingsRow(
                    icon = { StitchRowIcon(Icons.Filled.Palette) },
                    title = stringResource(R.string.section_theme),
                    value = when (state.theme) {
                        ThemeMode.LIGHT -> stringResource(R.string.theme_light)
                        ThemeMode.DARK -> stringResource(R.string.theme_dark)
                        ThemeMode.SYSTEM -> stringResource(R.string.theme_system)
                    },
                    onClick = { showThemeDialog = !showThemeDialog }
                )
                if (showThemeDialog) ChoiceGlassMenu(
                    title = stringResource(R.string.section_theme),
                    options = listOf(ThemeMode.LIGHT to stringResource(R.string.theme_light), ThemeMode.DARK to stringResource(R.string.theme_dark), ThemeMode.SYSTEM to stringResource(R.string.theme_system)),
                    selected = state.theme,
                    onSelect = { viewModel.setTheme(it); onThemeChanged(it); showThemeDialog = false },
                    onDismiss = { showThemeDialog = false }
                )
                }
                GroupDivider()
                Box {
                SettingsRow(
                    icon = { StitchRowIcon(Icons.Filled.AccessTime) },
                    title = stringResource(R.string.section_time_format),
                    value = when (state.timeFormat) {
                        AppTimeFormat.H24 -> stringResource(R.string.time_format_24)
                        AppTimeFormat.H12 -> stringResource(R.string.time_format_12)
                        AppTimeFormat.SYSTEM -> stringResource(R.string.time_format_system)
                    },
                    onClick = { showTimeFormatDialog = !showTimeFormatDialog }
                )
                if (showTimeFormatDialog) ChoiceGlassMenu(
                    title = stringResource(R.string.section_time_format),
                    options = listOf(
                        AppTimeFormat.SYSTEM to stringResource(R.string.time_format_system),
                        AppTimeFormat.H24 to stringResource(R.string.time_format_24),
                        AppTimeFormat.H12 to stringResource(R.string.time_format_12)
                    ),
                    selected = state.timeFormat,
                    onSelect = { viewModel.setTimeFormat(it); showTimeFormatDialog = false },
                    onDismiss = { showTimeFormatDialog = false }
                )
                }
                GroupDivider()
                SettingsRow(
                    icon = { StitchRowIcon(Icons.Filled.Image) },
                    title = stringResource(R.string.section_background),
                    value = if (state.backgroundUri.isBlank()) stringResource(R.string.background_default) else stringResource(R.string.background_change),
                    onClick = { backgroundLauncher.launch(arrayOf("image/*")) }
                )
                AnimatedVisibility(
                    visible = state.backgroundUri.isNotBlank(),
                    enter = fadeIn(tween(180)) + expandVertically(
                        animationSpec = spring(
                            dampingRatio = Spring.DampingRatioMediumBouncy,
                            stiffness = Spring.StiffnessMediumLow
                        )
                    ),
                    exit = fadeOut(tween(140)) + shrinkVertically(tween(180))
                ) {
                    Column {
                        GroupDivider()
                        SettingsRow(
                            icon = { StitchRowIcon(Icons.Filled.HideImage) },
                            title = stringResource(R.string.background_remove),
                            onClick = { viewModel.setBackground("") }
                        )
                    }
                }
                GroupDivider()
                SettingsToggleRow(
                    icon = { StitchRowIcon(Icons.Filled.BlurOn) },
                    title = stringResource(R.string.background_blur),
                    checked = state.backgroundBlur,
                    onCheckedChange = { viewModel.setBackgroundBlur(it) }
                )
                AnimatedVisibility(
                    visible = state.backgroundBlur,
                    enter = fadeIn(tween(180)) + expandVertically(
                        animationSpec = spring(
                            dampingRatio = Spring.DampingRatioMediumBouncy,
                            stiffness = Spring.StiffnessMediumLow
                        )
                    ),
                    exit = fadeOut(tween(140)) + shrinkVertically(tween(180))
                ) {
                    Column {
                        GroupDivider()
                        SettingsSliderRow(
                            title = stringResource(R.string.blur_strength),
                            valueText = "${state.backgroundBlurStrength}%",
                            value = state.backgroundBlurStrength,
                            onValueChange = { viewModel.setBackgroundBlurStrength(it) }
                        )
                    }
                }
                GroupDivider()
                SettingsToggleRow(
                    icon = { StitchRowIcon(Icons.Filled.Contrast) },
                    title = stringResource(R.string.background_dim),
                    checked = state.backgroundDimEnabled,
                    onCheckedChange = { viewModel.setBackgroundDimEnabled(it) }
                )
                AnimatedVisibility(
                    visible = state.backgroundDimEnabled,
                    enter = fadeIn(tween(180)) + expandVertically(
                        animationSpec = spring(
                            dampingRatio = Spring.DampingRatioMediumBouncy,
                            stiffness = Spring.StiffnessMediumLow
                        )
                    ),
                    exit = fadeOut(tween(140)) + shrinkVertically(tween(180))
                ) {
                    Column {
                        GroupDivider()
                        SettingsSliderRow(
                            title = stringResource(R.string.dim_strength),
                            valueText = "${state.backgroundDim}%",
                            value = state.backgroundDim,
                            onValueChange = { viewModel.setBackgroundDim(it) }
                        )
                    }
                }
            }

            Spacer(Modifier.height(16.dp))

            // Sound
            SectionTitle(stringResource(R.string.section_sound))
            SettingsGroup {
                SettingsRow(
                    icon = { StitchRowIcon(Icons.Filled.Notifications) },
                    title = stringResource(R.string.section_sound),
                    value = if (state.soundUri.isBlank()) stringResource(R.string.sound_default) else stringResource(R.string.sound_change),
                    onClick = {
                    val pick = Intent(android.media.RingtoneManager.ACTION_RINGTONE_PICKER).apply {
                        putExtra(
                            android.media.RingtoneManager.EXTRA_RINGTONE_TYPE,
                            android.media.RingtoneManager.TYPE_NOTIFICATION
                        )
                        putExtra(
                            android.media.RingtoneManager.EXTRA_RINGTONE_SHOW_DEFAULT,
                            true
                        )
                        putExtra(
                            android.media.RingtoneManager.EXTRA_RINGTONE_SHOW_SILENT,
                            true
                        )
                    }
                        ringtoneLauncher.launch(pick)
                    }
                )
            }

            Spacer(Modifier.height(16.dp))

            // Data
            SectionTitle(stringResource(R.string.section_data))
            SettingsGroup {
                SettingsRow(icon = { StitchRowIcon(Icons.Filled.UploadFile) }, title = stringResource(R.string.export_reminders), onClick = { viewModel.export() })
                GroupDivider()
                SettingsRow(icon = { StitchRowIcon(Icons.Filled.Download) }, title = stringResource(R.string.import_reminders), onClick = { importLauncher.launch(arrayOf("application/json", "text/*", "*/*")) })
            }
            Spacer(Modifier.height(20.dp))
        }

        SnackbarHost(snackbarHostState)
        }
    }

    if (exportPath != null) {
        androidx.compose.material3.BasicAlertDialog(onDismissRequest = { exportPath = null }) {
            Box(Modifier.unifiedSurface(cornerRadius = 28.dp, shadowElevation = 18.dp).padding(24.dp)) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(stringResource(R.string.export_success_title), style = StitchText.headlineMd, color = MaterialTheme.colorScheme.onSurface)
                    Spacer(Modifier.height(10.dp))
                    Text(exportPath!!, style = StitchText.bodyMd, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(Modifier.height(18.dp))
                    TextButton(onClick = { exportPath = null }) { Text(stringResource(R.string.ok), color = settingsAccent()) }
                }
            }
        }
    }

    if (showImportDialog && pendingImportUri != null) {
        AlertDialog(
            onDismissRequest = { showImportDialog = false },
            shape = RoundedCornerShape(32.dp),
            containerColor = MaterialTheme.colorScheme.surface,
            title = { Text(stringResource(R.string.import_merge_title)) },
            text = { Text(stringResource(R.string.import_merge_message)) },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.import(context, pendingImportUri!!, replace = false)
                    showImportDialog = false
                }) { Text(stringResource(R.string.import_add), color = settingsAccent()) }
            },
            dismissButton = {
                TextButton(onClick = {
                    viewModel.import(context, pendingImportUri!!, replace = true)
                    showImportDialog = false
                }) { Text(stringResource(R.string.import_replace), color = settingsAccent()) }
            }
        )
    }

}

/** Stitch label-sm uppercase section header (on-surface colour). */
@Composable
private fun SectionTitle(text: String) {
    Text(
        text = text.uppercase(),
        style = StitchText.labelSm,
        color = MaterialTheme.colorScheme.onSurface,
        modifier = Modifier.padding(start = 4.dp, bottom = 8.dp, top = 4.dp)
    )
}

private fun Modifier.scaleCompat(scale: Float): Modifier =
    graphicsLayer { scaleX = scale; scaleY = scale }

@Composable
private fun <T> GlassChoice(
    options: List<Pair<T, String>>,
    selected: T,
    onSelect: (T) -> Unit
) {
    Box(modifier = Modifier.fillMaxWidth().unifiedSurface(cornerRadius = 24.dp, shadowElevation = 4.dp)) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .animateContentSize(
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioNoBouncy,
                        stiffness = Spring.StiffnessMediumLow
                    )
                )
                .padding(vertical = 4.dp)
        ) {
        options.forEach { (value, label) ->
            val interaction = remember { MutableInteractionSource() }
            val selectedColor by animateColorAsState(
                targetValue = if (value == selected) settingsAccent().copy(alpha = 0.10f)
                    else androidx.compose.ui.graphics.Color.Transparent,
                animationSpec = tween(220), label = "selection"
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .livingPress(interaction)
                    .background(selectedColor, RoundedCornerShape(16.dp))
                    .clickable(
                        interactionSource = interaction,
                        indication = null
                    ) { onSelect(value) }
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                RadioButton(selected = value == selected, onClick = null, colors = RadioButtonDefaults.colors(selectedColor = settingsAccent()))
                Spacer(Modifier.width(8.dp))
                Text(
                    text = label,
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        }
        }
    }
}

@Composable
private fun GlassRow(
    label: String,
    onClick: () -> Unit
) {
    val interaction = remember { MutableInteractionSource() }
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .livingPress(interaction)
            .unifiedSurface(cornerRadius = 24.dp, shadowElevation = 4.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(
                    interactionSource = interaction,
                    indication = null
                ) { onClick() }
                .padding(horizontal = 16.dp, vertical = 18.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f)
        )
        Text(
            text = "›",
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        }
    }
}

@Composable
private fun settingsAccent(): Color = MaterialTheme.colorScheme.primary

/** Stitch list row leading icon: 18px, primary tint. */
@Composable
private fun StitchRowIcon(icon: androidx.compose.ui.graphics.vector.ImageVector) {
    Icon(
        imageVector = icon,
        contentDescription = null,
        tint = MaterialTheme.colorScheme.primary,
        modifier = Modifier.size(18.dp)
    )
}

/** Settings row with a trailing toggle switch (e.g. background blur). */
@Composable
private fun SettingsToggleRow(
    icon: @Composable () -> Unit,
    title: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    val interaction = remember { MutableInteractionSource() }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .livingPress(interaction)
            .clickable(interactionSource = interaction, indication = null) { onCheckedChange(!checked) }
            .padding(horizontal = 16.dp, vertical = 16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            Modifier.size(40.dp).clip(CircleShape)
                .background(MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.70f))
                .border(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.30f), CircleShape),
            contentAlignment = Alignment.Center
        ) {
            icon()
        }
        Spacer(Modifier.width(16.dp))
        Text(
            title,
            style = StitchText.bodyLg,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f)
        )
        StitchToggle(checked = checked, onCheckedChange = onCheckedChange)
    }
}

/** Settings row with an inline slider and a live value label (0..100). */
@Composable
private fun SettingsSliderRow(
    title: String,
    valueText: String,
    value: Int,
    onValueChange: (Int) -> Unit
) {
    val accent = settingsAccent()
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                title,
                style = StitchText.bodyLg,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.weight(1f)
            )
            Text(valueText, style = StitchText.labelSm, color = accent)
        }
        Slider(
            value = value.toFloat(),
            onValueChange = { onValueChange(it.toInt()) },
            valueRange = 0f..100f,
            steps = 19,
            colors = SliderDefaults.colors(
                thumbColor = accent,
                activeTrackColor = accent,
                inactiveTrackColor = MaterialTheme.colorScheme.surfaceVariant,
                activeTickColor = Color.Transparent,
                inactiveTickColor = Color.Transparent
            )
        )
    }
}

/** Stitch list card: grouped rows inside one glass card (rounded-lg, divided). */
@Composable
private fun SettingsGroup(content: @Composable ColumnScope.() -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .unifiedSurface(cornerRadius = 24.dp, shadowElevation = 12.dp)
            .padding(vertical = 4.dp),
        content = content
    )
}

@Composable
private fun GroupDivider() {
    androidx.compose.foundation.layout.Spacer(
        Modifier.fillMaxWidth().padding(horizontal = 16.dp).height(1.dp)
            .background(MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.25f))
    )
}

/** Stitch list-leading-icon row: 40px secondary-container icon, two-line text, chevron. */
@Composable
private fun SettingsRow(
    icon: @Composable () -> Unit,
    title: String,
    value: String? = null,
    onClick: () -> Unit
) {
    val interaction = remember { MutableInteractionSource() }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .livingPress(interaction)
            .clickable(interactionSource = interaction, indication = null, onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            Modifier.size(40.dp).clip(CircleShape)
                .background(MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.70f))
                .border(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.30f), CircleShape),
            contentAlignment = Alignment.Center
        ) {
            icon()
        }
        Spacer(Modifier.width(16.dp))
        Column(Modifier.weight(1f)) {
            Text(title, style = StitchText.bodyLg, color = MaterialTheme.colorScheme.onSurface)
            if (value != null) Text(value, style = StitchText.labelMd, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Icon(
            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(20.dp)
        )
    }
}

@Composable
private fun <T> ChoiceGlassMenu(
    title: String, options: List<Pair<T, String>>, selected: T,
    onSelect: (T) -> Unit, onDismiss: () -> Unit
) {
    DropdownMenu(expanded = true, onDismissRequest = onDismiss,
        modifier = Modifier.unifiedSurface(cornerRadius = 22.dp, shadowElevation = 14.dp).padding(6.dp)) {
        Text(title, style = StitchText.labelSm, color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp))
        options.forEach { (value, label) ->
            val selectedColor = if (value == selected) settingsAccent().copy(alpha = 0.16f) else Color.Transparent
            DropdownMenuItem(text = { Text(label, color = MaterialTheme.colorScheme.onSurface) },
                leadingIcon = { RadioButton(selected = value == selected, onClick = null, colors = RadioButtonDefaults.colors(selectedColor = settingsAccent())) },
                onClick = { onSelect(value); onDismiss() },
                modifier = Modifier.clip(RoundedCornerShape(16.dp)).background(selectedColor))
        }
    }
}
@Composable
private fun resolveMessage(key: String): String = when (key) {
    "export_failed" -> stringResource(R.string.export_failed)
    "import_success" -> stringResource(R.string.import_success)
    "import_failed" -> stringResource(R.string.import_failed)
    "import_invalid" -> stringResource(R.string.import_invalid)
    else -> key
}
