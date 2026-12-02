package com.kirito.ichiji.ui.home

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kirito.ichiji.R
import com.kirito.ichiji.ui.components.GlassCard
import com.kirito.ichiji.ui.components.KanjiContent
import kotlinx.coroutines.flow.Flow

@Composable
internal fun IchijiScreen(daily: DailyKanjiViewModel, catalog: CatalogViewModel, detailRequests: Flow<String>) {
    var browse by rememberSaveable { mutableStateOf(false) }
    var about by rememberSaveable { mutableStateOf(false) }
    var detail by rememberSaveable { mutableStateOf<String?>(null) }
    LaunchedEffect(detailRequests) {
        detailRequests.collect { literal ->
            browse = false
            about = false
            detail = literal
        }
    }
    val screenState = rememberSaveableStateHolder()
    val canGoBack = browse || about || detail != null
    val goBack: () -> Unit = {
        when {
            detail != null -> detail = null
            about -> about = false
            else -> browse = false
        }
    }
    BackHandler(enabled = canGoBack, onBack = goBack)

    val title = when {
        detail != null -> R.string.kanji_detail_title
        about -> R.string.about_title
        browse -> R.string.catalog_title
        else -> R.string.app_name
    }
    Scaffold(
        containerColor = Color.Transparent,
        contentColor = MaterialTheme.colorScheme.onBackground,
        topBar = {
            Row(
                modifier = Modifier.fillMaxWidth()
                    .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal))
                    .heightIn(min = 64.dp)
                    .padding(horizontal = 8.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (canGoBack) ScreenAction(R.string.back, goBack)
                Text(
                    stringResource(title),
                    Modifier.weight(1f).padding(horizontal = 12.dp).semantics { heading() },
                    style = MaterialTheme.typography.titleLarge
                )
                if (!about && detail == null) {
                    ScreenAction(R.string.about_title) { about = true }
                }
            }
        }
    ) { padding ->
        Box(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentAlignment = Alignment.TopCenter
        ) {
            val literal = detail
            when {
                literal != null -> DetailScreen(catalog, literal)
                about -> AboutCredits()
                browse -> screenState.SaveableStateProvider("browse") {
                    CatalogScreen(catalog) { detail = it }
                }
                else -> screenState.SaveableStateProvider("home") {
                    HomeScreen(daily, openBrowse = { browse = true }, openDetail = { detail = it })
                }
            }
        }
    }
}

@Composable
private fun ScreenAction(label: Int, action: () -> Unit) {
    TextButton(onClick = action, modifier = Modifier.sizeIn(minWidth = 48.dp, minHeight = 48.dp)) {
        Text(stringResource(label))
    }
}

@Composable
private fun DetailScreen(viewModel: CatalogViewModel, literal: String) {
    val entry = remember(viewModel, literal) { viewModel.detail(literal) }
    val state by entry.collectAsStateWithLifecycle(initialValue = DetailState())
    Column(
        modifier = Modifier.widthIn(max = 640.dp).fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 12.dp)
    ) {
        GlassCard(Modifier.fillMaxWidth()) {
            val kanji = state.kanji
            if (kanji != null) {
                KanjiContent(kanji, large = true, modifier = Modifier.fillMaxWidth())
            } else {
                val status = if (state.loading) R.string.catalog_loading else R.string.kanji_detail_unavailable
                Text(stringResource(status), Modifier.semantics { liveRegion = LiveRegionMode.Polite })
            }
        }
    }
}

@Composable
private fun AboutCredits() {
    Column(
        modifier = Modifier.widthIn(max = 640.dp).fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 12.dp)
    ) {
        GlassCard(Modifier.fillMaxWidth()) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(stringResource(R.string.about_community_levels))
                Text(stringResource(R.string.about_dictionary))
                CreditLink(R.string.about_dictionary_project, R.string.about_dictionary_project_url)
                CreditLink(R.string.about_dictionary_terms, R.string.about_dictionary_terms_url)
                Text(stringResource(R.string.about_levels_credit))
                CreditLink(R.string.about_levels_source, R.string.about_levels_source_url)
                CreditLink(R.string.about_license_4, R.string.about_license_4_url)
                Text(stringResource(R.string.about_strokes_credit))
                CreditLink(R.string.about_strokes_source, R.string.about_strokes_source_url)
                CreditLink(R.string.about_license_3, R.string.about_license_3_url)
                Text(stringResource(R.string.about_font_credit))
                CreditLink(R.string.about_font_license, R.string.about_font_license_url)
            }
        }
    }
}

@Composable
private fun CreditLink(label: Int, url: Int) {
    val destination = stringResource(url)
    val uriHandler = LocalUriHandler.current
    ScreenAction(label) { uriHandler.openUri(destination) }
}
