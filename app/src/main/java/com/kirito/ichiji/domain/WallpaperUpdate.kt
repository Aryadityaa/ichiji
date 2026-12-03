package com.kirito.ichiji.domain

import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZonedDateTime

internal data class WallpaperSelection(val styleId: String, val kanjiId: String, val date: LocalDate)

internal data class AppliedWallpaper(val selection: WallpaperSelection, val time: Instant?)

internal enum class WallpaperButtonState { APPLY, APPLYING, APPLIED }

internal fun wallpaperButtonState(
    selection: WallpaperSelection?,
    applied: AppliedWallpaper?,
    applying: Boolean
): WallpaperButtonState = when {
    applying -> WallpaperButtonState.APPLYING
    selection != null && selection == applied?.selection -> WallpaperButtonState.APPLIED
    else -> WallpaperButtonState.APPLY
}

internal enum class WallpaperResult {
    APPLIED, ALREADY_APPLIED, UNSUPPORTED, BLOCKED, NO_KANJI, RETRYABLE_FAILURE, FAILED
}

internal fun nextWallpaperRollover(now: ZonedDateTime, changeTime: LocalTime = LocalTime.MIDNIGHT): ZonedDateTime =
    nextDailyKanjiChange(now, changeTime)

internal fun wallpaperApplicationKey(date: LocalDate, literal: String): String = "$date/$literal"

internal fun shouldRetryWallpaper(result: WallpaperResult, runAttemptCount: Int): Boolean =
    result == WallpaperResult.RETRYABLE_FAILURE && runAttemptCount < 2

internal suspend fun runWallpaperUpdate(
    now: ZonedDateTime,
    runAttemptCount: Int,
    apply: suspend (LocalDate) -> WallpaperResult,
    changeTime: LocalTime = LocalTime.MIDNIGHT,
    schedule: suspend (ZonedDateTime) -> Unit
): Boolean {
    val retry = shouldRetryWallpaper(apply(dailyKanjiDate(now, changeTime)), runAttemptCount)
    if (!retry) schedule(nextWallpaperRollover(now, changeTime))
    return retry
}
