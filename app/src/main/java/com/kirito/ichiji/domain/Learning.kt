package com.kirito.ichiji.domain

import java.time.Clock
import java.time.LocalDate
import kotlin.math.roundToInt

internal enum class LearningStatus { NEW, LEARNING, REVIEW, MASTERED }

internal enum class ReviewRating { AGAIN, HARD, GOOD, EASY }

internal data class LearningState(
    val status: LearningStatus = LearningStatus.NEW,
    val ease: Double = 2.5,
    val interval: Int = 0,
    val nextReview: LocalDate? = null,
    val reviewCount: Int = 0
) {
    fun isDue(date: LocalDate): Boolean = nextReview?.let { it <= date } ?: false
}

internal object SrsScheduler {
    fun schedule(state: LearningState, rating: ReviewRating, clock: Clock): LearningState {
        val old = state.interval
        val interval = when (rating) {
            ReviewRating.AGAIN -> 1
            ReviewRating.HARD -> maxOf(1, old + 1, (old * 1.2).roundToInt())
            ReviewRating.GOOD -> when (old) {
                0 -> 1
                1 -> 6
                else -> maxOf(old + 1, (old * state.ease).roundToInt())
            }
            ReviewRating.EASY -> maxOf(4, old + 1, (old * state.ease * 1.3).roundToInt())
        }.coerceAtMost(36_500)
        val easeChange = when (rating) {
            ReviewRating.AGAIN -> -0.2
            ReviewRating.HARD -> -0.15
            ReviewRating.GOOD -> 0.0
            ReviewRating.EASY -> 0.15
        }
        return LearningState(
            status = when {
                rating == ReviewRating.AGAIN || interval == 1 -> LearningStatus.LEARNING
                interval >= 21 -> LearningStatus.MASTERED
                else -> LearningStatus.REVIEW
            },
            ease = (state.ease + easeChange).coerceIn(1.3, 3.5),
            interval = interval,
            nextReview = LocalDate.now(clock).plusDays(interval.toLong()),
            reviewCount = state.reviewCount.coerceAtMost(Int.MAX_VALUE - 1) + 1
        )
    }
}

internal data class StudyLimits(val newCards: Int = 10, val reviews: Int = 50)

internal data class StudyUsage(val newCards: Int = 0, val reviews: Int = 0) {
    fun remaining(status: LearningStatus, limits: StudyLimits): Int =
        (if (status == LearningStatus.NEW) limits.newCards - newCards else limits.reviews - reviews)
            .coerceAtLeast(0)

    fun after(status: LearningStatus): StudyUsage =
        if (status == LearningStatus.NEW) copy(newCards = newCards + 1) else copy(reviews = reviews + 1)
}

internal data class LevelProgress(
    val level: JlptLevel,
    val newCards: Int,
    val learning: Int,
    val mastered: Int
) {
    val fraction: Float get() = mastered.toFloat() / (newCards + learning + mastered).coerceAtLeast(1)
}

internal data class StudyOverview(
    val catalog: List<Kanji>,
    val states: Map<String, LearningState>,
    val activeLevels: Set<JlptLevel>,
    val date: LocalDate,
    val usage: StudyUsage,
    val limits: StudyLimits
) {
    private val activeCards get() = catalog.filter { it.level in activeLevels }

    fun dueCards(cards: List<Kanji>): List<Kanji> = cards
        .filter { states[it.literal]?.isDue(date) == true }
        .sortedWith(compareBy<Kanji> { states[it.literal]?.nextReview }.thenBy { it.literal })

    fun newCards(cards: List<Kanji>): List<Kanji> = cards
        .filter { (states[it.literal]?.status ?: LearningStatus.NEW) == LearningStatus.NEW }
        .sortedWith(compareByDescending<Kanji> { it.level.number }.thenBy { it.strokeCount }.thenBy { it.literal })

    val dueToday: Int get() = dueCards(activeCards).size

    fun queue(): List<Kanji> {
        val cards = activeCards
        return dueCards(cards).take(usage.remaining(LearningStatus.REVIEW, limits)) +
            newCards(cards).take(usage.remaining(LearningStatus.NEW, limits))
    }

    fun progress(): List<LevelProgress> = JlptLevel.entries.map { level ->
        val cards = catalog.filter { it.level == level }
        val counts = cards.groupingBy { states[it.literal]?.status ?: LearningStatus.NEW }.eachCount()
        LevelProgress(
            level,
            counts.getOrDefault(LearningStatus.NEW, 0),
            counts.getOrDefault(LearningStatus.LEARNING, 0) + counts.getOrDefault(LearningStatus.REVIEW, 0),
            counts.getOrDefault(LearningStatus.MASTERED, 0)
        )
    }
}
