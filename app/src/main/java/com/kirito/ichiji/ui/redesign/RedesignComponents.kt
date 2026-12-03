package com.kirito.ichiji.ui.redesign

import com.kirito.ichiji.ui.motion.*

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.indication
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.ripple
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import com.kirito.ichiji.ui.components.*
import com.kirito.ichiji.ui.theme.pastels
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.kirito.ichiji.R

internal enum class MainTab(val label: Int) {
    HOME(R.string.redesign_home), LEARN(R.string.redesign_learn), WALLPAPER(R.string.redesign_wallpaper),
    PROGRESS(R.string.progress_title), PROFILE(R.string.redesign_profile)
}

@Composable
internal fun Page(scroll: androidx.compose.foundation.ScrollState = rememberScrollState(), content: @Composable ColumnScope.() -> Unit) {
    Column(
        Modifier.widthIn(max = 600.dp).fillMaxWidth().verticalScroll(scroll)
            .padding(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        content = content
    )
}

@Composable
internal fun Heading(text: String) {
    Text(text, Modifier.semantics { heading() }, style = MaterialTheme.typography.headlineMedium)
}

@Composable
internal fun TabIcon(tab: MainTab, filled: Boolean, modifier: Modifier = Modifier.size(22.dp)) {
    val ink = MaterialTheme.colorScheme.onSurface
    val fill by animateFloatAsState(if (filled) 1f else 0f,
        tween(motionMillis(Motion.Fast, LocalPolishMotion.current), easing = Motion.Emphasized), label = "tab icon")
    Canvas(modifier) {
        fun line(x1: Float, y1: Float, x2: Float, y2: Float) =
            drawLine(ink, Offset(x1 * size.width, y1 * size.height), Offset(x2 * size.width, y2 * size.height), 2.dp.toPx(), StrokeCap.Round)
        fun polygon(vararg coordinates: Pair<Float, Float>) {
            val path = Path().apply {
                coordinates.forEachIndexed { index, point ->
                    if (index == 0) moveTo(point.first * size.width, point.second * size.height)
                    else lineTo(point.first * size.width, point.second * size.height)
                }
                close()
            }
            drawPath(path, ink, style = Stroke(1.5.dp.toPx()))
            drawPath(path, ink.copy(alpha = fill))
        }
        when (tab) {
            MainTab.HOME -> polygon(.13f to .45f, .5f to .12f, .87f to .45f, .87f to .88f, .13f to .88f)
            MainTab.LEARN -> {
                polygon(.08f to .2f, .42f to .24f, .42f to .86f, .08f to .8f)
                polygon(.58f to .24f, .92f to .2f, .92f to .8f, .58f to .86f)
            }
            MainTab.WALLPAPER -> polygon(.29f to .08f, .71f to .08f, .71f to .92f, .29f to .92f)
            MainTab.PROGRESS -> {
                line(.22f, .85f, .22f, if (filled) .45f else .56f)
                line(.50f, .85f, .50f, if (filled) .19f else .31f)
                line(.78f, .85f, .78f, if (filled) .33f else .45f)
            }
            MainTab.PROFILE -> {
                drawCircle(ink, size.width * .16f, Offset(size.width * .5f, size.height * .27f))
                polygon(.19f to .87f, .24f to .65f, .39f to .54f, .61f to .54f, .76f to .65f, .81f to .87f)
            }
        }
    }
}

@Composable
internal fun MainTab.label() = stringResource(label)

@Composable
internal fun BottomTabs(selected: MainTab, onSelect: (MainTab) -> Unit) {
    val haptic = rememberLightHaptic()
    val enabled = LocalPolishMotion.current
    val position = animateFloatAsState(selected.ordinal.toFloat(),
        tween(motionMillis(Motion.Base, enabled), easing = Motion.Emphasized), label = "tab indicator")
    Box(Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.surface)
        .windowInsetsPadding(WindowInsets.navigationBars.only(WindowInsetsSides.Bottom + WindowInsetsSides.Horizontal)),
        contentAlignment = Alignment.TopCenter) {
        BoxWithConstraints(Modifier.widthIn(max = 600.dp).fillMaxWidth().selectableGroup().padding(vertical = 4.dp)) {
            val slot = maxWidth / MainTab.entries.size
            val pillWidth = minOf(slot, 48.dp)
            Box(Modifier.offset {
                androidx.compose.ui.unit.IntOffset(
                    (slot.toPx() * position.value + (slot - pillWidth).toPx() / 2).toInt(), 4.dp.roundToPx()
                )
            }.width(pillWidth).height(28.dp).background(pastels.mint, CircleShape).testTag("tab_indicator"))
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Top) {
                MainTab.entries.forEach { tab ->
                    val active = tab == selected
                    val source = remember { MutableInteractionSource() }
                    Column(Modifier.weight(1f).heightIn(min = 48.dp).pressScale(source)
                        .selectable(active, interactionSource = source, indication = null, role = Role.Tab) {
                            if (!active) { haptic(); onSelect(tab) }
                        }.padding(horizontal = 2.dp, vertical = 4.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Box(Modifier.width(pillWidth).height(28.dp).clip(CircleShape)
                            .indication(source, ripple(color = MaterialTheme.colorScheme.tertiary)),
                            contentAlignment = Alignment.Center) { TabIcon(tab, active) }
                        Text(tab.label(), style = MaterialTheme.typography.labelSmall, textAlign = TextAlign.Center)
                    }
                }
            }
        }
    }
}
