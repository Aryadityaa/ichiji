package com.kirito.ichiji

import com.kirito.ichiji.domain.ActiveLevelSettings
import com.kirito.ichiji.domain.DailyKanji
import com.kirito.ichiji.domain.JlptLevel
import com.kirito.ichiji.domain.Kanji
import com.kirito.ichiji.domain.KanjiRepository
import com.kirito.ichiji.domain.selectDailyKanji
import java.time.Clock
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZoneOffset
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Test

class DailyKanjiTest {
    private val n5 = setOf(JlptLevel.N5)
    private val n4 = setOf(JlptLevel.N4)
    private val date = LocalDate.of(2026, 12, 2)
    private val entries = listOf(
        entry("一", JlptLevel.N5), entry("七", JlptLevel.N5), entry("二", JlptLevel.N5),
        entry("力", JlptLevel.N4), entry("夕", JlptLevel.N4)
    )

    @Test
    fun sameCalendarDateGivesSameKanjiRegardlessOfCatalogOrder() {
        assertEquals(
            selectDailyKanji(entries, n5, date),
            selectDailyKanji(entries.reversed(), n5, date)
        )
    }

    @Test
    fun consecutiveDatesGiveDifferentKanjiWithinTheSameCycle() {
        assertNotEquals(
            selectDailyKanji(entries, n5, date),
            selectDailyKanji(entries, n5, date.plusDays(1))
        )
    }

    @Test
    fun changingActiveLevelsChangesThePool() {
        val multiLevelCycle = (0L..4L).map { selectDailyKanji(entries, n5 + n4, date.plusDays(it)) }
        assertEquals(entries.toSet(), multiLevelCycle.toSet())
        assertEquals(JlptLevel.N5, selectDailyKanji(entries, n5, date)?.level)
        assertEquals(JlptLevel.N4, selectDailyKanji(entries, n4, date)?.level)
    }

    @Test
    fun exhaustedPoolWrapsAfterUsingEachKanjiOnce() {
        val cycle = (0L..3L).map { selectDailyKanji(entries, n5, date.plusDays(it)) }
        assertEquals(entries.filter { it.level in n5 }.toSet(), cycle.take(3).toSet())
        assertEquals(cycle.first(), cycle.last())
    }

    @Test
    fun noMatchingEntriesGivesNoSelection() {
        assertNull(selectDailyKanji(entries, setOf(JlptLevel.N1), date))
    }

    @Test
    fun injectedClockUsesItsLocalCalendarDate() = runBlocking {
        val repository = object : KanjiRepository {
            override fun observeLevel(level: JlptLevel) = observeLevels(setOf(level))
            override fun observeLevels(levels: Set<JlptLevel>) = flowOf(entries.filter { it.level in levels })
            override fun observeDailyPool(levels: Set<JlptLevel>) = observeLevels(levels)
            override fun observeKanji(literal: String) = flowOf(entries.find { it.literal == literal })
            override suspend fun strokePaths(literal: String) = emptyList<String>()
        }
        val settings = object : ActiveLevelSettings {
            override val activeLevels = flowOf(n5)
            override suspend fun toggle(level: JlptLevel) = Unit
        }
        val daily = DailyKanji(repository, settings)
        val instant = Instant.parse("2026-12-02T22:00:00Z")
        val utc = daily.observe(Clock.fixed(instant, ZoneOffset.UTC)).first()
        val tokyo = daily.observe(Clock.fixed(instant, ZoneId.of("Asia/Tokyo"))).first()

        assertEquals(selectDailyKanji(entries, n5, date), utc.kanji)
        assertEquals(selectDailyKanji(entries, n5, date.plusDays(1)), tokyo.kanji)
        assertNotEquals(utc.kanji, tokyo.kanji)
    }

    private fun entry(literal: String, level: JlptLevel) =
        Kanji(literal, level, 1, emptyList(), emptyList(), emptyList())
}
