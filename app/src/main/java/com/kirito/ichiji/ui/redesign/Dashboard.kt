package com.kirito.ichiji.ui.redesign

import com.kirito.ichiji.ui.motion.*

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.rememberScrollState
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import java.time.format.TextStyle
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import com.kirito.ichiji.ui.components.*
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kirito.ichiji.R
import com.kirito.ichiji.ui.settings.PreferenceSheet
import com.kirito.ichiji.ui.settings.ProfilePreferenceSheet
import com.kirito.ichiji.ui.settings.formattedLocalTime
import com.kirito.ichiji.ui.settings.label
import com.kirito.ichiji.data.IchijiPreferences
import com.kirito.ichiji.domain.*
import com.kirito.ichiji.ui.components.PastelCard
import com.kirito.ichiji.ui.home.DailyKanjiViewModel
import com.kirito.ichiji.ui.learning.StudyButton
import com.kirito.ichiji.ui.learning.StudyViewModel
import com.kirito.ichiji.ui.settings.SettingsViewModel
import com.kirito.ichiji.ui.theme.kanjiTypography
import com.kirito.ichiji.ui.theme.pastels
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import java.time.LocalDate
import java.time.format.DateTimeFormatter

@Composable
internal fun Dashboard(
    prefs: IchijiPreferences,
    model: DailyKanjiViewModel,
    study: StudyViewModel,
    search: () -> Unit,
    bookmarks: () -> Unit,
    detail: (Kanji, Boolean) -> Unit,
    bookmark: @Composable (String) -> Unit,
    review: () -> Unit,
    yesterdayReview: (Kanji) -> Unit,
    progress: () -> Unit
) {
    val daily by model.state.collectAsStateWithLifecycle()
    val yesterday by model.yesterday.collectAsStateWithLifecycle()
    val load by study.load.collectAsStateWithLifecycle()
    val overview = load.overview
    val streak = study.streaks.collectAsStateWithLifecycle().value.streaks
    val activity by study.activity.collectAsStateWithLifecycle()
    val today = overview?.date ?: LocalDate.now()
    val selection = daily.selection
    val kanji = selection?.kanji
    val locale = LocalConfiguration.current.locales[0]
    val date = remember(today, locale) {
        val pattern = android.text.format.DateFormat.getBestDateTimePattern(locale, "EEEEdMMM")
        today.format(DateTimeFormatter.ofPattern(pattern, locale))
    }
    val windowHeight = LocalWindowInfo.current.containerSize.height
    val heroHeight = with(LocalDensity.current) { (windowHeight.toDp() * .4f).coerceIn(300.dp, 460.dp) }
    androidx.activity.compose.ReportDrawnWhen { selection != null || daily.failed }
    val scroll = rememberScrollState()
    val heroBottom = remember { mutableFloatStateOf(0f) }
    val heroAtRest = remember(scroll) {
        derivedStateOf { !scroll.isScrollInProgress && scroll.value < heroBottom.floatValue }
    }
    Page(scroll) {
        Row(Modifier.testTag("home_header"), verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Column(Modifier.weight(1f)) {
                val name = greetingName(prefs.name)
                Heading(if (name == null) stringResource(R.string.redesign_hello)
                    else stringResource(R.string.redesign_hello_name, name))
                Text(date, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            IconPill(stringResource(R.string.bookmarks_title), action = bookmarks) {
                MaterialSymbol(R.drawable.symbol_bookmark)
            }
        }
        val searchSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }
        Surface(
            onClick = search, interactionSource = searchSource,
            modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp).testTag("home_search").entrance(0).pressScale(searchSource),
            shape = CircleShape,
            color = MaterialTheme.colorScheme.surface
        ) {
            Row(Modifier.padding(horizontal = 20.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                MaterialSymbol(R.drawable.symbol_search)
                Text(stringResource(R.string.redesign_search), color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        StreakCard(today, activity, streak, locale)
        if (kanji == null) {
            PastelCard(Modifier.fillMaxWidth().testTag("home_hero").entrance(2)) {
                EmptyState(stringResource(when {
                    daily.failed -> R.string.catalog_error
                    selection == null -> R.string.catalog_loading
                    else -> R.string.daily_empty
                }))
            }
        } else {
            DailyHero(kanji, heroHeight, { detail(kanji, false) }, { detail(kanji, true) },
                bookmark, Modifier.onGloballyPositioned {
                    heroBottom.floatValue = it.size.height.toFloat() + it.positionInParent().y
                }, heroAtRest)
        }
        SectionHeader(stringResource(R.string.redesign_your_progress), progress, Modifier.padding(top = 12.dp))
        PastelCard(Modifier.fillMaxWidth().entrance(3), color = pastels.sky, onClick = progress) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(stringResource(R.string.redesign_learned), style = MaterialTheme.typography.titleMedium)
                if (overview != null) {
                    val total = overview.catalog.size
                    val learned = animatedCount(overview.states.size)
                    val levels = remember(overview.catalog) { overview.catalog.map { it.level.number }.toSet() }
                    Text(stringResource(R.string.redesign_learned_total, learned, total,
                        levels.maxOrNull() ?: 0, levels.minOrNull() ?: 0))
                    val fraction = overview.states.size.toFloat() / total.coerceAtLeast(1)
                    Text(stringResource(R.string.polish_percent, animatedCount((fraction * 100).toInt())),
                        style = MaterialTheme.typography.headlineMedium)
                    ProgressBarAnimated(fraction)
                    LevelCountSummary(overview)
                } else if (load.failed) EmptyState(stringResource(R.string.study_load_failed))
                else LoadingState()
            }
        }
        SectionHeader(stringResource(R.string.redesign_special), modifier = Modifier.padding(top = 12.dp))
        yesterday?.let { card ->
            PastelCard(Modifier.fillMaxWidth().entrance(4), color = pastels.pink, onClick = { yesterdayReview(card) }) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(stringResource(R.string.redesign_yesterday), style = MaterialTheme.typography.titleMedium)
                        Text(card.literal, style = kanjiTypography(false))
                    }
                    MaterialSymbol(R.drawable.symbol_play_arrow)
                }
            }
        }
        ReviewAction(overview?.dueToday, action = review)
    }
}

