package com.kirito.ichiji.ui.settings

import android.app.TimePickerDialog
import android.text.format.DateFormat
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kirito.ichiji.R
import com.kirito.ichiji.data.ThemeMode
import com.kirito.ichiji.data.WallpaperStyle
import com.kirito.ichiji.ui.components.GlassCard
import com.kirito.ichiji.ui.components.LevelChips
import java.time.LocalTime
import java.time.format.DateTimeFormatter

@Composable
internal fun SettingsScreen(viewModel: SettingsViewModel) {
    val preferences by viewModel.preferences.collectAsStateWithLifecycle()
    val current = preferences
    val levels by viewModel.activeLevels.collectAsStateWithLifecycle()
    val message by viewModel.settingsMessage.collectAsStateWithLifecycle()
    Column(
        Modifier.widthIn(max = 640.dp).fillMaxWidth().verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        message?.let { SettingsStatus(it) }
        SettingsCard(R.string.active_levels) {
            Text(stringResource(R.string.settings_keep_level))
            LevelChips(levels, viewModel::toggleLevel, levels.singleOrNull(), loading = levels.isEmpty())
            if (current != null) {
                SettingTimeButton(
                    current.changeTime,
                    R.string.settings_change_time,
                    R.string.settings_pick_change_time,
                    onChange = viewModel::setChangeTime
                )
            }
        }
        DailyNotificationControls(viewModel)
        if (current != null) {
            SettingsCard(R.string.settings_wallpaper_style) {
                SettingsChoices(
                    WallpaperStyle.entries, current.wallpaperStyle, WallpaperStyle::label, viewModel::setWallpaperStyle
                )
                Text(stringResource(R.string.settings_wallpaper_style_hint))
            }
            SettingsCard(R.string.settings_theme) {
                SettingsChoices(ThemeMode.entries, current.theme, ThemeMode::label, viewModel::setTheme)
            }
            SettingsCard(R.string.settings_study_limits) {
                Text(stringResource(R.string.settings_study_limits_hint))
                StudyLimitButton(R.string.settings_new_cards_limit, current.limits.newCards) {
                    viewModel.setLimit(newCards = true, value = it)
                }
                StudyLimitButton(R.string.settings_reviews_limit, current.limits.reviews) {
                    viewModel.setLimit(newCards = false, value = it)
                }
            }
        }
        BackupControls(viewModel)
    }
}

@Composable
private fun SettingsCard(title: Int, content: @Composable () -> Unit) {
    GlassCard(Modifier.fillMaxWidth()) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            SettingsHeading(title)
            content()
        }
    }
}

@Composable
internal fun SettingsHeading(label: Int) {
    Text(stringResource(label), Modifier.semantics { heading() }, style = MaterialTheme.typography.titleMedium)
}

@Composable
internal fun SettingsStatus(label: Int) {
    Text(stringResource(label), Modifier.semantics { liveRegion = LiveRegionMode.Polite })
}

@Composable
internal fun SettingTimeButton(
    time: LocalTime,
    label: Int,
    dialogTitle: Int,
    enabled: Boolean = true,
    onChange: (LocalTime) -> Unit
) {
    val context = LocalContext.current
    val is24Hour = DateFormat.is24HourFormat(context)
    val locale = LocalConfiguration.current.locales[0]
    val pattern = DateFormat.getBestDateTimePattern(locale, if (is24Hour) "Hm" else "hm")
    val formatted = time.format(DateTimeFormatter.ofPattern(pattern, locale))
    val dialogTheme = if (MaterialTheme.colorScheme.background.luminance() < 0.5f) {
        android.R.style.Theme_Material_Dialog_Alert
    } else {
        android.R.style.Theme_Material_Light_Dialog_Alert
    }
    SettingsButton(stringResource(label, formatted), enabled) {
        TimePickerDialog(context, dialogTheme, { _, hour, minute ->
            onChange(LocalTime.of(hour, minute))
        }, time.hour, time.minute, is24Hour).apply { setTitle(dialogTitle) }.show()
    }
}

