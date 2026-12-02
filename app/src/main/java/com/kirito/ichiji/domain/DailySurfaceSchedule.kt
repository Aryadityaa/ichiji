package com.kirito.ichiji.domain

import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZonedDateTime

internal fun dailyKanjiDate(now: ZonedDateTime, changeTime: LocalTime): LocalDate {
    val date = now.toLocalDate()
    val todayChange = date.atTime(changeTime).atZone(now.zone)
    return if (now.isBefore(todayChange)) date.minusDays(1) else date
}

internal fun nextDailyKanjiChange(now: ZonedDateTime, changeTime: LocalTime): ZonedDateTime {
    val todayChange = now.toLocalDate().atTime(changeTime).atZone(now.zone)
    return if (now.isBefore(todayChange)) todayChange
    else now.toLocalDate().plusDays(1).atTime(changeTime).atZone(now.zone)
}

internal fun nextWidgetRefresh(now: ZonedDateTime, changeTime: LocalTime = LocalTime.MIDNIGHT): Instant =
    nextDailyKanjiChange(now, changeTime).toInstant()

internal fun nextNotificationTime(now: ZonedDateTime, time: LocalTime): Instant {
    val today = now.toLocalDate().atTime(time).atZone(now.zone)
    return if (today.isAfter(now)) today.toInstant()
    else now.toLocalDate().plusDays(1).atTime(time).atZone(now.zone).toInstant()
}

internal fun isDailyNotificationDue(
    now: ZonedDateTime,
    time: LocalTime,
    firstEligible: Instant,
    lastDelivered: LocalDate?
): Boolean {
    val date = now.toLocalDate()
    val today = date.atTime(time).atZone(now.zone).toInstant()
    return date != lastDelivered && now.toInstant() >= today && now.toInstant() >= firstEligible
}
