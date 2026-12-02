package com.kirito.ichiji

import com.kirito.ichiji.domain.StudyStreaks
import com.kirito.ichiji.domain.studyStreaks
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import org.junit.Assert.assertEquals
import org.junit.Test

class StudyStreaksTest {
    private val today = LocalDate.of(2026, 12, 2)
    private val day = today.toEpochDay()

    @Test
    fun consecutiveDaysCountOnceAndCanSpanMonths() {
        assertEquals(StudyStreaks(3, 3), studyStreaks(listOf(day, day - 2, day, day - 1), today))
    }

    @Test
    fun gapsBreakRunsAndPreserveTheLongestRun() {
        val history = listOf(day - 6, day - 5, day - 4, day - 2, day - 1)
        assertEquals(StudyStreaks(2, 3), studyStreaks(history, today))
        assertEquals(StudyStreaks(0, 3), studyStreaks(history, today.plusDays(1)))
    }

    @Test
    fun localMidnightKeepsYesterdaysRunUntilAFullDayIsMissed() {
        val zone = ZoneId.of("Asia/Kolkata")
        val beforeMidnight = Instant.parse("2026-12-02T18:29:59Z").atZone(zone).toLocalDate()
        val afterMidnight = Instant.parse("2026-12-02T18:30:00Z").atZone(zone).toLocalDate()
        val afterMissedDay = Instant.parse("2026-12-03T18:30:00Z").atZone(zone).toLocalDate()
        val history = listOf(day - 1, day)
        assertEquals(StudyStreaks(2, 2), studyStreaks(history, beforeMidnight))
        assertEquals(StudyStreaks(2, 2), studyStreaks(history, afterMidnight))
        assertEquals(StudyStreaks(3, 3), studyStreaks(history + (day + 1), afterMidnight))
        assertEquals(StudyStreaks(0, 2), studyStreaks(history, afterMissedDay))
    }

    @Test
    fun emptyAndFutureDatesDoNotCount() {
        assertEquals(StudyStreaks(0, 0), studyStreaks(emptyList(), today))
        assertEquals(StudyStreaks(0, 0), studyStreaks(listOf(day + 1), today))
    }
}
