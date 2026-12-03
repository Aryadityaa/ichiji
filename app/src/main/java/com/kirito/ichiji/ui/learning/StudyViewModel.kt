package com.kirito.ichiji.ui.learning

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kirito.ichiji.data.LearningStore
import com.kirito.ichiji.data.StudyWrite
import com.kirito.ichiji.data.reminders.DailyWidgetWork
import com.kirito.ichiji.domain.JlptLevel
import com.kirito.ichiji.domain.Kanji
import com.kirito.ichiji.domain.QuizAvailability
import com.kirito.ichiji.domain.QuizMode
import com.kirito.ichiji.domain.QuizQuestion
import com.kirito.ichiji.domain.QuizType
import com.kirito.ichiji.domain.ReviewRating
import com.kirito.ichiji.domain.StudyOverview
import com.kirito.ichiji.domain.StudyStreaks
import com.kirito.ichiji.domain.prepareQuiz
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

internal data class ReviewSession(
    val remaining: List<Kanji>,
    val ratings: List<ReviewRating> = emptyList(),
    val revealed: Boolean = false
) {
    val card get() = remaining.firstOrNull()
}

internal sealed interface QuizState

internal data class QuizUnavailable(
    val type: QuizType,
    val level: JlptLevel,
    val reason: QuizAvailability.Unavailable
) : QuizState

internal data class QuizSession(
    val type: QuizType,
    val mode: QuizMode,
    val remaining: List<QuizQuestion>,
    val correct: Int = 0,
    val answered: Int = 0,
    val selected: String? = null
) : QuizState {
    val question get() = remaining.firstOrNull()

    fun withAnswer(option: String, isCorrect: Boolean) = copy(
        correct = correct + if (isCorrect) 1 else 0,
        answered = answered + 1,
        selected = option
    )
}

internal data class StudyAction(val busy: Boolean = false, val failed: Boolean = false)
internal data class StudyLoad(val overview: StudyOverview? = null, val failed: Boolean = false)
internal data class StreakLoad(val streaks: StudyStreaks? = null, val failed: Boolean = false)

@HiltViewModel
internal class StudyViewModel @Inject constructor(
    private val store: LearningStore,
    private val widgets: DailyWidgetWork
) : ViewModel() {
    val load = store.overview
        .map { StudyLoad(overview = it) }
        .catch { emit(StudyLoad(failed = true)) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000, 0), StudyLoad())
    val streaks = store.streaks
        .map { StreakLoad(streaks = it) }
        .catch { emit(StreakLoad(failed = true)) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000, 0), StreakLoad())
    val activity = store.activity.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
    val chartHistory = store.chartHistory.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyMap())

    fun completeWriting() = perform {
        store.recordWriting()
        StudyWrite.SAVED
    }

    fun reviewKanji(card: Kanji) { _review.value = ReviewSession(listOf(card)) }

    private val _review = MutableStateFlow<ReviewSession?>(null)
    val review = _review.asStateFlow()
    private val _quiz = MutableStateFlow<QuizState?>(null)
    val quiz = _quiz.asStateFlow()
    private val _action = MutableStateFlow(StudyAction())
    val action = _action.asStateFlow()

    fun startReview() {
        val current = load.value.overview ?: return
        _review.value = ReviewSession(current.queue())
    }

    fun reveal(literal: String) {
        val session = _review.value ?: return
        if (session.card?.literal == literal) _review.value = session.copy(revealed = true)
    }

    fun rate(literal: String, rating: ReviewRating) {
        val session = _review.value ?: return
        if (!session.revealed || session.card?.literal != literal) return
        perform {
            val result = store.rate(literal, rating)
            _review.value = ReviewSession(
                session.remaining.drop(1),
                if (result == StudyWrite.SKIPPED) session.ratings else session.ratings + rating
            )
            result
        }
    }

    fun startQuiz(type: QuizType, level: JlptLevel, mode: QuizMode) {
        val snapshot = load.value.overview ?: return
        perform {
            val availability = withContext(Dispatchers.Default) {
                prepareQuiz(snapshot, level, type, mode)
            }
            _quiz.value = when (availability) {
                is QuizAvailability.Ready -> QuizSession(type, mode, availability.questions)
                is QuizAvailability.Unavailable -> QuizUnavailable(type, level, availability)
            }
            StudyWrite.SAVED
        }
    }

    fun answer(literal: String, option: String) {
        val session = _quiz.value as? QuizSession ?: return
        val question = session.question ?: return
        if (question.kanji.literal != literal || session.selected != null || option !in question.options) return
        val correct = option == question.correct
        val rating = session.mode.ratingFor(correct)
        if (rating == null) {
            _quiz.value = session.withAnswer(option, correct)
            return
        }
        perform {
            val result = store.rate(literal, rating)
            _quiz.value = if (result == StudyWrite.SKIPPED) {
                session.copy(remaining = session.remaining.drop(1))
            } else {
                session.withAnswer(option, correct)
            }
            result
        }
    }

    fun nextQuestion(literal: String) {
        val session = _quiz.value as? QuizSession ?: return
        if (session.question?.kanji?.literal == literal && session.selected != null) {
            _quiz.value = session.copy(remaining = session.remaining.drop(1), selected = null)
        }
    }

    fun resetReview() {
        _review.value = null
    }

    fun finishReview() {
        _review.value = _review.value?.copy(remaining = emptyList())
    }

    fun resetQuiz() {
        _quiz.value = null
    }

    fun finishQuiz() {
        val session = _quiz.value as? QuizSession ?: return
        _quiz.value = session.copy(remaining = emptyList())
    }

    fun markKnown(literal: String) = perform { store.markKnown(literal) }

    private fun perform(operation: suspend () -> StudyWrite) {
        if (_action.value.busy) return
        _action.value = StudyAction(busy = true)
        viewModelScope.launch {
            try {
                if (operation() == StudyWrite.MASTERY_CHANGED) refreshWidgets()
                _action.value = StudyAction()
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (failure: Exception) {
                Log.w("StudyViewModel", "Study action failed", failure)
                _action.value = StudyAction(failed = true)
            }
        }
    }

    private suspend fun refreshWidgets() {
        try {
            widgets.enqueueRefresh()
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (failure: Exception) {
            Log.w("StudyViewModel", "Could not queue widget refresh", failure)
        }
    }
}
