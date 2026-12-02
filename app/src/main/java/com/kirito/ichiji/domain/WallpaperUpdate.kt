package com.kirito.ichiji.domain

import java.time.LocalDate
import java.time.ZonedDateTime

internal enum class WallpaperResult {
    APPLIED, ALREADY_APPLIED, UNSUPPORTED, BLOCKED, NO_KANJI, RETRYABLE_FAILURE, FAILED
}

internal fun nextWallpaperRollover(now: ZonedDateTime): ZonedDateTime =
    now.toLocalDate().plusDays(1).atStartOfDay(now.zone)

internal fun wallpaperApplicationKey(date: LocalDate, literal: String): String = "$date/$literal"

internal fun shouldRetryWallpaper(result: WallpaperResult, runAttemptCount: Int): Boolean =
    result == WallpaperResult.RETRYABLE_FAILURE && runAttemptCount < 2

internal suspend fun runWallpaperUpdate(
    now: ZonedDateTime,
    runAttemptCount: Int,
    apply: suspend (LocalDate) -> WallpaperResult,
    schedule: suspend (ZonedDateTime) -> Unit
): Boolean {
    val retry = shouldRetryWallpaper(apply(now.toLocalDate()), runAttemptCount)
    if (!retry) schedule(nextWallpaperRollover(now))
    return retry
}
