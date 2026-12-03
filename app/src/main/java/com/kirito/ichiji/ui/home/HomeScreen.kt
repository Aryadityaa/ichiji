package com.kirito.ichiji.ui.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kirito.ichiji.R
import com.kirito.ichiji.data.WallpaperStyle
import com.kirito.ichiji.ui.settings.label
import com.kirito.ichiji.ui.settings.formattedLocalTime
import java.time.ZoneId
import com.kirito.ichiji.ui.components.PastelCard

@Composable
internal fun WallpaperControls(viewModel: DailyKanjiViewModel, savedStyle: WallpaperStyle) {
    val enabled by viewModel.wallpaperEnabled.collectAsStateWithLifecycle()
    val busy by viewModel.wallpaperBusy.collectAsStateWithLifecycle()
    val message by viewModel.wallpaperMessage.collectAsStateWithLifecycle()
    val automaticMessage by viewModel.automaticWallpaperMessage.collectAsStateWithLifecycle()
    val applied by viewModel.appliedWallpaper.collectAsStateWithLifecycle()
    PastelCard(Modifier.fillMaxWidth()) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                stringResource(R.string.wallpaper_title),
                Modifier.semantics { heading() },
                style = MaterialTheme.typography.titleMedium
            )
            Row(
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                    .toggleable(
                        value = enabled == true,
                        enabled = enabled != null && !busy,
                        role = Role.Switch,
                        onValueChange = viewModel::setWallpaperEnabled
                    ),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(stringResource(R.string.wallpaper_daily_toggle), Modifier.weight(1f))
                Switch(checked = enabled == true, onCheckedChange = null, enabled = enabled != null && !busy)
            }
            val appliedStyle = WallpaperStyle.entries.firstOrNull { it.name == applied?.selection?.styleId }
            if (appliedStyle != null) {
                val label = stringResource(appliedStyle.label())
                val time = applied?.time?.atZone(ZoneId.systemDefault())
                val status = if (time == null) stringResource(R.string.pass3_applied_style, label)
                    else stringResource(R.string.pass3_applied_at, label,
                        formattedLocalTime(time.toLocalTime()))
                Text(status, Modifier.semantics { liveRegion = LiveRegionMode.Polite })
                Text(stringResource(R.string.pass3_daily_style, label))
            } else {
                Text(stringResource(R.string.pass3_daily_style_initial, stringResource(savedStyle.label())))
            }
            val status = when {
                busy -> R.string.wallpaper_working
                message != null && message != R.string.wallpaper_applied -> message
                else -> automaticMessage.takeIf { enabled == true }
            }
            if (status != null) {
                Text(stringResource(status), Modifier.semantics { liveRegion = LiveRegionMode.Polite })
            }
        }
    }
}
