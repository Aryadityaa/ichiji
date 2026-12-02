package com.kirito.ichiji.ui.home

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.intl.LocaleList
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kirito.ichiji.R
import com.kirito.ichiji.domain.JlptLevel
import com.kirito.ichiji.domain.Kanji

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun HomeScreen(viewModel: CatalogViewModel) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    var showAbout by rememberSaveable { mutableStateOf(false) }
    BackHandler(enabled = showAbout) { showAbout = false }

    Scaffold(topBar = {
        TopAppBar(
            title = {
                Text(
                    stringResource(if (showAbout) R.string.about_title else R.string.app_name),
                    Modifier.semantics { heading() }
                )
            },
            actions = {
                TextButton(onClick = { showAbout = !showAbout }, modifier = Modifier.heightIn(min = 48.dp)) {
                    Text(stringResource(if (showAbout) R.string.catalog_back else R.string.about_title))
                }
            }
        )
    }) { padding ->
        Box(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentAlignment = Alignment.TopCenter
        ) {
            if (showAbout) {
                AboutCredits()
            } else {
                Catalog(state, viewModel::select)
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun Catalog(state: CatalogState, select: (JlptLevel) -> Unit) {
    LazyColumn(
        modifier = Modifier.widthIn(max = 640.dp).fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 24.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text(
                stringResource(R.string.catalog_title),
                Modifier.semantics { heading() },
                style = MaterialTheme.typography.headlineMedium
            )
        }
        item {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                JlptLevel.entries.forEach { level ->
                    FilterChip(
                        selected = state.level == level,
                        onClick = { select(level) },
                        label = { Text(stringResource(R.string.catalog_level, level.number)) },
                        modifier = Modifier.sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                    )
                }
            }
        }
        item {
            val entries = state.entries
            val status = when {
                state.failed -> stringResource(R.string.catalog_error)
                entries == null -> stringResource(R.string.catalog_loading)
                entries.isEmpty() -> stringResource(R.string.catalog_empty)
                else -> pluralStringResource(R.plurals.catalog_count, entries.size, entries.size)
            }
            Text(
                status,
                Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                style = MaterialTheme.typography.labelLarge
            )
        }
        items(state.entries.orEmpty(), key = Kanji::literal) { kanji ->
            KanjiRow(kanji)
        }
    }
}

@Composable
private fun KanjiRow(kanji: Kanji) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(
            kanji.literal,
            style = MaterialTheme.typography.headlineLarge.copy(localeList = LocaleList("ja-JP"))
        )
        if (kanji.meanings.isNotEmpty()) {
            Text(kanji.meanings.joinToString(stringResource(R.string.catalog_list_separator)))
        }
        if (kanji.onReadings.isNotEmpty()) Reading(R.string.catalog_on, kanji.onReadings)
        if (kanji.kunReadings.isNotEmpty()) Reading(R.string.catalog_kun, kanji.kunReadings)
        Text(
            pluralStringResource(R.plurals.catalog_strokes, kanji.strokeCount, kanji.strokeCount),
            style = MaterialTheme.typography.bodySmall
        )
        HorizontalDivider(modifier = Modifier.padding(top = 8.dp))
    }
}

@Composable
private fun Reading(label: Int, readings: List<String>) {
    Text(
        stringResource(label, readings.joinToString(stringResource(R.string.catalog_list_separator))),
        style = MaterialTheme.typography.bodyMedium
    )
}

@Composable
private fun AboutCredits() {
    Column(
        modifier = Modifier.widthIn(max = 640.dp)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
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
    }
}

@Composable
private fun CreditLink(label: Int, url: Int) {
    val destination = stringResource(url)
    val uriHandler = LocalUriHandler.current
    TextButton(
        onClick = { uriHandler.openUri(destination) },
        modifier = Modifier.heightIn(min = 48.dp)
    ) {
        Text(stringResource(label))
    }
}
