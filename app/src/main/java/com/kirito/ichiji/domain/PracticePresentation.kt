package com.kirito.ichiji.domain

import java.time.LocalDate
import java.time.YearMonth

internal enum class ChartPeriod { WEEK, MONTH, YEAR }

internal fun chartBuckets(period: ChartPeriod, today: LocalDate, counts: Map<LocalDate, Int>): List<Int> =
    when (period) {
        ChartPeriod.WEEK -> List(7) { counts[today.minusDays(6L - it)] ?: 0 }
        ChartPeriod.MONTH -> List(today.lengthOfMonth()) { index ->
            val date = today.withDayOfMonth(index + 1)
            if (date > today) 0 else counts[date] ?: 0
        }
        ChartPeriod.YEAR -> List(12) { index ->
            val month = YearMonth.of(today.year, index + 1)
            counts.entries.filter { it.key <= today && YearMonth.from(it.key) == month }.sumOf { it.value }
        }
    }

internal fun consistentDays(today: LocalDate, dates: Collection<LocalDate>): Int =
    dates.toSet().count { it in today.minusDays(6)..today }

internal fun currentLevel(active: Set<JlptLevel>, progress: List<LevelProgress>): JlptLevel? =
    JlptLevel.entries.firstOrNull { level ->
        level in active && progress.any { it.level == level && it.fraction < 1f }
    }

internal fun profileName(input: String) = input.trim().take(40).trimEnd()
internal fun greetingName(input: String) = profileName(input).takeIf(String::isNotEmpty)
internal fun showOnboarding(seen: Boolean) = !seen

internal data class InkPoint(val x: Float, val y: Float)

internal class DrawingState {
    private val marks = mutableListOf<MutableList<InkPoint>>()
    private val undo = mutableListOf<List<List<InkPoint>>>()
    val strokes: List<List<InkPoint>> get() = marks

    fun begin(point: InkPoint) {
        checkpoint()
        marks.add(mutableListOf(point))
    }

    fun extend(point: InkPoint) { marks.lastOrNull()?.add(point) }

    fun erase(point: InkPoint, radius: Float = .055f) {
        val index = marks.indexOfLast { stroke ->
            stroke.any { distance(point, it, it) <= radius } ||
                stroke.zipWithNext().any { (start, end) -> distance(point, start, end) <= radius }
        }
        if (index >= 0) {
            checkpoint()
            marks.removeAt(index)
        }
    }

    fun undo() {
        val previous = undo.removeLastOrNull() ?: return
        marks.clear()
        marks.addAll(previous.map { it.toMutableList() })
    }

    fun clear() {
        if (marks.isEmpty()) return
        checkpoint()
        marks.clear()
    }

    private fun checkpoint() {
        if (undo.size == 32) undo.removeAt(0)
        undo.add(marks.map { it.toList() })
    }

    private fun distance(point: InkPoint, start: InkPoint, end: InkPoint): Float {
        val dx = end.x - start.x
        val dy = end.y - start.y
        val length = dx * dx + dy * dy
        val fraction = if (length == 0f) 0f else
            (((point.x - start.x) * dx + (point.y - start.y) * dy) / length).coerceIn(0f, 1f)
        return kotlin.math.hypot(point.x - start.x - dx * fraction, point.y - start.y - dy * fraction)
    }
}
