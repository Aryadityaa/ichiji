package com.kirito.ichiji

import com.kirito.ichiji.domain.JlptLevel
import com.kirito.ichiji.domain.Kanji
import com.kirito.ichiji.domain.LearningState
import com.kirito.ichiji.domain.LearningStatus
import com.kirito.ichiji.domain.QuizAvailability
import com.kirito.ichiji.domain.QuizMode
import com.kirito.ichiji.domain.QuizType
import com.kirito.ichiji.domain.ReviewRating
import com.kirito.ichiji.domain.StudyLimits
import com.kirito.ichiji.domain.StudyOverview
import com.kirito.ichiji.domain.StudyUsage
import com.kirito.ichiji.domain.prepareQuiz
import java.time.LocalDate
import kotlin.random.Random
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class QuizAvailabilityTest {
    // A subset of the bundled entries with their first meanings and on readings.
    private val catalog = listOf(
        card(JlptLevel.N5, "一", 1, "one", "イチ"),
        card(JlptLevel.N5, "七", 2, "seven", "シチ"),
        card(JlptLevel.N5, "九", 2, "nine", "キュウ"),
        card(JlptLevel.N5, "二", 2, "two", "ニ"),
        card(JlptLevel.N4, "力", 2, "power", "リョク"),
        card(JlptLevel.N4, "口", 3, "mouth", "コウ"),
        card(JlptLevel.N4, "夕", 3, "evening", "セキ"),
        card(JlptLevel.N4, "元", 4, "beginning", "ゲン"),
        card(JlptLevel.N3, "与", 3, "bestow", "ヨ"),
        card(JlptLevel.N3, "亡", 3, "deceased", "ボウ"),
        card(JlptLevel.N3, "才", 3, "genius", "サイ"),
        card(JlptLevel.N3, "互", 4, "mutually", "ゴ"),
        card(JlptLevel.N2, "了", 2, "complete", "リョウ"),
        card(JlptLevel.N2, "丸", 3, "round", "ガン"),
        card(JlptLevel.N2, "久", 3, "long time", "キュウ"),
        card(JlptLevel.N2, "干", 3, "dry", "カン"),
        card(JlptLevel.N1, "乙", 1, "the latter", "オツ"),
        card(JlptLevel.N1, "丁", 2, "street", "チョウ"),
        card(JlptLevel.N1, "乃", 2, "from", "ナイ"),
        card(JlptLevel.N1, "刀", 2, "sword", "トウ")
    )
    private val fresh = StudyOverview(
        catalog, emptyMap(), setOf(JlptLevel.N5), LocalDate.of(2026, 12, 2), StudyUsage(), StudyLimits()
    )

    @Test
    fun freshInstallOffersEveryLevelAndTypeWithOnlyN5Active() {
        for (level in JlptLevel.entries) {
            val peers = catalog.filter { it.level == level }
            for (type in QuizType.entries.filter { it != QuizType.MIXED }) {
                val quiz = ready(prepareQuiz(fresh, level, type, QuizMode.SCHEDULED, Random(0)))
                val labels = peers.map { card ->
                    when (type) {
                        QuizType.KANJI_TO_MEANING -> card.meanings.first()
                        QuizType.KANJI_TO_READING -> card.onReadings.first()
                        QuizType.MEANING_TO_KANJI -> card.literal
                        QuizType.MIXED -> error("Mixed options have different label sets")
                    }
                }.toSet()
                for (question in quiz.questions) {
                    assertEquals(level, question.kanji.level)
                    assertEquals(labels, question.options.toSet())
                }
            }
        }
    }

    @Test
    fun aCardWithoutEnoughDistractorsDoesNotUseTheLastNewCardSlot() {
        val mouth = catalog.single { it.literal == "口" }.copy(onReadings = listOf("コウ", "ク"))
        val research = card(JlptLevel.N4, "究", 7, "research", "キュウ").copy(onReadings = listOf("キュウ", "ク"))
        val peers = catalog.filter { it.literal in setOf("夕", "元") } + listOf(mouth, research)
        val overview = fresh.copy(
            catalog = peers,
            activeLevels = setOf(JlptLevel.N4),
            usage = StudyUsage(newCards = 9)
        )
        val questions = ready(prepareQuiz(overview, JlptLevel.N4, QuizType.KANJI_TO_READING, QuizMode.SCHEDULED))
        assertEquals("夕", questions.questions.single().kanji.literal)
    }

    @Test
    fun sharedLimitsBlockTheirOwnCategoryAndResetWithNextDaysUsage() {
        val due = LearningState(LearningStatus.REVIEW, nextReview = fresh.date)
        val overview = fresh.copy(states = mapOf("夕" to due))
        val newCap = overview.copy(usage = StudyUsage(newCards = 10))
        assertEquals("夕", ready(quiz(newCap)).questions.single().kanji.literal)

        val reviewCap = overview.copy(usage = StudyUsage(reviews = 50))
        assertEquals(setOf("力", "口", "元"), ready(quiz(reviewCap)).questions.map { it.kanji.literal }.toSet())

        val bothCaps = overview.copy(usage = StudyUsage(newCards = 10, reviews = 50))
        assertEquals(QuizAvailability.LimitReached, quiz(bothCaps))
        assertEquals(QuizAvailability.LimitReached, quiz(fresh.copy(usage = StudyUsage(newCards = 10))))
        assertEquals(4, ready(quiz(bothCaps.copy(date = fresh.date.plusDays(1), usage = StudyUsage()))).questions.size)
    }

    @Test
    fun practiceBypassesLimitsExcludesRetiredKanjiAndProducesNoRatings() {
        val states = mapOf(
            "力" to LearningState(LearningStatus.MASTERED),
            "夕" to LearningState(LearningStatus.REVIEW, nextReview = fresh.date.plusDays(1))
        )
        val capped = fresh.copy(states = states, usage = StudyUsage(10, 50))
        assertEquals(QuizAvailability.LimitReached, quiz(capped))
        val practice = ready(quiz(capped, QuizMode.PRACTICE))
        assertEquals(setOf("口", "夕", "元"), practice.questions.map { it.kanji.literal }.toSet())
        assertNull(QuizMode.PRACTICE.ratingFor(true))
        assertNull(QuizMode.PRACTICE.ratingFor(false))
        assertEquals(ReviewRating.GOOD, QuizMode.SCHEDULED.ratingFor(true))
        assertEquals(ReviewRating.AGAIN, QuizMode.SCHEDULED.ratingFor(false))
    }

    @Test
    fun retiredLevelAndTemporarilyEmptyQueueHaveSeparateReasons() {
        val peers = catalog.filter { it.level == JlptLevel.N4 }
        val retired = fresh.copy(
            states = peers.associate { it.literal to LearningState(LearningStatus.MASTERED) },
            usage = StudyUsage(10, 50)
        )
        assertEquals(QuizAvailability.NoEligible, quiz(retired))
        assertEquals(QuizAvailability.NoEligible, quiz(retired, QuizMode.PRACTICE))
        assertEquals(QuizAvailability.NoEligible, quiz(fresh.copy(catalog = emptyList())))

        val future = LearningState(LearningStatus.REVIEW, nextReview = fresh.date.plusDays(1))
        assertEquals(QuizAvailability.NothingDue, quiz(fresh.copy(states = peers.associate { it.literal to future })))
    }

    private fun quiz(overview: StudyOverview, mode: QuizMode = QuizMode.SCHEDULED): QuizAvailability =
        prepareQuiz(overview, JlptLevel.N4, QuizType.KANJI_TO_MEANING, mode, Random(0))

    private fun ready(availability: QuizAvailability): QuizAvailability.Ready {
        assertTrue("Expected questions but got $availability", availability is QuizAvailability.Ready)
        val ready = availability as QuizAvailability.Ready
        assertTrue(ready.questions.isNotEmpty())
        return ready
    }

    private fun card(level: JlptLevel, literal: String, strokes: Int, meaning: String, reading: String) =
        Kanji(literal, level, strokes, listOf(meaning), listOf(reading), emptyList())
}
