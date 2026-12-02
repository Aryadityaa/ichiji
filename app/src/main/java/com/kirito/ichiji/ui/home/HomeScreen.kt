package com.kirito.ichiji.ui.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kirito.ichiji.R
import com.kirito.ichiji.ui.components.GlassCard
import com.kirito.ichiji.ui.components.KanjiContent
import com.kirito.ichiji.ui.components.LevelChips
import com.kirito.ichiji.ui.learning.StudyButton

@Composable
internal fun HomeScreen(
    viewModel: DailyKanjiViewModel,
    dueToday: Int?,
    openBrowse: () -> Unit,
    openSearch: () -> Unit,
    openBookmarks: () -> Unit,
    openDetail: (String) -> Unit,
    openReview: () -> Unit,
    openQuiz: () -> Unit,
    openProgress: () -> Unit
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val saveFailed by viewModel.saveFailed.collectAsStateWithLifecycle()
    val selection = state.selection
    val kanji = selection?.kanji
    Column(
        modifier = Modifier.widthIn(max = 640.dp).fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text(
            stringResource(R.string.today_title),
            Modifier.semantics { heading() },
            style = MaterialTheme.typography.headlineMedium
        )
        GlassCard(
            modifier = Modifier.fillMaxWidth(),
            onClickLabel = stringResource(R.string.open_kanji_detail),
            onClick = kanji?.let { { openDetail(it.literal) } }
        ) {
            if (kanji != null) {
                KanjiContent(kanji, large = true, modifier = Modifier.fillMaxWidth())
            } else {
                val status = when {
                    state.failed -> R.string.catalog_error
                    selection == null -> R.string.catalog_loading
                    else -> R.string.daily_empty
                }
                Text(stringResource(status), Modifier.semantics { liveRegion = LiveRegionMode.Polite })
            }
        }
        WallpaperControls(viewModel, canApply = kanji != null)
        GlassCard(Modifier.fillMaxWidth()) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (dueToday != null) {
                    Text(
                        pluralStringResource(R.plurals.reviews_due_today, dueToday, dueToday),
                        Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                        style = MaterialTheme.typography.titleMedium
                    )
                }
                StudyButton(stringResource(R.string.review_title), onClick = openReview)
                StudyButton(stringResource(R.string.quiz_title), onClick = openQuiz)
                StudyButton(stringResource(R.string.progress_title), onClick = openProgress)
            }
        }
        if (selection != null) {
            GlassCard(Modifier.fillMaxWidth()) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        stringResource(R.string.active_levels),
                        Modifier.semantics { heading() },
                        style = MaterialTheme.typography.titleMedium
                    )
                    LevelChips(
                        selectedLevels = selection.activeLevels,
                        onSelect = viewModel::toggle,
                        requiredLevel = selection.activeLevels.singleOrNull()
                    )
                    if (saveFailed) {
                        Text(
                            stringResource(R.string.active_levels_error),
                            Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }
        }
        Button(onClick = openBrowse, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
            Text(stringResource(R.string.browse_all))
        }
        StudyButton(stringResource(R.string.search_title), onClick = openSearch)
        StudyButton(stringResource(R.string.bookmarks_title), onClick = openBookmarks)
        WidgetGuide(viewModel)
        DailyNotificationControls(viewModel)
    }
}

@Composable
private fun WallpaperControls(viewModel: DailyKanjiViewModel, canApply: Boolean) {
    val enabled by viewModel.wallpaperEnabled.collectAsStateWithLifecycle()
    val busy by viewModel.wallpaperBusy.collectAsStateWithLifecycle()
    val message by viewModel.wallpaperMessage.collectAsStateWithLifecycle()
    val automaticMessage by viewModel.automaticWallpaperMessage.collectAsStateWithLifecycle()
    GlassCard(Modifier.fillMaxWidth()) {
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
            Button(
                onClick = viewModel::applyWallpaper,
                enabled = canApply && !busy,
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
            ) {
                Text(stringResource(R.string.wallpaper_apply_today))
            }
            val status = when {
                busy -> R.string.wallpaper_working
                message != null && message != R.string.wallpaper_applied -> message
                else -> automaticMessage.takeIf { enabled == true } ?: message
            }
            if (status != null) {
                Text(stringResource(status), Modifier.semantics { liveRegion = LiveRegionMode.Polite })
            }
        }
    }
}
