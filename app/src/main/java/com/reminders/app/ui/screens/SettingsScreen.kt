package com.reminders.app.ui.screens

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
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.Spring
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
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
import com.reminders.app.data.AppLanguage
import com.reminders.app.data.ThemeMode
import com.reminders.app.ui.SettingsViewModel
import com.reminders.app.ui.SettingsViewModelFactory
import com.reminders.app.ui.components.unifiedSurface
import com.reminders.app.ui.components.livingPress
import kotlinx.coroutines.launch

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

    // Show message as snackbar
    LaunchedEffect(currentMessage) {
        if (currentMessage != null) {
            snackbarHostState.showSnackbar(currentMessage)
            viewModel.clearMessage()
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background))
        Column(modifier = Modifier.fillMaxSize()) {
        // Top bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(start = 8.dp, end = 16.dp, top = 16.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(
                    Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = stringResource(R.string.back),
                    tint = MaterialTheme.colorScheme.onBackground
                )
            }
            Spacer(Modifier.width(4.dp))
            Text(
                text = stringResource(R.string.settings_title),
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onBackground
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
                SettingsRow(
                    icon = { Icon(Icons.Filled.Language, null) },
                    title = stringResource(R.string.section_language),
                    value = when (state.language) {
                        AppLanguage.RUSSIAN -> stringResource(R.string.language_ru)
                        AppLanguage.ENGLISH -> stringResource(R.string.language_en)
                        AppLanguage.SYSTEM -> stringResource(R.string.theme_system)
                    },
                    onClick = { showLanguageDialog = true }
                )
                GroupDivider()
                SettingsRow(
                    icon = { Icon(Icons.Filled.Palette, null) },
                    title = stringResource(R.string.section_theme),
                    value = when (state.theme) {
                        ThemeMode.LIGHT -> stringResource(R.string.theme_light)
                        ThemeMode.DARK -> stringResource(R.string.theme_dark)
                        ThemeMode.SYSTEM -> stringResource(R.string.theme_system)
                    },
                    onClick = { showThemeDialog = true }
                )
                GroupDivider()
                SettingsRow(
                    icon = { Icon(Icons.Filled.Image, null) },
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
                            icon = { Icon(Icons.Filled.Image, null) },
                            title = stringResource(R.string.background_remove),
                            onClick = { viewModel.setBackground("") }
                        )
                    }
                }
            }

            Spacer(Modifier.height(16.dp))

            // Sound
            SectionTitle(stringResource(R.string.section_sound))
            SettingsGroup {
                SettingsRow(
                    icon = { Icon(Icons.Filled.Notifications, null) },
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
                SettingsRow(icon = { Icon(Icons.Filled.Storage, null) }, title = stringResource(R.string.export_reminders), onClick = { viewModel.export(context) })
                GroupDivider()
                SettingsRow(icon = { Icon(Icons.Filled.Storage, null) }, title = stringResource(R.string.import_reminders), onClick = { importLauncher.launch(arrayOf("application/json", "text/*", "*/*")) })
            }
            Spacer(Modifier.height(20.dp))
        }

        SnackbarHost(snackbarHostState)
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

    if (showLanguageDialog) {
        ChoiceGlassDialog(
            title = stringResource(R.string.section_language),
            options = listOf(
                AppLanguage.RUSSIAN to stringResource(R.string.language_ru),
                AppLanguage.ENGLISH to stringResource(R.string.language_en),
                AppLanguage.SYSTEM to stringResource(R.string.theme_system)
            ),
            selected = state.language,
            onSelect = { viewModel.setLanguage(it); onLanguageChanged(it); showLanguageDialog = false },
            onDismiss = { showLanguageDialog = false }
        )
    }
    if (showThemeDialog) {
        ChoiceGlassDialog(
            title = stringResource(R.string.section_theme),
            options = listOf(
                ThemeMode.LIGHT to stringResource(R.string.theme_light),
                ThemeMode.DARK to stringResource(R.string.theme_dark),
                ThemeMode.SYSTEM to stringResource(R.string.theme_system)
            ),
            selected = state.theme,
            onSelect = { viewModel.setTheme(it); onThemeChanged(it); showThemeDialog = false },
            onDismiss = { showThemeDialog = false }
        )
    }
}

@Composable
private fun SectionTitle(text: String) {
    Text(
        text = text.uppercase(),
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(start = 4.dp, bottom = 8.dp, top = 4.dp)
    )
}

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
private fun settingsAccent(): Color = if (MaterialTheme.colorScheme.background.luminance() < 0.5f) Color(0xFFC5ADFF) else Color(0xFF7253BF)

@Composable
private fun SettingsGroup(content: @Composable ColumnScope.() -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .unifiedSurface(cornerRadius = 28.dp, shadowElevation = 6.dp)
            .padding(vertical = 4.dp),
        content = content
    )
}

@Composable
private fun GroupDivider() {
    androidx.compose.foundation.layout.Spacer(
        Modifier.fillMaxWidth().padding(horizontal = 18.dp).height(1.dp)
            .background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f))
    )
}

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
            .padding(horizontal = 18.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            Modifier.size(36.dp).clip(RoundedCornerShape(12.dp))
                .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.10f)),
            contentAlignment = Alignment.Center
        ) { icon() }
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurface)
            if (value != null) Text(value, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Text("›", style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun <T> ChoiceGlassDialog(
    title: String,
    options: List<Pair<T, String>>,
    selected: T,
    onSelect: (T) -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(30.dp),
        containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.92f),
        title = { Text(title, style = MaterialTheme.typography.titleLarge) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                options.forEach { (value, label) ->
                    val selectedColor = if (value == selected) settingsAccent().copy(alpha = 0.14f) else Color.Transparent
                    Row(
                        Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(selectedColor)
                            .clickable { onSelect(value) }.padding(horizontal = 10.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(selected = value == selected, onClick = { onSelect(value) }, colors = RadioButtonDefaults.colors(selectedColor = settingsAccent()))
                        Spacer(Modifier.width(8.dp))
                        Text(label, style = MaterialTheme.typography.bodyLarge)
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) } }
    )
}

@Composable
private fun resolveMessage(key: String): String = when (key) {
    "export_success" -> stringResource(R.string.export_success)
    "export_failed" -> stringResource(R.string.export_failed)
    "import_success" -> stringResource(R.string.import_success)
    "import_failed" -> stringResource(R.string.import_failed)
    "import_invalid" -> stringResource(R.string.import_invalid)
    else -> key
}
