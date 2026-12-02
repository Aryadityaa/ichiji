package com.kirito.ichiji.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.kirito.ichiji.R
import com.kirito.ichiji.domain.JlptLevel
import com.kirito.ichiji.domain.Kanji
import com.kirito.ichiji.domain.displayMeanings
import com.kirito.ichiji.ui.theme.kanjiTypography

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun LevelChips(
    selectedLevels: Set<JlptLevel>,
    onSelect: (JlptLevel) -> Unit,
    requiredLevel: JlptLevel? = null,
    availableLevels: Set<JlptLevel> = JlptLevel.entries.toSet(),
    loading: Boolean = false
) {
    val colors = MaterialTheme.colorScheme
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        JlptLevel.entries.filter { it in availableLevels }.forEach { level ->
            val description = stringResource(R.string.jlpt_level, level.number)
            FilterChip(
                selected = level in selectedLevels,
                onClick = { onSelect(level) },
                enabled = !loading && level != requiredLevel,
                label = { Text(stringResource(R.string.catalog_level, level.number)) },
                modifier = Modifier.sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                    .semantics { contentDescription = description },
                colors = FilterChipDefaults.filterChipColors(
                    disabledLabelColor = colors.onSurfaceVariant,
                    disabledSelectedContainerColor = colors.secondaryContainer
                )
            )
        }
    }
}

@Composable
internal fun KanjiContent(
    kanji: Kanji,
    large: Boolean,
    modifier: Modifier = Modifier,
    showLevel: Boolean = large
) {
    val alignment = if (large) Alignment.CenterHorizontally else Alignment.Start
    val textAlign = if (large) TextAlign.Center else TextAlign.Start
    val separator = stringResource(R.string.catalog_list_separator)
    val meanings = kanji.displayMeanings()
    Column(
        modifier = modifier,
        horizontalAlignment = alignment,
        verticalArrangement = Arrangement.spacedBy(if (large) 8.dp else 4.dp)
    ) {
        Text(kanji.literal, style = kanjiTypography(large), color = MaterialTheme.colorScheme.primary)
        if (meanings.isNotEmpty() || large) {
            Text(
                meanings.joinToString(separator).ifEmpty { stringResource(R.string.meaning_unavailable) },
                style = if (large) MaterialTheme.typography.titleLarge else MaterialTheme.typography.bodyLarge,
                textAlign = textAlign
            )
        }
        if (kanji.onReadings.isNotEmpty() || large) {
            Reading(R.string.catalog_on, kanji.onReadings, separator, textAlign)
        }
        if (kanji.kunReadings.isNotEmpty() || large) {
            Reading(R.string.catalog_kun, kanji.kunReadings, separator, textAlign)
        }
        val strokes = pluralStringResource(R.plurals.catalog_strokes, kanji.strokeCount, kanji.strokeCount)
        val metadata = if (showLevel) {
            val level = stringResource(R.string.jlpt_level, kanji.level.number)
            stringResource(R.string.kanji_metadata, level, strokes)
        } else {
            strokes
        }
        Text(metadata, style = MaterialTheme.typography.labelLarge, textAlign = textAlign)
    }
}

@Composable
private fun Reading(label: Int, readings: List<String>, separator: String, textAlign: TextAlign) {
    val reading = readings.joinToString(separator).ifEmpty { stringResource(R.string.reading_unavailable) }
    Text(
        stringResource(label, reading),
        style = MaterialTheme.typography.bodyMedium,
        textAlign = textAlign
    )
}
