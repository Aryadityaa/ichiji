package com.kirito.ichiji.ui.redesign

import com.kirito.ichiji.ui.motion.*

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.*
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.TextButton
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.style.TextAlign
import com.kirito.ichiji.domain.displayMeanings
import com.kirito.ichiji.ui.components.*
import com.kirito.ichiji.ui.home.RouteTopBar
import com.kirito.ichiji.ui.theme.pastels
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.Saver
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kirito.ichiji.R
import com.kirito.ichiji.domain.InkPoint
import com.kirito.ichiji.domain.Kanji
import com.kirito.ichiji.ui.home.CatalogViewModel
import com.kirito.ichiji.ui.home.StrokeOverlay
import com.kirito.ichiji.domain.DrawingState
import com.kirito.ichiji.ui.learning.StudyViewModel
import com.kirito.ichiji.ui.theme.kanjiTypography

@Composable
internal fun WritingPage(study: StudyViewModel, catalog: CatalogViewModel, finished: () -> Unit) {
    val overview = study.load.collectAsStateWithLifecycle().value.overview
    var literals by rememberSaveable { mutableStateOf<List<String>>(emptyList()) }
    var index by rememberSaveable { mutableIntStateOf(0) }
    var completing by rememberSaveable { mutableStateOf(false) }
    var complete by rememberSaveable { mutableStateOf(false) }
    val action by study.action.collectAsStateWithLifecycle()
    LaunchedEffect(overview) {
        val snapshot = overview ?: return@LaunchedEffect
        if (literals.isEmpty()) {
            val active = snapshot.catalog.filter { it.level in snapshot.activeLevels }
            val ordered = snapshot.dueCards(active) + active.filter { it.literal in snapshot.states }
            literals = ArrayList(ordered.ifEmpty { active }.distinctBy(Kanji::literal).take(8).map(Kanji::literal))
        }
    }
    LaunchedEffect(completing, action) {
        if (completing && !action.busy) {
            completing = false
            complete = !action.failed
        }
    }
    val literal = literals.getOrNull(index)
    val kanji = remember(overview?.catalog, literal) { overview?.catalog?.firstOrNull { it.literal == literal } }
    Column(Modifier.widthIn(max = 600.dp).fillMaxSize()) {
        RouteTopBar(R.string.redesign_write, finished, trailing = if (literal == null || complete) null else {
            {
                Text(stringResource(R.string.redesign_card_counter, index + 1, literals.size),
                    style = MaterialTheme.typography.labelMedium, textAlign = TextAlign.End)
            }
        })
        if (kanji != null && !complete) {
            ProgressBarAnimated((index + 1f) / literals.size,
                Modifier.padding(horizontal = 20.dp), thickness = 4.dp)
        }
        when {
            complete -> WritingCompletion(literals.size, finished)
            kanji == null -> Box(Modifier.fillMaxSize().padding(20.dp), contentAlignment = Alignment.Center) {
                if (overview == null) LoadingState() else EmptyState(stringResource(R.string.study_empty))
            }
            else -> key(kanji.literal) {
                WritingExercise(kanji, catalog, action.failed, !completing && !action.busy) {
                    if (index + 1 < literals.size) index++ else {
                        study.completeWriting()
                        completing = true
                    }
                }
            }
        }
    }
}