@Composable
private fun StreakCard(today: LocalDate, activity: List<LocalDate>, streak: StudyStreaks?, locale: java.util.Locale) {
    val days = remember(today) { (6L downTo 0L).map(today::minusDays) }
    val studied = remember(activity) { activity.toSet() }
    PastelCard(Modifier.fillMaxWidth().testTag("home_streak").entrance(1), contentPadding = PaddingValues(12.dp)) {
        BoxWithConstraints(Modifier.fillMaxWidth()) {
            val split = maxWidth >= 310.dp && LocalDensity.current.fontScale <= 1.15f
            val summary: @Composable () -> Unit = {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TintedSymbol(R.drawable.symbol_local_fire_department, Color(0xFFF9D6C3), tint = Color(0xFF8D3C19))
                    Column {
                        if (streak == null) Text(stringResource(R.string.catalog_loading)) else {
                            Text(pluralStringResource(R.plurals.pass2_streak_days, streak.current, streak.current),
                                style = MaterialTheme.typography.titleSmall)
                            Text(pluralStringResource(R.plurals.pass2_streak_best, streak.longest, streak.longest),
                                style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }
            }
            val dots: @Composable () -> Unit = {
                Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                    days.forEachIndexed { index, day ->
                        val active = day in studied
                        val fullDay = day.dayOfWeek.getDisplayName(TextStyle.FULL, locale)
                        val label = stringResource(if (active) R.string.pass2_day_studied else R.string.pass2_day_missed, fullDay)
                        Column(Modifier.entrance(index).clearAndSetSemantics { contentDescription = label },
                            horizontalAlignment = Alignment.CenterHorizontally) {
                            Box(Modifier.size(9.dp).background(
                                if (active) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.surfaceVariant, CircleShape))
                            Text(day.dayOfWeek.getDisplayName(TextStyle.NARROW, locale), style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }
            }
            if (split) Row(Modifier.fillMaxWidth().heightIn(min = 48.dp),
                horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                summary()
                dots()
            } else Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                summary()
                dots()
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DailyHero(kanji: Kanji, height: androidx.compose.ui.unit.Dp, detail: () -> Unit, play: () -> Unit,
                      bookmark: @Composable (String) -> Unit, modifier: Modifier, atRest: State<Boolean>) {
    val enabled = LocalPolishMotion.current
    val arrival = remember(kanji.literal) { Animatable(if (enabled) 0f else 1f) }
    LaunchedEffect(enabled, kanji.literal) {
        if (enabled) arrival.animateTo(1f, tween(Motion.Slow, easing = Motion.Emphasized)) else arrival.snapTo(1f)
    }
    val breath = remember { Animatable(1f) }
    LaunchedEffect(enabled) {
        if (enabled) snapshotFlow { atRest.value }.collectLatest { resting ->
            breath.snapTo(1f)
            if (resting) while (true) {
                delay(1800)
                breath.animateTo(.92f, tween(1700, easing = Motion.Emphasized))
                breath.animateTo(1f, tween(1700, easing = Motion.Emphasized))
            }
        } else breath.snapTo(1f)
    }
    PastelCard(modifier.fillMaxWidth().testTag("home_hero").entrance(2),
        color = Color(0xFF151515), contentColor = Color.White, contentPadding = PaddingValues(0.dp),
        onClickLabel = stringResource(R.string.pass2_details), onClick = detail) {
        Column(Modifier.fillMaxWidth().heightIn(min = height)
            .background(Brush.verticalGradient(listOf(Color(0xFF29272F), Color(0xFF151515))))
            .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterVertically)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically) {
                HeroChip(stringResource(R.string.jlpt_level, kanji.level.number))
                bookmark(kanji.literal)
            }
            Text(stringResource(R.string.today_title), style = MaterialTheme.typography.labelLarge)
            Box(contentAlignment = Alignment.Center) {
                Box(Modifier.size(168.dp).graphicsLayer {
                    compositingStrategy = CompositingStrategy.ModulateAlpha
                    alpha = arrival.value * breath.value
                }.drawWithCache {
                    val glow = Color(0xFFC7F0E2)
                    val brush = Brush.radialGradient(listOf(glow.copy(alpha = .40f), glow.copy(alpha = .16f), Color.Transparent))
                    onDrawBehind { drawCircle(brush) }
                })
                Text(kanji.literal, Modifier.graphicsLayer {
                    alpha = arrival.value
                    scaleX = .9f + arrival.value * .1f
                    scaleY = scaleX
                    compositingStrategy = CompositingStrategy.ModulateAlpha
                }, style = kanjiTypography(false).copy(fontSize = 120.sp, lineHeight = 130.sp))
            }
            Text(kanji.displayMeanings().take(3).joinToString(stringResource(R.string.catalog_list_separator))
                .ifBlank { stringResource(R.string.meaning_unavailable) },
                textAlign = TextAlign.Center, style = MaterialTheme.typography.titleLarge)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                verticalArrangement = Arrangement.spacedBy(4.dp)) {
                kanji.onReadings.firstOrNull()?.let { HeroChip(stringResource(R.string.pass2_writing_prompt, stringResource(R.string.redesign_on), it)) }
                kanji.kunReadings.firstOrNull()?.let { HeroChip(stringResource(R.string.pass2_writing_prompt, stringResource(R.string.redesign_kun), it)) }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                IconPill(stringResource(R.string.stroke_play), action = play) { MaterialSymbol(R.drawable.symbol_play_arrow) }
                val source = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }
                OutlinedButton(onClick = detail, modifier = Modifier.heightIn(min = 48.dp).pressScale(source),
                    interactionSource = source, colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White)) {
                    Text(stringResource(R.string.pass2_details))
                }
            }
        }
    }
}

@Composable
private fun HeroChip(text: String) {
    Surface(shape = CircleShape, color = Color.White.copy(alpha = .13f), contentColor = Color.White) {
        Text(text, Modifier.padding(horizontal = 10.dp, vertical = 4.dp), style = MaterialTheme.typography.labelMedium)
    }
}

@Composable
internal fun SymbolButton(label: Int, symbol: String, enabled: Boolean = true, action: () -> Unit) {
    IconPill(stringResource(label), enabled, action) { SymbolVector(symbol) }
}

@Composable
private fun SymbolVector(symbol: String) {
    val ink = MaterialTheme.colorScheme.onSurface
    Canvas(Modifier.size(20.dp)) {
        fun at(x: Float, y: Float) = Offset(x * size.width, y * size.height)
        fun line(x1: Float, y1: Float, x2: Float, y2: Float) =
            drawLine(ink, at(x1, y1), at(x2, y2), 1.8.dp.toPx(), StrokeCap.Round)
        when (symbol) {
            "⋮" -> listOf(.22f, .50f, .78f).forEach { drawCircle(ink, 1.35.dp.toPx(), at(.5f, it)) }
            "‹", "›", "→" -> {
                val tip = if (symbol == "‹") .26f else .74f
                val base = 1f - tip
                line(base, .20f, tip, .50f)
                line(tip, .50f, base, .80f)
                if (symbol == "→") line(.12f, .50f, tip, .50f)
            }
            "▶" -> drawPath(Path().apply {
                moveTo(size.width * .27f, size.height * .11f)
                lineTo(size.width * .85f, size.height * .50f)
                lineTo(size.width * .27f, size.height * .89f)
                close()
            }, ink)
            else -> {
                val heart = Path().apply {
                    moveTo(size.width * .50f, size.height * .84f)
                    cubicTo(-size.width * .28f, size.height * .30f, size.width * .25f, -size.height * .05f, size.width * .50f, size.height * .32f)
                    cubicTo(size.width * .75f, -size.height * .05f, size.width * 1.28f, size.height * .30f, size.width * .50f, size.height * .84f)
                    close()
                }
                if (symbol == "♥") drawPath(heart, ink)
                else drawPath(heart, ink, style = Stroke(1.8.dp.toPx()))
            }
        }
    }
}

@Composable
internal fun ReviewAction(due: Int?, action: () -> Unit) {
    PastelCard(Modifier.fillMaxWidth().entrance(5), color = pastels.mint, onClick = action) {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
            TintedSymbol(R.drawable.symbol_school, MaterialTheme.colorScheme.surface)
            Column(Modifier.weight(1f)) {
                Text(stringResource(R.string.review_title), style = MaterialTheme.typography.titleMedium)
                if (due != null) Text(pluralStringResource(R.plurals.reviews_due_today, due, due))
            }
            Chevron()
        }
    }
}

@Composable
internal fun LearnPage(
    study: StudyViewModel, review: () -> Unit, write: () -> Unit, browse: () -> Unit, quiz: (QuizType?) -> Unit
) {
    val load by study.load.collectAsStateWithLifecycle()
    val overview = load.overview
    Page {
        Heading(stringResource(R.string.redesign_practice))
        if (load.failed) EmptyState(stringResource(R.string.study_load_failed))
        else if (overview == null) LoadingState()
        ReviewAction(overview?.dueToday, review)
        ActionCard(R.string.redesign_write, R.string.redesign_write_hint, R.drawable.symbol_edit, pastels.sky, 0, write)
        ActionCard(R.string.redesign_recall_meaning, R.string.quiz_kanji_meaning, R.drawable.symbol_language, pastels.green, 1) { quiz(QuizType.KANJI_TO_MEANING) }
        ActionCard(R.string.redesign_recall_reading, R.string.quiz_kanji_reading, R.drawable.symbol_school, pastels.pink, 2) { quiz(QuizType.KANJI_TO_READING) }
        ActionCard(R.string.redesign_quiz, R.string.redesign_mixed, R.drawable.symbol_widgets, pastels.lavender, 3) { quiz(QuizType.MIXED) }
        StudyButton(stringResource(R.string.quiz_title)) { quiz(null) }
        PastelCard(Modifier.fillMaxWidth().entrance(5), color = pastels.sky, onClick = browse) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                MaterialSymbol(R.drawable.symbol_school)
                Text(stringResource(R.string.browse_all), Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
                Chevron()
            }
        }
    }
}

