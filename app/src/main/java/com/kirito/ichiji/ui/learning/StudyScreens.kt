package com.kirito.ichiji.ui.learning

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kirito.ichiji.R
import com.kirito.ichiji.domain.JlptLevel
import com.kirito.ichiji.domain.LearningStatus
import com.kirito.ichiji.domain.QuizAvailability
import com.kirito.ichiji.domain.QuizMode
import com.kirito.ichiji.domain.QuizType
import com.kirito.ichiji.domain.ReviewRating
import com.kirito.ichiji.ui.components.GlassCard
import com.kirito.ichiji.ui.components.KanjiContent
import com.kirito.ichiji.ui.components.LevelChips
import com.kirito.ichiji.ui.theme.kanjiTypography

@Composable
internal fun ReviewScreen(viewModel: StudyViewModel) {
    val load by viewModel.load.collectAsStateWithLifecycle()
    val session by viewModel.review.collectAsStateWithLifecycle()
    val action by viewModel.action.collectAsStateWithLifecycle()
    StudyPage(session?.card?.literal) {
        StudyError(action)
        val current = session
        val card = current?.card
        when {
            current == null -> {
                if (load.overview == null) StudyLoadMessage(load)
                else StudyButton(
                    stringResource(R.string.review_start),
                    enabled = !action.busy,
                    onClick = viewModel::startReview
                )
            }
            card == null -> {
                GlassCard(Modifier.fillMaxWidth()) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (current.ratings.isEmpty()) {
                            StudyStatus(stringResource(R.string.study_empty))
                        } else {
                            val count = current.ratings.size
                            StudyStatus(pluralStringResource(R.plurals.review_summary, count, count))
                            ReviewRating.entries.forEach { rating ->
                                Text(stringResource(
                                    R.string.review_rating_count,
                                    stringResource(rating.label),
                                    current.ratings.count { it == rating }
                                ))
                            }
                        }
                    }
                }
                StudyButton(stringResource(R.string.study_done), !action.busy, viewModel::resetReview)
            }
            else -> {
                GlassCard(Modifier.fillMaxWidth()) {
                    if (current.revealed) {
                        KanjiContent(card, large = true, modifier = Modifier.fillMaxWidth()
                            .semantics { liveRegion = LiveRegionMode.Polite })
                    } else {
                        StudyGlyph(card.literal)
                    }
                }
                if (current.revealed) {
                    ReviewRating.entries.forEach { rating ->
                        StudyButton(stringResource(rating.label), !action.busy) {
                            viewModel.rate(card.literal, rating)
                        }
                    }
                } else {
                    StudyButton(stringResource(R.string.review_reveal), !action.busy) {
                        viewModel.reveal(card.literal)
                    }
                }
                if (current.ratings.isNotEmpty()) {
                    StudyButton(stringResource(R.string.study_finish), !action.busy, viewModel::finishReview)
                }
            }
        }
    }
}

@Composable
internal fun QuizScreen(viewModel: StudyViewModel) {
    val load by viewModel.load.collectAsStateWithLifecycle()
    val quiz by viewModel.quiz.collectAsStateWithLifecycle()
    val action by viewModel.action.collectAsStateWithLifecycle()
    var selectedLevel by rememberSaveable { mutableStateOf<JlptLevel?>(null) }
    val state = quiz
    val session = state as? QuizSession
    val question = session?.question
    StudyPage(question?.kanji?.literal) {
        StudyError(action)
        when {
            state == null -> {
                val overview = load.overview
                if (overview == null) StudyLoadMessage(load)
                else {
                    val level = selectedLevel ?: JlptLevel.entries.first { it in overview.activeLevels }
                    QuizSetup(level, !action.busy, onSelectLevel = { selectedLevel = it }) { type ->
                        viewModel.startQuiz(type, level, QuizMode.SCHEDULED)
                    }
                }
            }
            state is QuizUnavailable -> {
                val message = when (state.reason) {
                    QuizAvailability.LimitReached -> R.string.quiz_limit_reached
                    QuizAvailability.NothingDue -> R.string.quiz_nothing_due
                    QuizAvailability.NoEligible -> R.string.quiz_no_eligible
                }
                GlassCard(Modifier.fillMaxWidth()) { StudyStatus(stringResource(message)) }
                if (state.reason == QuizAvailability.LimitReached) {
                    StudyButton(stringResource(R.string.quiz_practice_anyway), load.overview != null && !action.busy) {
                        viewModel.startQuiz(state.type, state.level, QuizMode.PRACTICE)
                    }
                }
                StudyButton(stringResource(R.string.study_done), !action.busy, viewModel::resetQuiz)
            }
            session != null && question == null -> {
                val summary = if (session.answered == 0) stringResource(R.string.quiz_queue_changed)
                else stringResource(R.string.quiz_summary, session.correct, session.answered)
                GlassCard(Modifier.fillMaxWidth()) { StudyStatus(summary) }
                StudyButton(stringResource(R.string.study_done), !action.busy, viewModel::resetQuiz)
            }
            session != null && question != null -> {
                Text(stringResource(session.type.label), Modifier.semantics { heading() })
                if (session.mode == QuizMode.PRACTICE) Text(stringResource(R.string.quiz_practice_label))
                GlassCard(Modifier.fillMaxWidth()) {
                    if (question.prompt == question.kanji.literal) {
                        StudyGlyph(question.prompt)
                    } else {
                        StudyStatus(question.prompt)
                    }
                }
                if (session.selected == null) {
                    question.options.forEach { option ->
                        StudyButton(option, !action.busy) { viewModel.answer(question.kanji.literal, option) }
                    }
                } else {
                    GlassCard(Modifier.fillMaxWidth()) {
                        StudyStatus(
                            if (session.selected == question.correct) stringResource(R.string.quiz_correct, question.correct)
                            else stringResource(R.string.quiz_incorrect, question.correct)
                        )
                    }
                    StudyButton(stringResource(R.string.quiz_next), !action.busy) {
                        viewModel.nextQuestion(question.kanji.literal)
                    }
                }
                if (session.answered > 0) {
                    StudyButton(stringResource(R.string.study_finish), !action.busy, viewModel::finishQuiz)
                }
            }
        }
    }
}

