package com.kirito.ichiji.ui.home

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kirito.ichiji.R
import com.kirito.ichiji.ui.components.GlassCard
import com.kirito.ichiji.ui.learning.StudyButton

private const val KanjiVgSize = 109f
private const val MillisPerStroke = 320

@Composable
internal fun StrokeOrder(viewModel: CatalogViewModel, literal: String) {
    val source = remember(viewModel, literal) { viewModel.strokes(literal) }
    val data by source.collectAsStateWithLifecycle(initialValue = null)
    val paths = remember(data) { data?.map { PathParser().parsePathString(it).toPath() } }
    GlassCard(Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                stringResource(R.string.stroke_order),
                Modifier.semantics { heading() },
                style = MaterialTheme.typography.titleMedium
            )
            when {
                paths == null -> Text(stringResource(R.string.catalog_loading))
                paths.isEmpty() -> Text(stringResource(R.string.stroke_unavailable))
                else -> StrokePlayer(literal, paths)
            }
        }
    }
}

@Composable
private fun StrokePlayer(literal: String, paths: List<Path>) {
    val progress = remember(paths) { Animatable(paths.size.toFloat()) }
    val measures = remember(paths) { paths.map { path -> PathMeasure().apply { setPath(path, false) } } }
    val segment = remember(paths) { Path() }
    var playing by remember(paths) { mutableStateOf(false) }
    var played by remember(paths) { mutableStateOf(false) }
    LaunchedEffect(paths, playing) {
        if (playing) {
            progress.snapTo(0f)
            progress.animateTo(paths.size.toFloat(), tween(paths.size * MillisPerStroke, easing = LinearEasing))
            played = true
            playing = false
        }
    }
    val description = stringResource(R.string.stroke_diagram, literal)
    val ink = MaterialTheme.colorScheme.onSurface
    Canvas(Modifier.widthIn(max = 200.dp).fillMaxWidth().aspectRatio(1f)
        .semantics { contentDescription = description }) {
        val paint = Stroke(width = 3.5f, cap = StrokeCap.Round, join = StrokeJoin.Round)
        val position = progress.value
        scale(size.width / KanjiVgSize, pivot = Offset.Zero) {
            paths.forEachIndexed { index, path ->
                drawPath(path, ink.copy(alpha = 0.16f), style = paint)
                when {
                    position >= index + 1 -> drawPath(path, ink, style = paint)
                    position > index -> {
                        segment.reset()
                        val measure = measures[index]
                        measure.getSegment(0f, measure.length * (position - index), segment, startWithMoveTo = true)
                        drawPath(segment, ink, style = paint)
                    }
                }
            }
        }
    }
    val label = when {
        playing -> R.string.stroke_playing
        played -> R.string.stroke_replay
        else -> R.string.stroke_play
    }
    StudyButton(stringResource(label), enabled = !playing) { playing = true }
}
