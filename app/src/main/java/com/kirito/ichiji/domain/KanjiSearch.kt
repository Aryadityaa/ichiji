package com.kirito.ichiji.domain

import java.text.Normalizer
import java.util.Locale

internal class KanjiSearch(catalog: List<Kanji>) {
    val entries = catalog.sortedWith(compareBy({ it.level.ordinal }, { it.strokeCount }, { it.literal }))
    private val indexed = entries.map { kanji ->
        SearchEntry(
            kanji,
            kanji.displayMeanings().map(String::normalized),
            (kanji.onReadings + kanji.kunReadings).map(String::normalizedReading)
        )
    }

    fun find(input: String): List<Kanji> {
        val query = input.trim().normalized()
        if (query.isBlank()) return emptyList()
        val reading = query.normalizedReading()
        return indexed.asSequence().filter { entry ->
            entry.kanji.literal.contains(query) ||
                entry.meanings.any { query in it } ||
                (reading.isNotBlank() && entry.readings.any { reading in it })
        }.map(SearchEntry::kanji).toList()
    }

    private data class SearchEntry(val kanji: Kanji, val meanings: List<String>, val readings: List<String>)
}

private fun String.normalized() = Normalizer.normalize(this, Normalizer.Form.NFKC).lowercase(Locale.ROOT)

private fun String.normalizedReading() = buildString {
    for (character in this@normalizedReading.normalized()) {
        when (character) {
            in 'ァ'..'ヶ' -> append(character - ('ァ' - 'ぁ'))
            '.', '-' -> Unit // KANJIDIC2 marks okurigana and affixes in readings.
            else -> append(character)
        }
    }
}
