package com.kirito.ichiji

import androidx.lifecycle.viewModelScope
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.kirito.ichiji.data.KanjiDatabase
import com.kirito.ichiji.data.LearningStore
import com.kirito.ichiji.data.LocalCalendar
import com.kirito.ichiji.data.RoomKanjiRepository
import com.kirito.ichiji.data.reminders.DailyWidgetWork
import com.kirito.ichiji.domain.ActiveLevelSettings
import com.kirito.ichiji.domain.JlptLevel
import com.kirito.ichiji.domain.QuizMode
import com.kirito.ichiji.domain.QuizType
import com.kirito.ichiji.domain.ReviewRating
import com.kirito.ichiji.domain.StudyStreaks
import com.kirito.ichiji.ui.learning.QuizSession
import com.kirito.ichiji.ui.learning.StudyViewModel
import java.util.UUID
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class StudyStreakIntegrationTest {
    @Test
    fun onlyGradedStudyContributesToTheStreak() = runBlocking {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val name = "streak-test-${UUID.randomUUID()}.db"
        val database = KanjiDatabase.open(context, name)
        val level = JlptLevel.N5
        val settings = object : ActiveLevelSettings {
            override val activeLevels = flowOf(setOf(level))
            override suspend fun toggle(level: JlptLevel) = Unit
        }
        val store = LearningStore(
            database, RoomKanjiRepository(database.kanjiDao()), settings, LocalCalendar(context), context
        )
        val model = StudyViewModel(store, DailyWidgetWork(context))
        val observer = model.viewModelScope.launch { model.load.collect {} }
        try {
            withTimeout(30_000) {
                model.load.first { it.overview != null }
                database.learningDao().markKnown("一")
                assertEquals(StudyStreaks(0, 0), store.streaks.first())

                answerQuiz(model, level, QuizMode.PRACTICE)
                assertEquals(emptyList<Long>(), database.learningDao().observeStudyDays().first())
                assertEquals(StudyStreaks(0, 0), store.streaks.first())

                val graded = answerQuiz(model, level, QuizMode.SCHEDULED)
                assertEquals(StudyStreaks(1, 1), store.streaks.first())
                val differentLiteral = if (graded == "二") "三" else "二"
                store.rate(differentLiteral, ReviewRating.GOOD)
                assertEquals(1, database.learningDao().observeStudyDays().first().size)
                assertEquals(StudyStreaks(1, 1), store.streaks.first())
            }
        } finally {
            observer.cancel()
            model.viewModelScope.cancel()
            database.close()
            context.deleteDatabase(name)
        }
    }

    private suspend fun answerQuiz(model: StudyViewModel, level: JlptLevel, mode: QuizMode): String {
        withContext(Dispatchers.Main) {
            model.resetQuiz()
            model.startQuiz(QuizType.KANJI_TO_MEANING, level, mode)
        }
        model.action.first { !it.busy }
        val question = requireNotNull((model.quiz.value as QuizSession).question)
        withContext(Dispatchers.Main) { model.answer(question.kanji.literal, question.correct) }
        model.action.first { !it.busy }
        assertEquals(question.correct, (model.quiz.value as QuizSession).selected)
        return question.kanji.literal
    }
}
