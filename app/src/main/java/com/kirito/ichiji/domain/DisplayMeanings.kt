package com.kirito.ichiji.domain

private val radicalNote = Regex("""\bradical\s*\(\s*no\.\s*\d+\s*\)""", RegexOption.IGNORE_CASE)

internal fun Kanji.displayMeanings(): List<String> = meanings.filterNot(radicalNote::containsMatchIn)
