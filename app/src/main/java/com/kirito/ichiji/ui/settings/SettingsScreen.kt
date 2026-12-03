package com.kirito.ichiji.ui.settings

import com.kirito.ichiji.ui.motion.*

import android.app.TimePickerDialog
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.draw.clip
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import com.kirito.ichiji.ui.redesign.Page
import com.kirito.ichiji.data.IchijiPreferences
import java.time.ZoneId
import java.time.format.FormatStyle
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import com.kirito.ichiji.ui.components.*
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
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kirito.ichiji.R
import com.kirito.ichiji.ui.theme.pastels
import com.kirito.ichiji.data.ThemeMode
import com.kirito.ichiji.data.WallpaperStyle
import com.kirito.ichiji.ui.components.LevelChips
import java.time.LocalTime
import java.time.format.DateTimeFormatter

@Composable
internal fun StudySettingsPage(viewModel: SettingsViewModel) {
    val preferences by viewModel.preferences.collectAsStateWithLifecycle()
    val levels by viewModel.activeLevels.collectAsStateWithLifecycle()
    val message by viewModel.settingsMessage.collectAsStateWithLifecycle()
    val haptic = rememberLightHaptic()
    Page {
        message?.let { SettingsStatus(it) }
        SettingsGroup(R.string.active_levels) {
            LevelChips(levels, { haptic(); viewModel.toggleLevel(it) }, levels.singleOrNull(), loading = levels.isEmpty())
        }
        val current = preferences
        if (current == null) {
            if (message == null) LoadingState()
        } else {
            SettingsGroup(R.string.pass3_daily_limits) {
                StudyLimitStepper(R.string.settings_new_cards_limit, current.limits.newCards,
                    step = { viewModel.adjustLimit(newCards = true, step = it) },
                    onSave = { viewModel.setLimit(newCards = true, value = it) })
                StudyLimitStepper(R.string.settings_reviews_limit, current.limits.reviews,
                    step = { viewModel.adjustLimit(newCards = false, step = it) },
                    onSave = { viewModel.setLimit(newCards = false, value = it) })
            }
            SettingsGroup(R.string.pass3_daily_kanji) {
                SettingTimeButton(current.changeTime, R.string.settings_change_time,
                    R.string.settings_pick_change_time, onChange = viewModel::setChangeTime)
            }
        }
    }
}

@Composable
internal fun BackupPage(viewModel: SettingsViewModel) {
    Page { BackupControls(viewModel) }
}

internal enum class PreferenceSheet { REMINDERS, THEME, LANGUAGE }