@Composable
private fun <T> SettingsChoices(options: List<T>, selected: T, label: (T) -> Int, onSelect: (T) -> Unit) {
    Column(Modifier.selectableGroup()) {
        for (option in options) {
            Row(
                Modifier.fillMaxWidth().heightIn(min = 48.dp)
                    .selectable(selected = option == selected, role = Role.RadioButton) { onSelect(option) },
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                RadioButton(selected = option == selected, onClick = null)
                Text(stringResource(label(option)), Modifier.weight(1f))
            }
        }
    }
}

private fun WallpaperStyle.label() = when (this) {
    WallpaperStyle.INDIGO -> R.string.wallpaper_style_indigo
    WallpaperStyle.FOREST -> R.string.wallpaper_style_forest
    WallpaperStyle.INK -> R.string.wallpaper_style_ink
}

private fun ThemeMode.label() = when (this) {
    ThemeMode.SYSTEM -> R.string.theme_system
    ThemeMode.LIGHT -> R.string.theme_light
    ThemeMode.DARK -> R.string.theme_dark
}

@Composable
private fun StudyLimitButton(label: Int, value: Int, onSave: (Int) -> Unit) {
    var editing by rememberSaveable { mutableStateOf(false) }
    SettingsButton(stringResource(R.string.settings_limit_value, stringResource(label), value)) {
        editing = true
    }
    if (editing) {
        var input by rememberSaveable { mutableStateOf(value.toString()) }
        val number = input.toIntOrNull()?.takeIf { it >= 0 }
        AlertDialog(
            onDismissRequest = { editing = false },
            title = { Text(stringResource(label)) },
            text = {
                Column(Modifier.verticalScroll(rememberScrollState())) {
                    OutlinedTextField(
                        value = input,
                        onValueChange = { input = it },
                        label = { Text(stringResource(R.string.settings_limit_input)) },
                        isError = number == null,
                        supportingText = {
                            if (number == null) Text(stringResource(R.string.settings_limit_invalid))
                        },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                    )
                }
            },
            confirmButton = {
                SettingsButton(stringResource(R.string.settings_save), number != null) {
                    if (number != null) onSave(number)
                    editing = false
                }
            },
            dismissButton = { SettingsButton(stringResource(android.R.string.cancel)) { editing = false } }
        )
    }
}

@Composable
private fun BackupControls(viewModel: SettingsViewModel) {
    val busy by viewModel.backupBusy.collectAsStateWithLifecycle()
    val status by viewModel.backupMessage.collectAsStateWithLifecycle()
    val export = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) {
        it?.let(viewModel::exportProgress)
    }
    val import = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) {
        it?.let(viewModel::importProgress)
    }
    val filename = stringResource(R.string.backup_default_filename)
    var confirmImport by rememberSaveable { mutableStateOf(false) }
    SettingsCard(R.string.backup_title) {
        Text(stringResource(R.string.backup_description))
        SettingsButton(stringResource(R.string.backup_export), !busy) {
            export.launch(filename)
        }
        SettingsButton(stringResource(R.string.backup_import), !busy) { confirmImport = true }
        status?.let { SettingsStatus(it) }
    }
    if (confirmImport) {
        AlertDialog(
            onDismissRequest = { confirmImport = false },
            title = { Text(stringResource(R.string.backup_replace_title)) },
            text = {
                Text(
                    stringResource(R.string.backup_replace_description),
                    Modifier.verticalScroll(rememberScrollState())
                )
            },
            confirmButton = {
                SettingsButton(stringResource(R.string.backup_choose_file), !busy) {
                    confirmImport = false
                    import.launch(arrayOf("application/json", "application/octet-stream", "text/plain"))
                }
            },
            dismissButton = {
                SettingsButton(stringResource(android.R.string.cancel)) { confirmImport = false }
            }
        )
    }
}

@Composable
private fun SettingsButton(label: String, enabled: Boolean = true, onClick: () -> Unit) {
    TextButton(onClick, Modifier.sizeIn(minWidth = 48.dp, minHeight = 48.dp), enabled = enabled) {
        Text(label)
    }
}