@Composable
private fun ActionCard(title: Int, hint: Int, icon: Int, color: Color, index: Int, action: () -> Unit) {
    PastelCard(Modifier.fillMaxWidth().entrance(index), color = color, onClick = action) {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
            TintedSymbol(icon, MaterialTheme.colorScheme.surface)
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(stringResource(title), style = MaterialTheme.typography.titleMedium)
                Text(stringResource(hint))
            }
            Chevron()
        }
    }
}

@Composable
internal fun ProgressDashboard(study: StudyViewModel, breakdown: () -> Unit) {
    val load by study.load.collectAsStateWithLifecycle()
    val overview = load.overview
    val today = overview?.date ?: LocalDate.now()
    val streak = study.streaks.collectAsStateWithLifecycle().value.streaks?.current ?: 0
    val history by study.chartHistory.collectAsStateWithLifecycle()
    val dates by study.activity.collectAsStateWithLifecycle()
    var period by rememberSaveable { mutableStateOf(ChartPeriod.WEEK) }
    val values = remember(period, today, history) { chartBuckets(period, today, history) }
    val progress = overview?.progress().orEmpty()
    val level = currentLevel(overview?.activeLevels.orEmpty(), progress)
    val percentage = ((progress.firstOrNull { it.level == level }?.fraction ?: 0f) * 100).toInt()
    val days = consistentDays(today, dates)
    val mint = MaterialTheme.colorScheme.onSecondaryContainer
    val chartInk = if (MaterialTheme.colorScheme.primary == Color(0xFF151515)) Color(0xFF348875) else Color(0xFF8BC5B6)
    Page {
        Heading(stringResource(R.string.progress_title))
        if (overview == null) {
            if (load.failed) EmptyState(stringResource(R.string.study_load_failed)) else LoadingState()
            return@Page
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            PastelCard(Modifier.weight(1f), color = Color(0xFF191919), contentColor = Color.White) {
                Stat(stringResource(R.string.redesign_total_kanji), overview?.states?.size?.toString().orEmpty())
            }
            PastelCard(Modifier.weight(1f), color = pastels.green) {
                Stat(stringResource(R.string.redesign_streak), pluralStringResource(R.plurals.redesign_days, streak, streak))
            }
        }
        val titles = listOf(R.string.redesign_week, R.string.redesign_month, R.string.redesign_year)
        SegmentedControl(ChartPeriod.entries, period, { stringResource(titles[it.ordinal]) }) { period = it }
        val motion = LocalPolishMotion.current
        val chartGrowth = remember(values) { Animatable(if (motion) 0f else 1f) }
        LaunchedEffect(values, motion) {
            if (motion) chartGrowth.animateTo(1f, tween(Motion.Slow, easing = Motion.Emphasized)) else chartGrowth.snapTo(1f)
        }
        val sweep by animateFloatAsState(360f * days / 7f, tween(motionMillis(Motion.Slow, motion)), label = "consistency")
        val periodName = stringResource(listOf(R.string.redesign_week, R.string.redesign_month, R.string.redesign_year)[period.ordinal])
        val description = stringResource(R.string.redesign_chart, periodName, values.joinToString())
        PastelCard(Modifier.fillMaxWidth()) {
            Canvas(Modifier.fillMaxWidth().height(146.dp).semantics { contentDescription = description }) {
                val step = size.width / values.size
                val max = (values.maxOrNull() ?: 1).coerceAtLeast(1)
                values.forEachIndexed { i, value ->
                    val height = (value.toFloat() / max * size.height * chartGrowth.value).coerceAtLeast(2.dp.toPx())
                    drawRoundRect(chartInk, Offset(step * i + step * .18f, size.height - height),
                        Size(step * .64f, height), CornerRadius(4.dp.toPx()))
                }
            }
        }
        if (history.isEmpty()) EmptyState(stringResource(R.string.polish_empty_progress),
            stringResource(R.string.redesign_breakdown), breakdown)
        val progressText = if (level == null) stringResource(R.string.redesign_level_none)
            else stringResource(R.string.redesign_jlpt_percent, level.number, percentage)
        PastelCard(Modifier.fillMaxWidth(), color = pastels.sky, onClick = breakdown) {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Stat(stringResource(R.string.redesign_jlpt_progress), progressText)
                ProgressBarAnimated(percentage / 100f)
                Text(stringResource(R.string.redesign_breakdown))
            }
        }
        PastelCard(Modifier.fillMaxWidth(), color = pastels.mint) {
            val consistency = stringResource(R.string.redesign_consistency_days, days)
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                Column(Modifier.weight(1f)) { Stat(stringResource(R.string.redesign_consistency), consistency) }
                Canvas(Modifier.size(48.dp).semantics { contentDescription = consistency }) {
                    val stroke = androidx.compose.ui.graphics.drawscope.Stroke(5.dp.toPx())
                    drawArc(mint.copy(alpha = .18f), 0f, 360f, false, style = stroke)
                    drawArc(chartInk, -90f, sweep, false, style = stroke)
                }
            }
        }
    }
}

