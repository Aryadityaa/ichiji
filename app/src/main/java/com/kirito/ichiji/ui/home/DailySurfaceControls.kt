package com.kirito.ichiji.ui.home

import android.Manifest
import android.app.TimePickerDialog
import android.content.Intent
import android.provider.Settings
import android.text.format.DateFormat
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kirito.ichiji.R
import com.kirito.ichiji.data.reminders.hasNotificationPermission
import com.kirito.ichiji.ui.components.GlassCard
import com.kirito.ichiji.ui.widget.lockScreenGuide
import java.time.LocalTime
import java.time.format.DateTimeFormatter

@Composable
internal fun WidgetGuide(viewModel: DailyKanjiViewModel) {
    val context = LocalContext.current
    val refreshFailed by viewModel.widgetRefreshFailed.collectAsStateWithLifecycle()
    var lockGuide by remember(context) { mutableIntStateOf(lockScreenGuide(context)) }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { lockGuide = lockScreenGuide(context) }

    GlassCard(Modifier.fillMaxWidth()) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            SurfaceHeading(R.string.widget_guide_title)
            Text(stringResource(R.string.widget_home_guide))
            Text(stringResource(lockGuide))
            if (refreshFailed) SurfaceStatus(R.string.widget_refresh_error)
        }
    }
}

@Composable
internal fun DailyNotificationControls(viewModel: DailyKanjiViewModel) {
    val context = LocalContext.current
    val settings by viewModel.notificationSettings.collectAsStateWithLifecycle()
    val busy by viewModel.notificationBusy.collectAsStateWithLifecycle()
    val failed by viewModel.notificationError.collectAsStateWithLifecycle()
    var allowed by remember(viewModel) { mutableStateOf(viewModel.notificationsAllowed()) }
    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
        allowed = viewModel.notificationsAllowed()
    }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { allowed = viewModel.notificationsAllowed() }

    val current = settings
    val enabled = current?.enabled == true
    GlassCard(Modifier.fillMaxWidth()) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            SurfaceHeading(R.string.daily_notification_title)
            Row(
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                    .toggleable(value = enabled, enabled = current != null && !busy, role = Role.Switch) { on ->
                        viewModel.setNotificationEnabled(on)
                        if (on && !hasNotificationPermission(context)) {
                            permission.launch(Manifest.permission.POST_NOTIFICATIONS)
                        }
                    },
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(stringResource(R.string.daily_notification_toggle), Modifier.weight(1f))
                Switch(checked = enabled, onCheckedChange = null, enabled = current != null && !busy)
            }
            if (current != null) {
                val is24Hour = DateFormat.is24HourFormat(context)
                val locale = LocalConfiguration.current.locales[0]
                val time = current.time
                val pattern = DateFormat.getBestDateTimePattern(locale, if (is24Hour) "Hm" else "hm")
                val formatted = time.format(DateTimeFormatter.ofPattern(pattern, locale))
                val dialogTheme = if (isSystemInDarkTheme()) android.R.style.Theme_Material_Dialog_Alert
                else android.R.style.Theme_Material_Light_Dialog_Alert
                TextButton(enabled = !busy, modifier = Modifier.heightIn(min = 48.dp), onClick = {
                    TimePickerDialog(context, dialogTheme, { _, hour, minute ->
                        viewModel.setNotificationTime(LocalTime.of(hour, minute))
                    }, time.hour, time.minute, is24Hour).apply {
                        setTitle(R.string.daily_notification_pick_time)
                    }.show()
                }) {
                    Text(stringResource(R.string.daily_notification_time, formatted))
                }
            }
            if (enabled && !allowed) {
                SurfaceStatus(R.string.daily_notification_blocked)
                TextButton(modifier = Modifier.heightIn(min = 48.dp), onClick = {
                    context.startActivity(Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                        .putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName))
                }) {
                    Text(stringResource(R.string.daily_notification_settings))
                }
            }
            if (failed) SurfaceStatus(R.string.daily_notification_error)
        }
    }
}

@Composable
private fun SurfaceHeading(label: Int) {
    Text(stringResource(label), Modifier.semantics { heading() }, style = MaterialTheme.typography.titleMedium)
}

@Composable
private fun SurfaceStatus(label: Int) {
    Text(stringResource(label), Modifier.semantics { liveRegion = LiveRegionMode.Polite })
}