@Composable
internal fun ProfilePreferenceSheet(
    sheet: PreferenceSheet, viewModel: SettingsViewModel, preferences: IchijiPreferences, dismiss: () -> Unit
) {
    val title = when (sheet) {
        PreferenceSheet.REMINDERS -> R.string.pass2_reminders
        PreferenceSheet.THEME -> R.string.pass2_theme
        PreferenceSheet.LANGUAGE -> R.string.pass2_language
    }
    PreferenceBottomSheet(title, "${sheet.name.lowercase(java.util.Locale.ROOT)}_sheet", dismiss) {
        when (sheet) {
            PreferenceSheet.REMINDERS -> DailyNotificationControls(viewModel)
            PreferenceSheet.THEME -> ThemeOptions(preferences.theme, viewModel::setTheme)
            PreferenceSheet.LANGUAGE -> {
                SettingsRow(stringResource(R.string.pass2_english), icon = R.drawable.symbol_language,
                    modifier = Modifier.selectable(selected = true, role = Role.RadioButton) {},
                    trailing = { MaterialSymbol(R.drawable.symbol_check) })
                Text(stringResource(R.string.redesign_language_hint))
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PreferenceBottomSheet(
    title: Int, tag: String, dismiss: () -> Unit, content: @Composable () -> Unit
) {
    ModalBottomSheet(
        onDismissRequest = dismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        dragHandle = { BottomSheetDefaults.DragHandle() }
    ) {
        Column(Modifier.fillMaxWidth().testTag(tag).verticalScroll(rememberScrollState())
            .padding(start = 20.dp, end = 20.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)) {
            SettingsHeading(title)
            content()
        }
    }
}

@Composable
private fun ThemeOptions(selected: ThemeMode, select: (ThemeMode) -> Unit) {
    val haptic = rememberLightHaptic()
    Column(Modifier.selectableGroup(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        ThemeMode.entries.forEach { theme ->
            val active = theme == selected
            val shape = MaterialTheme.shapes.medium
            val source = remember { MutableInteractionSource() }
            Row(Modifier.fillMaxWidth().heightIn(min = 64.dp).pressScale(source)
                .clip(shape).background(MaterialTheme.colorScheme.surface)
                .border(1.dp, if (active) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.outlineVariant, shape)
                .selectable(active, interactionSource = source, indication = androidx.compose.material3.ripple(),
                    role = Role.RadioButton, onClick = { haptic(); select(theme) })
                .padding(12.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                ThemePreview(theme)
                Text(stringResource(theme.label()), Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
                if (active) MaterialSymbol(R.drawable.symbol_check)
            }
        }
    }
}

@Composable
private fun ThemePreview(theme: ThemeMode) {
    val shape = MaterialTheme.shapes.small
    Row(Modifier.size(width = 64.dp, height = 44.dp).clip(shape)) {
        if (theme != ThemeMode.DARK) MiniPalette(Modifier.weight(1f), Color(0xFFFAF6F3), Color(0xFF171717))
        if (theme != ThemeMode.LIGHT) MiniPalette(Modifier.weight(1f), Color(0xFF30292D), Color(0xFFF8EFF1))
    }
}

@Composable
private fun MiniPalette(modifier: Modifier, surface: Color, ink: Color) {
    Column(modifier.height(44.dp).background(surface).padding(6.dp),
        verticalArrangement = Arrangement.spacedBy(5.dp, Alignment.CenterVertically)) {
        Box(Modifier.fillMaxWidth(.70f).height(4.dp).background(ink, CircleShape))
        Box(Modifier.fillMaxWidth().height(10.dp).background(ink.copy(alpha = .20f), CircleShape))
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
    val formatted = formattedLocalTime(time)
    val dialogTheme = if (MaterialTheme.colorScheme.background.luminance() < 0.5f) {
        android.R.style.Theme_Material_Dialog_Alert
    } else {
        android.R.style.Theme_Material_Light_Dialog_Alert
    }
    SettingsRow(stringResource(label, formatted), enabled = enabled, icon = R.drawable.symbol_notifications,
        iconColor = pastels.pink, onClick = {
        TimePickerDialog(context, dialogTheme, { _, hour, minute ->
            onChange(LocalTime.of(hour, minute))
        }, time.hour, time.minute, is24Hour).apply { setTitle(dialogTitle) }.show()
    })
}

internal fun WallpaperStyle.label() = when (this) {
    WallpaperStyle.INDIGO -> R.string.wallpaper_style_indigo
    WallpaperStyle.FOREST -> R.string.wallpaper_style_forest
    WallpaperStyle.PAPER -> R.string.wallpaper_style_paper
    WallpaperStyle.INK -> R.string.wallpaper_style_ink
    WallpaperStyle.SAKURA_NIGHT -> R.string.pass3_style_sakura_night
    WallpaperStyle.AURORA -> R.string.pass3_style_aurora
    WallpaperStyle.MOONRISE -> R.string.pass3_style_moonrise
    WallpaperStyle.TORII_DAWN -> R.string.pass3_style_torii_dawn
    WallpaperStyle.ZEN_GARDEN -> R.string.pass3_style_zen_garden
    WallpaperStyle.SEIGAIHA_WAVES -> R.string.pass3_style_seigaiha_waves
    WallpaperStyle.BAMBOO_MIST -> R.string.pass3_style_bamboo_mist
}

internal fun ThemeMode.label() = when (this) {
    ThemeMode.SYSTEM -> R.string.theme_system
    ThemeMode.LIGHT -> R.string.theme_light
    ThemeMode.DARK -> R.string.theme_dark
}

@Composable
internal fun formattedLocalTime(time: LocalTime): String {
    val locale = LocalConfiguration.current.locales[0]
    val skeleton = if (DateFormat.is24HourFormat(LocalContext.current)) "Hm" else "hm"
    return time.format(DateTimeFormatter.ofPattern(DateFormat.getBestDateTimePattern(locale, skeleton), locale))
}

@Composable
private fun StudyLimitStepper(label: Int, value: Int, step: (Int) -> Unit, onSave: (Int) -> Unit) {
    var editing by rememberSaveable { mutableStateOf(false) }
    val title = stringResource(label)
    val displayValue = stringResource(R.string.polish_quantity, value)
    val editLabel = stringResource(R.string.pass3_edit_limit, title, displayValue)
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(title, style = MaterialTheme.typography.titleSmall)
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            IconPill(stringResource(R.string.pass3_decrease, title), enabled = value > 0, action = { step(-1) }) {
                Text(stringResource(R.string.pass3_minus), style = MaterialTheme.typography.titleLarge)
            }
            TextButton(onClick = { editing = true },
                modifier = Modifier.weight(1f).sizeIn(minHeight = 48.dp).semantics { contentDescription = editLabel },
                contentPadding = PaddingValues(4.dp)) {
                Text(displayValue, textAlign = TextAlign.Center)
            }
            IconPill(stringResource(R.string.pass3_increase, title), enabled = value < Int.MAX_VALUE, action = { step(1) }) {
                Text(stringResource(R.string.pass3_plus), style = MaterialTheme.typography.titleLarge)
            }
        }
    }
    if (editing) {
        var input by rememberSaveable { mutableStateOf(value.toString()) }
        val number = input.toIntOrNull()?.takeIf { it >= 0 }
        PreferenceBottomSheet(label, "study_limit_editor", { editing = false }) {
            OutlinedTextField(input, { input = it }, Modifier.fillMaxWidth(),
                label = { Text(stringResource(R.string.settings_limit_input)) }, isError = number == null,
                singleLine = true, supportingText = {
                    if (number == null) Text(stringResource(R.string.settings_limit_invalid))
                }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))
            PrimaryButton(stringResource(R.string.settings_save), enabled = number != null) {
                if (number != null) onSave(number)
                editing = false
            }
        }
    }
}

@Composable
private fun BackupControls(viewModel: SettingsViewModel) {
    val preferences by viewModel.preferences.collectAsStateWithLifecycle()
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
    SettingsGroup(R.string.polish_data_backup) {
        Text(stringResource(R.string.backup_description))
        Text(stringResource(R.string.pass3_backup_local))
        preferences?.lastExport?.atZone(ZoneId.systemDefault())?.let {
            val date = it.format(DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM))
            Text(stringResource(R.string.pass3_last_export, date, formattedLocalTime(it.toLocalTime())))
        }
        SettingsRow(stringResource(R.string.backup_export), icon = R.drawable.symbol_cloud_upload, enabled = !busy, onClick = { export.launch(filename) })
        SettingsRow(stringResource(R.string.backup_import), icon = R.drawable.symbol_cloud_download, iconColor = pastels.sky, enabled = !busy, onClick = { confirmImport = true })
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