@Composable
internal fun Stat(title: String, value: String) {
    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterVertically)) {
        Text(title, textAlign = TextAlign.Center, style = MaterialTheme.typography.labelLarge)
        Text(value, textAlign = TextAlign.Center, style = MaterialTheme.typography.headlineSmall)
    }
}

@Composable
internal fun ProfilePage(
    prefs: IchijiPreferences, study: StudyViewModel, settings: SettingsViewModel,
    studySettings: () -> Unit, backup: () -> Unit, bookmarks: () -> Unit, about: () -> Unit, widgets: () -> Unit
) {
    val overview = study.load.collectAsStateWithLifecycle().value.overview
    val streak = study.streaks.collectAsStateWithLifecycle().value.streaks?.current ?: 0
    val reminder = settings.notificationSettings.collectAsStateWithLifecycle().value
    val level = currentLevel(overview?.activeLevels.orEmpty(), overview?.progress().orEmpty())
    var editName by rememberSaveable { mutableStateOf(false) }
    var sheet by rememberSaveable { mutableStateOf<PreferenceSheet?>(null) }
    var name by rememberSaveable { mutableStateOf(prefs.name) }
    val edit = { name = prefs.name; editName = true }
    Page {
        Column(Modifier.fillMaxWidth().padding(vertical = 16.dp).entrance(0),
            horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Box(Modifier.size(112.dp), contentAlignment = Alignment.Center) {
                Surface(Modifier.size(96.dp), shape = CircleShape, color = pastels.pink) {
                    Box(contentAlignment = Alignment.Center) {
                        if (prefs.name.isBlank()) TabIcon(MainTab.PROFILE, true, Modifier.size(40.dp))
                        else Text(prefs.name.trim().split(Regex("\\s+")).take(2).joinToString("") { it.take(1).uppercase() },
                            style = MaterialTheme.typography.headlineMedium)
                    }
                }
                Box(Modifier.align(Alignment.BottomEnd)) {
                    IconPill(stringResource(R.string.redesign_edit_name), action = edit, color = pastels.lavender) {
                        MaterialSymbol(R.drawable.symbol_edit)
                    }
                }
            }
            Text(greetingName(prefs.name) ?: stringResource(R.string.redesign_profile),
                Modifier.semantics { heading() }, textAlign = TextAlign.Center, style = MaterialTheme.typography.headlineLarge)
            Text(stringResource(R.string.redesign_learner), textAlign = TextAlign.Center,
                color = MaterialTheme.colorScheme.onSurfaceVariant)
            val source = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }
            Button(onClick = edit, modifier = Modifier.heightIn(min = 48.dp).pressScale(source),
                interactionSource = source, shape = CircleShape) {
                MaterialSymbol(R.drawable.symbol_edit)
                Spacer(Modifier.width(8.dp))
                Text(stringResource(R.string.redesign_edit_name))
            }
        }
        val levelText = level?.let { stringResource(R.string.catalog_level, it.number) } ?: stringResource(R.string.redesign_level_none)
        Row(Modifier.height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            ProfileStat(R.string.redesign_learned, animatedCount(overview?.states?.size ?: 0).toString(),
                R.drawable.symbol_school, pastels.sky, Modifier.weight(1f).fillMaxHeight().entrance(1))
            ProfileStat(R.string.redesign_streak, animatedCount(streak).toString(),
                R.drawable.symbol_local_fire_department, pastels.pink, Modifier.weight(1f).fillMaxHeight().entrance(2))
            ProfileStat(R.string.redesign_level, levelText,
                R.drawable.symbol_tune, pastels.lavender, Modifier.weight(1f).fillMaxHeight().entrance(3))
        }
        val status = if (reminder?.enabled == true) {
            stringResource(R.string.pass3_reminder_daily, formattedLocalTime(reminder.time))
        } else stringResource(R.string.redesign_reminder_off)
        SettingsGroup(R.string.pass2_preferences, Modifier.padding(top = 12.dp).entrance(4)) {
            ProfileRow(R.string.pass2_reminders, R.drawable.symbol_notifications, pastels.pink, status) {
                sheet = PreferenceSheet.REMINDERS
            }
            ProfileRow(R.string.pass2_theme, R.drawable.symbol_dark_mode, pastels.lavender,
                stringResource(prefs.theme.label())) { sheet = PreferenceSheet.THEME }
            ProfileRow(R.string.pass2_language, R.drawable.symbol_language, pastels.mint,
                stringResource(R.string.pass2_english)) { sheet = PreferenceSheet.LANGUAGE }
        }
        SettingsGroup(R.string.pass3_learning, Modifier.entrance(5)) {
            ProfileRow(R.string.pass3_study_settings, R.drawable.symbol_tune, pastels.green, onClick = studySettings)
            ProfileRow(R.string.bookmarks_title, R.drawable.symbol_bookmark, pastels.pink, onClick = bookmarks)
            ProfileRow(R.string.redesign_widget_guide, R.drawable.symbol_widgets, pastels.sky, onClick = widgets)
        }
        SettingsGroup(R.string.pass3_data, Modifier.entrance(6)) {
            ProfileRow(R.string.pass3_backup_restore, R.drawable.symbol_cloud_upload, pastels.lavender, onClick = backup)
        }
        SettingsGroup(R.string.pass2_app, Modifier.entrance(6)) {
            ProfileRow(R.string.about_title, R.drawable.symbol_info, pastels.mint, onClick = about)
        }
    }
    if (editName) AlertDialog(
        onDismissRequest = { editName = false }, title = { Text(stringResource(R.string.redesign_edit_name)) },
        text = { OutlinedTextField(name, { name = it.take(40) }, singleLine = true,
            label = { Text(stringResource(R.string.redesign_name)) }) },
        confirmButton = { TextButton(onClick = { settings.saveName(name); editName = false }) {
            Text(stringResource(R.string.settings_save))
        } },
        dismissButton = { TextButton(onClick = { editName = false }) { Text(stringResource(android.R.string.cancel)) } }
    )
    sheet?.let { ProfilePreferenceSheet(it, settings, prefs) { sheet = null } }
}

