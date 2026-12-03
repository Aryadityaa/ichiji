package com.kirito.ichiji.ui.redesign

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.kirito.ichiji.R
import com.kirito.ichiji.domain.Kanji
import com.kirito.ichiji.domain.displayMeanings
import com.kirito.ichiji.ui.theme.kanjiTypography
import com.kirito.ichiji.ui.theme.pastels

@Composable
internal fun DetailFacts(kanji: Kanji) {
    val separator = stringResource(R.string.catalog_list_separator)
    val missing = stringResource(R.string.reading_unavailable)
    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Surface(shape = CircleShape, color = pastels.mint) {
            Box(Modifier.sizeIn(minWidth = 140.dp, minHeight = 140.dp).padding(14.dp), contentAlignment = Alignment.Center) {
                Text(kanji.literal, style = kanjiTypography(true))
            }
        }
        Text(kanji.kunReadings.firstOrNull() ?: kanji.onReadings.firstOrNull() ?: missing)
        Fact(R.string.redesign_meaning, kanji.displayMeanings().joinToString(separator)
            .ifEmpty { stringResource(R.string.meaning_unavailable) }, pastels.mint)
        Fact(R.string.redesign_on, kanji.onReadings.joinToString(separator).ifEmpty { missing }, pastels.lavender)
        Fact(R.string.redesign_kun, kanji.kunReadings.joinToString(separator).ifEmpty { missing }, pastels.pink)
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Surface(Modifier.weight(1f), color = pastels.pink, shape = MaterialTheme.shapes.medium) {
                Box(Modifier.padding(12.dp)) { Stat(stringResource(R.string.redesign_stroke), kanji.strokeCount.toString()) }
            }
            Surface(Modifier.weight(1f), color = pastels.lavender, shape = MaterialTheme.shapes.medium) {
                Box(Modifier.padding(12.dp)) { Stat(stringResource(R.string.redesign_level), stringResource(R.string.jlpt_level, kanji.level.number)) }
            }
        }
    }
}
@Composable
private fun Fact(label: Int, value: String, color: Color) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(9.dp),
        verticalAlignment = Alignment.CenterVertically) {
        Surface(color = color, shape = CircleShape) {
            Text(stringResource(label), Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                style = MaterialTheme.typography.labelMedium)
        }
        Text(value, Modifier.weight(1f))
    }
}
