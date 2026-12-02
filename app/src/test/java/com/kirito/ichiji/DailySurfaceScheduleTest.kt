package com.kirito.ichiji

import com.kirito.ichiji.domain.dailyKanjiDate
import com.kirito.ichiji.domain.isDailyNotificationDue
import com.kirito.ichiji.domain.nextWallpaperRollover
import com.kirito.ichiji.domain.nextNotificationTime
import com.kirito.ichiji.domain.nextWidgetRefresh
import java.time.Duration
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZonedDateTime
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DailySurfaceScheduleTest {
    private val zone = ZoneId.of("America/New_York")
    private val reminder = LocalTime.of(8, 0)

    @Test
    fun widgetRolloverTracksLocalMidnightAcrossShortAndLongDays() {
        val spring = dateTime(3, 8, 0)
        val autumn = dateTime(11, 1, 0)
        assertEquals(Duration.ofHours(23), Duration.between(spring.toInstant(), nextWidgetRefresh(spring)))
        assertEquals(Duration.ofHours(25), Duration.between(autumn.toInstant(), nextWidgetRefresh(autumn)))
        val lateRun = spring.plusHours(7)
        assertEquals(nextWidgetRefresh(spring), nextWidgetRefresh(lateRun))
    }

    @Test
    fun widgetRolloverUsesTheNewLocalDateAndZoneAfterTravel() {
        val beforeTravel = dateTime(12, 2, 16)
        val afterTravel = beforeTravel.withZoneSameInstant(ZoneId.of("Asia/Kolkata"))
        assertEquals(afterTravel.toLocalDate().plusDays(1).atStartOfDay(afterTravel.zone).toInstant(),
            nextWidgetRefresh(afterTravel))
    }

    @Test
    fun enablingNotificationChoosesTheNextFutureSlot() {
        val early = dateTime(12, 2, 7)
        val boundary = early.plusHours(1)
        assertEquals(boundary.toInstant(), nextNotificationTime(early, reminder))
        assertEquals(boundary.plusDays(1).toInstant(), nextNotificationTime(boundary, reminder))
        assertEquals(boundary.plusDays(1).toInstant(), nextNotificationTime(boundary.plusMinutes(20), reminder))
    }

    @Test
    fun nonexistentTimeMovesForwardAndRepeatedTimeUsesTheFirstOccurrence() {
        val spring = dateTime(3, 8, 1)
        val autumn = dateTime(11, 1, 0)
        assertEquals(LocalTime.of(3, 30), nextNotificationTime(spring, LocalTime.of(2, 30)).atZone(zone).toLocalTime())
        assertEquals(autumn.plusMinutes(90).toInstant(), nextNotificationTime(autumn, LocalTime.of(1, 30)))
        assertEquals(autumn.plusDays(1).plusMinutes(90).toInstant(),
            nextNotificationTime(autumn.plusMinutes(150), LocalTime.of(1, 30)))
    }

    @Test
    fun delayedNotificationUsesCurrentDayAndDeliversAtMostOnceThatDay() {
        val enabledAt = dateTime(12, 2, 7)
        val first = nextNotificationTime(enabledAt, reminder)
        val afterMidnight = dateTime(12, 3, 0)
        val lateToday = enabledAt.plusHours(4)
        assertFalse(isDailyNotificationDue(enabledAt, reminder, first, null))
        assertTrue(isDailyNotificationDue(lateToday, reminder, first, null))
        assertFalse(isDailyNotificationDue(lateToday, reminder, first, lateToday.toLocalDate()))
        assertFalse(isDailyNotificationDue(afterMidnight, reminder, first, null))
        assertTrue(isDailyNotificationDue(afterMidnight.plusHours(9), reminder, first, lateToday.toLocalDate()))
    }

    @Test
    fun staleWorkCannotDeliverBeforeTheNewlyConfiguredSlot() {
        val changedAt = dateTime(12, 2, 13)
        val first = nextNotificationTime(changedAt, reminder)
        assertFalse(isDailyNotificationDue(changedAt.plusMinutes(15), reminder, first, null))
        assertTrue(isDailyNotificationDue(first.atZone(zone), reminder, first, null))
    }

    @Test
    fun customRolloverUsesYesterdayUntilTheConfiguredMinute() {
        val before = dateTime(12, 2, 7).plusMinutes(59)
        val at = before.plusMinutes(1)
        assertEquals(before.toLocalDate().minusDays(1), dailyKanjiDate(before, reminder))
        assertEquals(at.toLocalDate(), dailyKanjiDate(at, reminder))
        assertEquals(at.toInstant(), nextWidgetRefresh(before, reminder))
        assertEquals(at, nextWallpaperRollover(before, reminder))
        assertEquals(at.plusDays(1), nextWallpaperRollover(at, reminder))
    }

    @Test
    fun configuredChangeUsesOneConsistentBoundaryThroughDaylightSavingChanges() {
        val beforeGap = dateTime(3, 8, 1)
        val gapTime = LocalTime.of(2, 30)
        val shifted = nextWallpaperRollover(beforeGap, gapTime)
        assertEquals(LocalTime.of(3, 30), shifted.toLocalTime())
        assertEquals(shifted.toLocalDate().minusDays(1), dailyKanjiDate(shifted.minusMinutes(1), gapTime))
        assertEquals(shifted.toLocalDate(), dailyKanjiDate(shifted, gapTime))

        val overlapTime = LocalTime.of(1, 30)
        val first = nextWallpaperRollover(dateTime(11, 1, 0), overlapTime)
        val duringOverlap = first.plusMinutes(40)
        assertEquals(LocalTime.of(1, 10), duringOverlap.toLocalTime())
        assertEquals(first.toLocalDate(), dailyKanjiDate(duringOverlap, overlapTime))
        assertEquals(first.plusDays(1).toInstant(), nextWidgetRefresh(duringOverlap, overlapTime))
    }

    private fun dateTime(month: Int, day: Int, hour: Int) =
        ZonedDateTime.of(2026, month, day, hour, 0, 0, 0, zone)
}
