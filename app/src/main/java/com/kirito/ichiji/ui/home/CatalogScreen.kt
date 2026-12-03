package com.kirito.ichiji.ui.home

import com.kirito.ichiji.ui.motion.*

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.runtime.remember
import com.kirito.ichiji.ui.components.EmptyState
import com.kirito.ichiji.ui.components.LoadingState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kirito.ichiji.R
import com.kirito.ichiji.domain.Kanji
import com.kirito.ichiji.ui.components.PastelCard
import com.kirito.ichiji.ui.components.KanjiContent
import com.kirito.ichiji.ui.components.LevelChips

@Composable
internal fun CatalogScreen(viewModel: CatalogViewModel, openDetail: (String) -> Unit) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    LazyColumn(
        modifier = Modifier.widthIn(max = 600.dp).fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item { LevelChips(setOf(state.level), viewModel::select) }
        item {
            val entries = state.entries
            val status = when {
                state.failed -> stringResource(R.string.catalog_error)
                entries == null -> stringResource(R.string.catalog_loading)
                entries.isEmpty() -> stringResource(R.string.catalog_empty)
                else -> pluralStringResource(R.plurals.catalog_count, entries.size, entries.size)
            }
            when {
                state.failed || entries?.isEmpty() == true -> EmptyState(status)
                entries == null -> LoadingState()
                else -> Text(status, Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                    style = MaterialTheme.typography.labelLarge)
            }
        }
        kanjiCards(state.entries.orEmpty(), openDetail)
    }
}

@Composable
internal fun CatalogResultsScreen(viewModel: CatalogViewModel, search: Boolean, openDetail: (String) -> Unit) {
    val results by (if (search) viewModel.searchResults else viewModel.savedResults).collectAsStateWithLifecycle()
    val query = if (search) viewModel.query.collectAsStateWithLifecycle().value else ""
    LazyColumn(
        modifier = Modifier.widthIn(max = 600.dp).fillMaxSize().imePadding(),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (search) {
            item {
                OutlinedTextField(
                    value = query,
                    onValueChange = viewModel::search,
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text(stringResource(R.string.search_query)) },
                    singleLine = true
                )
            }
        }
        item {
            val entries = results.entries
            val message = when {
                search && query.isBlank() -> stringResource(R.string.search_prompt)
                results.failed -> stringResource(R.string.catalog_error)
                entries == null -> stringResource(R.string.catalog_loading)
                entries.isEmpty() -> stringResource(if (search) R.string.search_empty else R.string.bookmarks_empty)
                else -> pluralStringResource(R.plurals.catalog_count, entries.size, entries.size)
            }
            when {
                results.failed || entries?.isEmpty() == true || (search && query.isBlank()) ->
                    EmptyState(message, if (search && query.isNotBlank()) stringResource(R.string.polish_clear_search) else null,
                        if (search && query.isNotBlank()) ({ viewModel.search("") }) else null)
                entries == null -> LoadingState()
                else -> Text(message, Modifier.semantics { liveRegion = LiveRegionMode.Polite })
            }
        }
        if (!search || query.isNotBlank()) kanjiCards(results.entries.orEmpty(), openDetail, showLevel = true)
    }
}

private fun LazyListScope.kanjiCards(
    entries: List<Kanji>,
    openDetail: (String) -> Unit,
    showLevel: Boolean = false
) {
    itemsIndexed(entries, key = { _, kanji -> kanji.literal }) { index, kanji ->
        val motion = LocalPolishMotion.current
        val placement = if (motion) Modifier.animateItem(fadeInSpec = null, fadeOutSpec = null,
            placementSpec = androidx.compose.animation.core.spring(dampingRatio = .8f, stiffness = 200f))
            else Modifier
        PastelCard(
            modifier = placement.fillMaxWidth(),
            contentPadding = PaddingValues(18.dp),
            onClickLabel = stringResource(R.string.open_kanji_detail),
            onClick = { openDetail(kanji.literal) }
        ) {
            KanjiContent(kanji, large = false, showLevel = showLevel)
        }
    }
}
