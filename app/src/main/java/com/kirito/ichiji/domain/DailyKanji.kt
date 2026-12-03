package com.kirito.ichiji.domain

import java.time.Clock
import java.time.LocalDate
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow

interface ActiveLevelSettings {
    val activeLevels: Flow<Set<JlptLevel>>
    suspend fun toggle(level: JlptLevel)

    companion object {
        val DefaultLevels = setOf(JlptLevel.N5)
    }
}

data class DailyKanjiSelection(val activeLevels: Set<JlptLevel>, val kanji: Kanji?, val date: LocalDate)

class DailyKanji(
    private val repository: KanjiRepository,
    private val settings: ActiveLevelSettings
) {
    fun observe(clock: Clock): Flow<DailyKanjiSelection> =
        observe(flow { emit(LocalDate.now(clock)) })

    @OptIn(ExperimentalCoroutinesApi::class)
    fun observe(dates: Flow<LocalDate>): Flow<DailyKanjiSelection> =
        settings.activeLevels.distinctUntilChanged().flatMapLatest { levels ->
            combine(repository.observeDailyPool(levels), dates) { entries, date ->
                DailyKanjiSelection(levels, selectDailyKanji(entries, levels, date), date)
            }
        }
}

internal fun selectDailyKanji(
    entries: List<Kanji>,
    activeLevels: Set<JlptLevel>,
    date: LocalDate
): Kanji? {
    val pool = entries.filter { it.level in activeLevels }.sortedBy(Kanji::literal)
    if (pool.isEmpty()) return null

    val index = Math.floorMod(date.toEpochDay(), pool.size.toLong()).toInt()
    return pool[index]
}
