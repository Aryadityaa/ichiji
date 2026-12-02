package com.kirito.ichiji.domain

import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZonedDateTime

internal fun nextWidgetRefresh(now: ZonedDateTime): Instant =
    now.toLocalDate().plusDays(1).atStartOfDay(now.zone).toInstant()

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
