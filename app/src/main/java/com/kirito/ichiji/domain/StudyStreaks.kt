package com.kirito.ichiji.domain

import java.time.LocalDate

internal data class StudyStreaks(val current: Int, val longest: Int)

internal fun studyStreaks(studyDays: Iterable<Long>, today: LocalDate): StudyStreaks {
    val todayDay = today.toEpochDay()
    val days = studyDays.filter { it <= todayDay }.toSortedSet()
    var previous: Long? = null
    var run = 0
    var longest = 0
    for (day in days) {
        run = if (previous == day - 1) run + 1 else 1
        longest = maxOf(longest, run)
        previous = day
    }
    val current = if (previous == todayDay || previous == todayDay - 1) run else 0
    return StudyStreaks(current, longest)
}