@Composable
private fun ProfileStat(label: Int, value: String, icon: Int, color: Color, modifier: Modifier) {
    PastelCard(modifier, contentPadding = PaddingValues(0.dp)) {
        Column(Modifier.fillMaxSize().padding(horizontal = 4.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterVertically)) {
            TintedSymbol(icon, color)
            Text(value, style = MaterialTheme.typography.headlineSmall, textAlign = TextAlign.Center)
            Text(stringResource(label), style = MaterialTheme.typography.labelMedium, textAlign = TextAlign.Center)
        }
    }
}

@Composable
private fun ProfileRow(label: Int, icon: Int, color: Color, value: String? = null, onClick: () -> Unit) {
    SettingsRow(stringResource(label), icon = icon, iconColor = color, value = value, onClick = onClick)
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun LevelCountSummary(overview: StudyOverview) {
    val counts = remember(overview.catalog, overview.states) {
        overview.catalog.groupBy { it.level }.toSortedMap(compareByDescending { it.number })
            .map { (level, cards) -> Triple(level.number, cards.count { it.literal in overview.states }, cards.size) }
    }
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        counts.forEach { (level, count, total) ->
            Surface(shape = CircleShape, color = MaterialTheme.colorScheme.surface.copy(alpha = .8f)) {
                Text(stringResource(R.string.polish_level_count, level, count, total),
                    Modifier.padding(horizontal = 8.dp, vertical = 4.dp), style = MaterialTheme.typography.labelSmall)
            }
        }
    }
}