@Composable
private fun WritingCompletion(count: Int, done: () -> Unit) {
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically)) {
        CompletionMark()
        Text(stringResource(R.string.pass2_writing_complete), textAlign = TextAlign.Center,
            style = MaterialTheme.typography.headlineMedium)
        Text(pluralStringResource(R.plurals.pass2_writing_summary, count, count), textAlign = TextAlign.Center)
        PrimaryButton(stringResource(R.string.pass2_done), action = done)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun WritingExercise(kanji: Kanji, catalog: CatalogViewModel, failed: Boolean, enabled: Boolean, next: () -> Unit) {
    val model = rememberSaveable(saver = Saver(
        save = { state: DrawingState -> ArrayList(state.strokes.map { stroke ->
            stroke.flatMap { listOf(it.x, it.y) }.toFloatArray()
        }) },
        restore = { saved -> DrawingState().apply {
            saved.forEach { stroke ->
                begin(InkPoint(stroke[0], stroke[1]))
                for (i in 2 until stroke.size step 2) extend(InkPoint(stroke[i], stroke[i + 1]))
            }
        } }
    )) { DrawingState() }
    var revision by remember { mutableIntStateOf(0) }
    var erasing by rememberSaveable { mutableStateOf(false) }
    var overlay by rememberSaveable { mutableStateOf(false) }
    var guide by rememberSaveable { mutableStateOf(false) }
    val haptic = rememberLightHaptic()
    val meanings = kanji.displayMeanings().take(3).joinToString(stringResource(R.string.catalog_list_separator))
        .ifBlank { stringResource(R.string.meaning_unavailable) }
    val reading = kanji.kunReadings.firstOrNull() ?: kanji.onReadings.firstOrNull()
        ?: stringResource(R.string.reading_unavailable)
    val prompt = stringResource(R.string.pass2_writing_prompt, meanings, reading)
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val compact = maxHeight < 550.dp || LocalDensity.current.fontScale > 1.3f
        val layout = if (compact) Modifier.verticalScroll(rememberScrollState()) else Modifier.fillMaxHeight()
        Column(Modifier.fillMaxWidth().then(layout).padding(horizontal = 20.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(prompt, textAlign = TextAlign.Center, style = MaterialTheme.typography.titleLarge)
            val canvasSpace = if (compact) Modifier else Modifier.weight(1f)
            BoxWithConstraints(canvasSpace.fillMaxWidth(), contentAlignment = Alignment.Center) {
                DrawingCanvas(kanji.literal, model, readRevision = { revision }, redraw = { revision++ },
                    erasing = erasing, guide = guide, overlay = overlay, catalog = catalog,
                    modifier = Modifier.size(minOf(maxWidth, maxHeight)))
            }
            Row(Modifier.fillMaxWidth().heightIn(min = 48.dp).toggleable(guide, role = Role.Switch) {
                haptic()
                guide = it
            }, verticalAlignment = Alignment.CenterVertically) {
                Text(stringResource(R.string.pass2_show_guide), Modifier.weight(1f))
                Switch(checked = guide, onCheckedChange = null)
            }
            FlowRow(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp), itemVerticalAlignment = Alignment.CenterVertically) {
                IconPill(stringResource(R.string.redesign_undo), action = { model.undo(); revision++ }, color = pastels.sky) {
                    MaterialSymbol(R.drawable.symbol_undo)
                }
                val eraserLabel = stringResource(R.string.redesign_eraser)
                val eraserSource = remember { MutableInteractionSource() }
                Surface(Modifier.size(48.dp).pressScale(eraserSource)
                    .semantics { contentDescription = eraserLabel }
                    .clip(CircleShape).toggleable(erasing, role = Role.Switch, interactionSource = eraserSource,
                        indication = androidx.compose.material3.ripple()) {
                        haptic()
                        erasing = it
                    },
                    shape = CircleShape, color = if (erasing) MaterialTheme.colorScheme.primary else pastels.pink,
                    contentColor = if (erasing) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface) {
                    Box(contentAlignment = Alignment.Center) { MaterialSymbol(R.drawable.symbol_ink_eraser) }
                }
                val clearSource = remember { MutableInteractionSource() }
                TextButton(onClick = { model.clear(); revision++ },
                    modifier = Modifier.heightIn(min = 48.dp).pressScale(clearSource), interactionSource = clearSource) {
                    Text(stringResource(R.string.redesign_clear))
                }
            }
            val strokesSource = remember { MutableInteractionSource() }
            androidx.compose.material3.OutlinedButton(onClick = { overlay = !overlay },
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).pressScale(strokesSource),
                interactionSource = strokesSource, shape = CircleShape) {
                MaterialSymbol(R.drawable.symbol_play_arrow)
                Spacer(Modifier.width(8.dp))
                Text(stringResource(if (overlay) R.string.redesign_hide_strokes else R.string.redesign_show_strokes),
                    textAlign = TextAlign.Center)
            }
            if (failed) Text(stringResource(R.string.study_save_failed))
            PrimaryButton(stringResource(R.string.redesign_next), enabled = enabled, action = next)
        }
    }
}

@Composable
private fun DrawingCanvas(
    literal: String, model: DrawingState, readRevision: () -> Int, redraw: () -> Unit,
    erasing: Boolean, guide: Boolean, overlay: Boolean, catalog: CatalogViewModel, modifier: Modifier
) {
    val ink = MaterialTheme.colorScheme.onSurface
    val description = if (guide) stringResource(R.string.redesign_canvas, literal)
        else stringResource(R.string.pass2_drawing_area)
    val shape = MaterialTheme.shapes.large
    BoxWithConstraints(modifier.clip(shape).background(MaterialTheme.colorScheme.surface)
        .border(1.dp, ink.copy(alpha = .16f), shape), contentAlignment = Alignment.Center) {
        if (guide) {
            val glyphSize = with(LocalDensity.current) { (maxWidth * .58f).toSp() }
            Text(literal, Modifier.clearAndSetSemantics {},
                style = kanjiTypography(true).copy(fontSize = glyphSize, lineHeight = glyphSize * 1.1f),
                color = ink.copy(alpha = .12f))
        }
        Canvas(Modifier.matchParentSize().semantics { contentDescription = description }.pointerInput(erasing) {
            awaitEachGesture {
                val down = awaitFirstDown()
                fun point(at: Offset) = InkPoint((at.x / size.width).coerceIn(0f, 1f), (at.y / size.height).coerceIn(0f, 1f))
                if (erasing) model.erase(point(down.position)) else model.begin(point(down.position))
                down.consume()
                redraw()
                do {
                    val event = awaitPointerEvent()
                    val change = event.changes.firstOrNull { it.id == down.id } ?: break
                    if (change.pressed) {
                        if (erasing) model.erase(point(change.position)) else model.extend(point(change.position))
                        change.consume()
                        redraw()
                    }
                } while (change.pressed)
            }
        }) {
            readRevision()
            val dash = PathEffect.dashPathEffect(floatArrayOf(6.dp.toPx(), 6.dp.toPx()))
            val grid = ink.copy(alpha = .15f)
            drawLine(grid, Offset(center.x, 0f), Offset(center.x, size.height), pathEffect = dash)
            drawLine(grid, Offset(0f, center.y), Offset(size.width, center.y), pathEffect = dash)
            fun pixel(point: InkPoint) = Offset(point.x * size.width, point.y * size.height)
            val width = 10.dp.toPx()
            val strokeStyle = Stroke(width, cap = StrokeCap.Round, join = StrokeJoin.Round)
            model.strokes.forEach { points ->
                val first = pixel(points.first())
                if (points.size == 1) {
                    drawCircle(ink, width / 2, first)
                } else {
                    val path = Path().apply {
                        moveTo(first.x, first.y)
                        var previous = first
                        for (index in 1 until points.size) {
                            val next = pixel(points[index])
                            val midpoint = (previous + next) / 2f
                            quadraticTo(previous.x, previous.y, midpoint.x, midpoint.y)
                            previous = next
                        }
                        lineTo(previous.x, previous.y)
                    }
                    drawPath(path, ink, style = strokeStyle)
                }
            }
        }
        if (overlay) StrokeOverlay(catalog, literal, Modifier.matchParentSize())
    }
}
