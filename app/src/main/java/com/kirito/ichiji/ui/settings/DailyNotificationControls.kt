package com.kirito.ichiji.ui.settings

import com.kirito.ichiji.ui.motion.*

import android.Manifest
import android.content.Intent
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kirito.ichiji.R
import com.kirito.ichiji.data.reminders.hasNotificationPermission
import com.kirito.ichiji.ui.components.*

@Composable
internal fun DailyNotificationControls(viewModel: SettingsViewModel) {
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
    val haptic = rememberLightHaptic()
    SettingsRow(
        title = stringResource(R.string.daily_notification_toggle),
        icon = R.drawable.symbol_notifications,
        modifier = Modifier.toggleable(value = enabled, enabled = current != null && !busy, role = Role.Switch) { on ->
            haptic()
            viewModel.setNotificationEnabled(on)
            if (on && !hasNotificationPermission(context)) {
                permission.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        },
        trailing = { Switch(checked = enabled, onCheckedChange = null, enabled = current != null && !busy) }
    )
    if (current != null) {
        SettingTimeButton(
            time = current.time,
            label = R.string.daily_notification_time,
            dialogTitle = R.string.daily_notification_pick_time,
            enabled = !busy,
            onChange = viewModel::setNotificationTime
        )
    }
    SettingsStatus(if (allowed) R.string.pass3_notifications_allowed else R.string.pass3_notifications_denied)
    if (!allowed) {
        TextButton(modifier = Modifier.heightIn(min = 48.dp), onClick = {
            context.startActivity(Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                .putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName))
        }) {
            Text(stringResource(R.string.daily_notification_settings))
        }
    }
    Text(stringResource(R.string.pass3_battery_tip))
    if (failed) SettingsStatus(R.string.daily_notification_error)
}
