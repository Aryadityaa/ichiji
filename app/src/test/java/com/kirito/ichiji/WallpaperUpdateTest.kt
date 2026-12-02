package com.kirito.ichiji

import com.kirito.ichiji.domain.WallpaperResult
import com.kirito.ichiji.domain.nextWallpaperRollover
import com.kirito.ichiji.domain.runWallpaperUpdate
import com.kirito.ichiji.domain.wallpaperApplicationKey
import java.time.Duration
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZonedDateTime
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class WallpaperUpdateTest {
    @Test
    fun rolloverFollowsTheCalendarOnBothDstTransitions() {
        val zone = ZoneId.of("America/New_York")
        val spring = LocalDate.of(2026, 3, 8).atStartOfDay(zone)
        val fall = LocalDate.of(2026, 11, 1).atStartOfDay(zone)
        assertEquals(23L, Duration.between(spring, nextWallpaperRollover(spring)).toHours())
        assertEquals(25L, Duration.between(fall, nextWallpaperRollover(fall)).toHours())
        assertEquals(ZonedDateTime.parse("2026-03-09T00:00-04:00[America/New_York]"), nextWallpaperRollover(spring))
        assertEquals(ZonedDateTime.parse("2026-11-02T00:00-05:00[America/New_York]"), nextWallpaperRollover(fall))
    }

    @Test
    fun delayedRunUsesTheDateAtExecutionAndAlignsToTheNextMidnight() = runBlocking {
        val now = ZonedDateTime.parse("2026-12-04T19:42+05:30[Asia/Kolkata]")
        val dates = mutableListOf<LocalDate>()
        val scheduled = mutableListOf<ZonedDateTime>()
        val retry = runWallpaperUpdate(now, 0, apply = {
            dates.add(it)
            WallpaperResult.APPLIED
        }) { scheduled.add(it) }
        assertFalse(retry)
        assertEquals(listOf(LocalDate.of(2026, 12, 4)), dates)
        assertEquals(listOf(ZonedDateTime.parse("2026-12-05T00:00+05:30[Asia/Kolkata]")), scheduled)
    }

    @Test
    fun failuresBackOffTwiceAndThenScheduleTheNextDay() = runBlocking {
        val first = ZonedDateTime.parse("2026-12-02T23:55+05:30[Asia/Kolkata]")
        val dates = mutableListOf<LocalDate>()
        val scheduled = mutableListOf<ZonedDateTime>()
        val apply: suspend (LocalDate) -> WallpaperResult = {
            dates.add(it)
            WallpaperResult.RETRYABLE_FAILURE
        }

        assertTrue(runWallpaperUpdate(first, 0, apply) { scheduled.add(it) })
        assertTrue(runWallpaperUpdate(first.plusMinutes(15), 1, apply) { scheduled.add(it) })
        assertTrue(scheduled.isEmpty())
        assertFalse(runWallpaperUpdate(first.plusMinutes(45), 2, apply) { scheduled.add(it) })
        assertEquals(listOf(first.toLocalDate(), first.toLocalDate().plusDays(1), first.toLocalDate().plusDays(1)), dates)
        assertEquals(listOf(first.toLocalDate().plusDays(2).atStartOfDay(first.zone)), scheduled)
    }

    @Test
    fun permanentFailuresAndDuplicatesScheduleTheNextDayWithoutRetrying() = runBlocking {
        val now = ZonedDateTime.parse("2026-12-02T13:00Z")
        for (result in WallpaperResult.entries - WallpaperResult.RETRYABLE_FAILURE) {
            val scheduled = mutableListOf<ZonedDateTime>()
            assertFalse(runWallpaperUpdate(now, 0, { result }) { scheduled.add(it) })
            assertEquals(listOf(ZonedDateTime.parse("2026-12-03T00:00Z")), scheduled)
        }
    }

    @Test
    fun applicationKeyDistinguishesBothDaysAndSelections() {
        val date = LocalDate.of(2026, 12, 2)
        assertEquals("2026-12-02/一", wallpaperApplicationKey(date, "一"))
        assertNotEquals(wallpaperApplicationKey(date, "一"), wallpaperApplicationKey(date, "七"))
        assertNotEquals(wallpaperApplicationKey(date, "一"), wallpaperApplicationKey(date.plusDays(1), "一"))
    }
}
