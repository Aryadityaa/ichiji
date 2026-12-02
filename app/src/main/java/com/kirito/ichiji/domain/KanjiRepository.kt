package com.kirito.ichiji.domain

import kotlinx.coroutines.flow.Flow

enum class JlptLevel(val number: Int) {
    N5(5), N4(4), N3(3), N2(2), N1(1)
}

data class Kanji(
    val literal: String,
    val level: JlptLevel,
    val strokeCount: Int,
    val meanings: List<String>,
    val onReadings: List<String>,
    val kunReadings: List<String>
)

interface KanjiRepository {
    fun observeLevel(level: JlptLevel): Flow<List<Kanji>>
    fun observeLevels(levels: Set<JlptLevel>): Flow<List<Kanji>>
    fun observeDailyPool(levels: Set<JlptLevel>): Flow<List<Kanji>>
    fun observeKanji(literal: String): Flow<Kanji?>
    suspend fun strokePaths(literal: String): List<String>
}
