package com.kirito.ichiji.domain

import java.util.Locale
import kotlin.random.Random

internal enum class QuizType { KANJI_TO_MEANING, KANJI_TO_READING, MEANING_TO_KANJI, MIXED }

internal data class QuizQuestion(
    val kanji: Kanji,
    val prompt: String,
    val options: List<String>,
    val correct: String
)

internal enum class QuizMode {
    SCHEDULED, PRACTICE;

    fun ratingFor(correct: Boolean): ReviewRating? = when (this) {
        SCHEDULED -> if (correct) ReviewRating.GOOD else ReviewRating.AGAIN
        PRACTICE -> null
    }
}

internal sealed interface QuizAvailability {
    data class Ready(val questions: List<QuizQuestion>) : QuizAvailability
    sealed interface Unavailable : QuizAvailability
    data object LimitReached : Unavailable
    data object NoEligible : Unavailable
    data object NothingDue : Unavailable
}

internal fun prepareQuiz(
    overview: StudyOverview,
    level: JlptLevel,
    type: QuizType,
    mode: QuizMode,
    random: Random = Random.Default
): QuizAvailability {
    val levelCards = overview.catalog.filter { it.level == level }
    val eligible = levelCards.filterNot { card ->
        val state = overview.states[card.literal]
        state?.status == LearningStatus.MASTERED && state.nextReview == null
    }
    fun questions(cards: List<Kanji>) =
        cards.asSequence().mapNotNull { card ->
            if (type == QuizType.MIXED) {
                QuizType.entries.filter { it != QuizType.MIXED }.shuffled(random)
                    .firstNotNullOfOrNull { buildQuizQuestion(card, it, levelCards, random) }
            } else buildQuizQuestion(card, type, levelCards, random)
        }

    val count = if (type == QuizType.MIXED) 5 else 10
    if (mode == QuizMode.PRACTICE) {
        val practice = questions(eligible).take(count).toList()
        return if (practice.isEmpty()) QuizAvailability.NoEligible else QuizAvailability.Ready(practice)
    }

    val reviewSlots = overview.usage.remaining(LearningStatus.REVIEW, overview.limits)
    val newSlots = overview.usage.remaining(LearningStatus.NEW, overview.limits)
    val scheduled = (
        questions(overview.dueCards(eligible)).take(reviewSlots) +
            questions(overview.newCards(eligible)).take(newSlots)
        ).take(count).toList()
    return when {
        scheduled.isNotEmpty() -> QuizAvailability.Ready(scheduled)
        !questions(eligible).any() -> QuizAvailability.NoEligible
        reviewSlots == 0 || newSlots == 0 -> QuizAvailability.LimitReached
        else -> QuizAvailability.NothingDue
    }
}

internal fun buildQuizQuestion(
    kanji: Kanji,
    type: QuizType,
    catalog: List<Kanji>,
    random: Random = Random.Default
): QuizQuestion? {
    val facts = kanji.quizFacts(type)
    val fact = facts.firstOrNull() ?: return null
    val accepted = facts.map(String::quizKey).toSet()
    val peers = catalog.asSequence()
        .filter { it.level == kanji.level && it.literal != kanji.literal }
        .map { it to it.quizFacts(type) }
        .filter { (_, peerFacts) -> peerFacts.isNotEmpty() && peerFacts.none { it.quizKey() in accepted } }
        .map { (peer, peerFacts) -> if (type == QuizType.MEANING_TO_KANJI) peer.literal else peerFacts.first() }
        .distinctBy(String::quizKey)
        .toList()
    if (peers.size < 3) return null

    val inverse = type == QuizType.MEANING_TO_KANJI
    val correct = if (inverse) kanji.literal else fact
    return QuizQuestion(
        kanji = kanji,
        prompt = if (inverse) fact else kanji.literal,
        options = (peers.shuffled(random).take(3) + correct).shuffled(random),
        correct = correct
    )
}

private fun Kanji.quizFacts(type: QuizType): List<String> = when (type) {
    QuizType.MIXED -> emptyList()
    QuizType.KANJI_TO_READING -> onReadings + kunReadings
    QuizType.KANJI_TO_MEANING, QuizType.MEANING_TO_KANJI -> displayMeanings()
}

private fun String.quizKey(): String = trim().lowercase(Locale.ROOT).map { character ->
    // Katakana and hiragana can represent the same reading.
    if (character in 'ァ'..'ヶ') character - 0x60 else character
}.joinToString("")