@Composable
private fun QuizSetup(
    level: JlptLevel,
    enabled: Boolean,
    onSelectLevel: (JlptLevel) -> Unit,
    start: (QuizType) -> Unit
) {
    GlassCard(Modifier.fillMaxWidth()) {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(stringResource(R.string.quiz_level), Modifier.semantics { heading() })
            LevelChips(
                selectedLevels = setOf(level),
                onSelect = { if (enabled) onSelectLevel(it) },
                requiredLevel = level
            )
        }
    }
    QuizType.entries.forEach { type ->
        StudyButton(stringResource(type.label), enabled) { start(type) }
    }
}

@Composable
internal fun ProgressScreen(viewModel: StudyViewModel) {
    val load by viewModel.load.collectAsStateWithLifecycle()
    val streakLoad by viewModel.streaks.collectAsStateWithLifecycle()
    StudyPage {
        GlassCard(Modifier.fillMaxWidth()) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    stringResource(R.string.streak_title),
                    Modifier.semantics { heading() },
                    style = MaterialTheme.typography.titleMedium
                )
                val streaks = streakLoad.streaks
                if (streaks != null) {
                    StudyStatus(pluralStringResource(R.plurals.streak_current, streaks.current, streaks.current))
                    StudyStatus(pluralStringResource(R.plurals.streak_longest, streaks.longest, streaks.longest))
                } else {
                    StudyStatus(stringResource(if (streakLoad.failed) R.string.study_load_failed else R.string.catalog_loading))
                }
            }
        }
        val levels = load.overview?.progress()
        if (levels == null) StudyLoadMessage(load)
        levels?.forEach { progress ->
            GlassCard(Modifier.fillMaxWidth()) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        stringResource(R.string.jlpt_level, progress.level.number),
                        Modifier.semantics { heading() },
                        style = MaterialTheme.typography.titleMedium
                    )
                    Text(stringResource(R.string.progress_percent, (progress.fraction * 100).toInt()))
                    LinearProgressIndicator(progress = { progress.fraction }, modifier = Modifier.fillMaxWidth())
                    Text(stringResource(R.string.progress_new, progress.newCards))
                    Text(stringResource(R.string.progress_learning, progress.learning))
                    Text(stringResource(R.string.progress_mastered, progress.mastered))
                }
            }
        }
    }
}

@Composable
internal fun KnownKanjiControl(viewModel: StudyViewModel, literal: String) {
    val load by viewModel.load.collectAsStateWithLifecycle()
    val action by viewModel.action.collectAsStateWithLifecycle()
    val state = load.overview?.states?.get(literal)
    if (state?.status == LearningStatus.MASTERED && state.nextReview == null) {
        StudyStatus(stringResource(R.string.study_marked_known))
    } else {
        StudyButton(stringResource(R.string.study_mark_known), load.overview != null && !action.busy) {
            viewModel.markKnown(literal)
        }
    }
    if (load.failed) StudyLoadMessage(load)
    StudyError(action)
}

@Composable
private fun StudyPage(card: String? = null, content: @Composable ColumnScope.() -> Unit) {
    val scroll = key(card) { rememberScrollState() }
    Column(
        Modifier.widthIn(max = 640.dp).fillMaxWidth()
            .verticalScroll(scroll).padding(horizontal = 20.dp, vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp),
        content = content
    )
}

@Composable
internal fun StudyButton(label: String, enabled: Boolean = true, onClick: () -> Unit) {
    Button(onClick = onClick, enabled = enabled, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
        Text(label, textAlign = TextAlign.Center)
    }
}

@Composable
private fun StudyError(action: StudyAction) {
    if (action.failed) StudyStatus(stringResource(R.string.study_save_failed))
}

@Composable
private fun StudyLoadMessage(load: StudyLoad) {
    StudyStatus(stringResource(if (load.failed) R.string.study_load_failed else R.string.catalog_loading))
}

@Composable
private fun StudyStatus(text: String) {
    Text(text, Modifier.semantics { liveRegion = LiveRegionMode.Polite })
}

@Composable
private fun StudyGlyph(literal: String) {
    Text(
        literal,
        Modifier.fillMaxWidth().semantics { liveRegion = LiveRegionMode.Polite },
        style = kanjiTypography(large = true),
        color = MaterialTheme.colorScheme.primary,
        textAlign = TextAlign.Center
    )
}

private val ReviewRating.label: Int get() = when (this) {
    ReviewRating.AGAIN -> R.string.review_again
    ReviewRating.HARD -> R.string.review_hard
    ReviewRating.GOOD -> R.string.review_good
    ReviewRating.EASY -> R.string.review_easy
}

private val QuizType.label: Int get() = when (this) {
    QuizType.KANJI_TO_MEANING -> R.string.quiz_kanji_meaning
    QuizType.KANJI_TO_READING -> R.string.quiz_kanji_reading
    QuizType.MEANING_TO_KANJI -> R.string.quiz_meaning_kanji
}
