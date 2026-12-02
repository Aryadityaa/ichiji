package com.kirito.ichiji

import com.kirito.ichiji.domain.JlptLevel
import com.kirito.ichiji.domain.Kanji
import com.kirito.ichiji.domain.LearningState
import com.kirito.ichiji.domain.LearningStatus
import com.kirito.ichiji.domain.QuizType
import com.kirito.ichiji.domain.ReviewRating
import com.kirito.ichiji.domain.SrsScheduler
import com.kirito.ichiji.domain.StudyLimits
import com.kirito.ichiji.domain.StudyOverview
import com.kirito.ichiji.domain.StudyUsage
import com.kirito.ichiji.domain.buildQuizQuestion
import java.time.Clock
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZoneOffset
import kotlin.random.Random
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class LearningTest {
    private val clock = Clock.fixed(Instant.parse("2026-12-02T20:00:00Z"), ZoneOffset.UTC)
    private val today = LocalDate.now(clock)

    @Test
    fun schedulerCapsIntervalEaseAndReviewCount() {
        val state = LearningState(LearningStatus.MASTERED, 3.49, 36_500, today, Int.MAX_VALUE - 1)
        val next = SrsScheduler.schedule(state, ReviewRating.EASY, clock)
        assertEquals(36_500, next.interval)
        assertEquals(3.5, next.ease, 0.0001)
        assertEquals(Int.MAX_VALUE, next.reviewCount)
        assertEquals(Int.MAX_VALUE, SrsScheduler.schedule(next, ReviewRating.AGAIN, clock).reviewCount)
    }

    @Test
    fun firstRatingDeterminesIntervalAndEase() {
        val states = ReviewRating.entries.map { SrsScheduler.schedule(LearningState(), it, clock) }
        assertEquals(listOf(1, 1, 1, 4), states.map { it.interval })
        assertEquals(listOf(today.plusDays(1), today.plusDays(1), today.plusDays(1), today.plusDays(4)),
            states.map { it.nextReview })
        assertEquals(listOf(2.3, 2.35, 2.5, 2.65), states.map { it.ease })
        assertTrue(states.all { it.reviewCount == 1 })
    }

    @Test
    fun goodGrowsIntervalsAndGraduatesToMastered() {
        val states = (1..4).runningFold(LearningState()) { state, _ ->
            val dueClock = state.nextReview?.let { Clock.fixed(it.atStartOfDay(ZoneOffset.UTC).toInstant(), ZoneOffset.UTC) }
            SrsScheduler.schedule(state, ReviewRating.GOOD, dueClock ?: clock)
        }.drop(1)
        assertEquals(listOf(1, 6, 15, 38), states.map { it.interval })
        assertEquals(listOf(LearningStatus.LEARNING, LearningStatus.REVIEW, LearningStatus.REVIEW, LearningStatus.MASTERED),
            states.map { it.status })
        assertEquals(4, states.last().reviewCount)
    }

    @Test
    fun againLapsesMasteredCardAndClampsEase() {
        val mastered = LearningState(LearningStatus.MASTERED, 1.35, 90, today, 20)
        val lapsed = SrsScheduler.schedule(mastered, ReviewRating.AGAIN, clock)
        assertEquals(LearningState(LearningStatus.LEARNING, 1.3, 1, today.plusDays(1), 21), lapsed)
        assertFalse(lapsed.isDue(today))
        assertTrue(lapsed.isDue(today.plusDays(1)))
        assertTrue(lapsed.isDue(today.plusDays(2)))
    }

    @Test
    fun scheduleUsesLocalDateAcrossMidnightIncludingDst() {
        val zone = ZoneId.of("America/New_York")
        val before = Clock.fixed(Instant.parse("2026-03-08T04:59:00Z"), zone)
        val after = Clock.fixed(Instant.parse("2026-03-08T05:00:00Z"), zone)
        val card = LearningState()
        assertEquals(LocalDate.of(2026, 3, 8), SrsScheduler.schedule(card, ReviewRating.GOOD, before).nextReview)
        assertEquals(LocalDate.of(2026, 3, 9), SrsScheduler.schedule(card, ReviewRating.GOOD, after).nextReview)
    }

    @Test
    fun queueUsesDueFirstAndCapsIndependentlyAndProgressIncludesInactiveLevels() {
        val one = kanji("一", "one", "イチ")
        val two = kanji("二", "two", "ニ")
        val three = kanji("三", "three", "サン")
        val four = kanji("四", "four", "シ")
        val five = kanji("五", "five", "ゴ")
        val six = kanji("六", "six", "ロク")
        val strength = kanji("力", "strength", "リョク", JlptLevel.N4)
        val cards = listOf(one, two, three, four, five, six, strength)
        val states = mapOf(
            two.literal to LearningState(LearningStatus.REVIEW, nextReview = today),
            three.literal to LearningState(LearningStatus.LEARNING, nextReview = today.minusDays(1)),
            four.literal to LearningState(LearningStatus.MASTERED),
            five.literal to LearningState(LearningStatus.MASTERED, nextReview = today.plusDays(1)),
            strength.literal to LearningState(LearningStatus.REVIEW, nextReview = today)
        )
        val study = StudyOverview(cards, states, setOf(JlptLevel.N5), today, StudyUsage(9, 49), StudyLimits())
        assertEquals(2, study.dueToday)
        assertEquals(listOf(three, one), study.queue())
        assertTrue(study.copy(usage = StudyUsage(10, 50)).queue().isEmpty())
        assertEquals(listOf(three, two, five), study.copy(date = today.plusDays(1), usage = StudyUsage()).queue().take(3))
        val progress = study.progress()
        assertEquals(JlptLevel.entries, progress.map { it.level })
        assertEquals(listOf(2, 2, 2), with(progress.first()) { listOf(newCards, learning, mastered) })
        assertEquals(1, progress[1].learning)
    }

    @Test
    fun quizUsesDistinctSameLevelChoicesAndRejectsAlternateCorrectAnswers() {
        val target = kanji("日", "day", "ニチ").copy(meanings = listOf("day", "sun"))
        val similar = kanji("陽", "sun", "にち")
        val outOfLevel = kanji("夕", "evening", "セキ", JlptLevel.N4)
        val peers = listOf(kanji("月", "moon", "ゲツ"), kanji("木", "tree", "モク"), kanji("水", "water", "スイ"))
        val catalog = listOf(target, similar, outOfLevel) + peers
        val expected = listOf(
            "day" to setOf("moon", "tree", "water"),
            "ニチ" to setOf("ゲツ", "モク", "スイ"),
            "日" to setOf("月", "木", "水")
        )
        QuizType.entries.zip(expected).forEach { (type, answers) ->
            val question = requireNotNull(buildQuizQuestion(target, type, catalog, Random(4)))
            assertEquals(answers.first, question.correct)
            assertEquals(answers.second + answers.first, question.options.toSet())
            assertEquals(4, question.options.size)
            assertEquals(if (type == QuizType.MEANING_TO_KANJI) "day" else "日", question.prompt)
            assertNull(buildQuizQuestion(target, type, catalog - peers.first(), Random(4)))
        }
    }

    private fun kanji(literal: String, meaning: String, reading: String, level: JlptLevel = JlptLevel.N5) =
        Kanji(literal, level, 1, listOf(meaning), listOf(reading), emptyList())
}
