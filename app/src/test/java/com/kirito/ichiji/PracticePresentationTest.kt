package com.kirito.ichiji

import com.kirito.ichiji.domain.*
import java.time.LocalDate
import org.junit.Assert.*
import org.junit.Test

class PracticePresentationTest {
    private val today = LocalDate.of(2028, 2, 29)

    @Test fun bucketsWeekMonthAndYearWithMissingAndFutureDays() {
        val counts = mapOf(today to 4, today.minusDays(3) to 1, today.minusMonths(1) to 2,
            today.plusDays(1) to 50)
        assertEquals(listOf(0, 0, 0, 1, 0, 0, 4), chartBuckets(ChartPeriod.WEEK, today, counts))
        assertEquals(29, chartBuckets(ChartPeriod.MONTH, today, counts).size)
        assertEquals(5, chartBuckets(ChartPeriod.MONTH, today, counts).sum())
        assertEquals(listOf(2, 5) + List(10) { 0 }, chartBuckets(ChartPeriod.YEAR, today, counts))
        assertEquals(2, consistentDays(today, listOf(today, today, today.minusDays(6),
            today.minusDays(7), today.plusDays(1))))
    }

    @Test fun profileUsesLowestUnfinishedActiveLevelAndNormalizesName() {
        val progress = listOf(LevelProgress(JlptLevel.N5, 0, 0, 5), LevelProgress(JlptLevel.N4, 3, 1, 2))
        assertEquals(JlptLevel.N4, currentLevel(setOf(JlptLevel.N5, JlptLevel.N4), progress))
        assertNull(currentLevel(setOf(JlptLevel.N5), progress))
        assertEquals("Aki", greetingName("  Aki  "))
        assertNull(greetingName("  "))
        assertEquals(40, profileName("a".repeat(50)).length)
        assertTrue(showOnboarding(false))
        assertFalse(showOnboarding(true))
    }

    @Test fun drawingErasesWholeStrokeAndCanUndoEraseAndClear() {
        val drawing = DrawingState()
        drawing.begin(InkPoint(.1f, .1f))
        drawing.extend(InkPoint(.9f, .9f))
        drawing.begin(InkPoint(.1f, .9f))
        drawing.erase(InkPoint(.5f, .5f))
        assertEquals(listOf(listOf(InkPoint(.1f, .9f))), drawing.strokes)
        drawing.undo()
        assertEquals(2, drawing.strokes.size)
        drawing.clear()
        assertTrue(drawing.strokes.isEmpty())
        drawing.undo()
        assertEquals(2, drawing.strokes.size)
        drawing.undo()
        assertEquals(1, drawing.strokes.size)
    }
}
