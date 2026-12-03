package com.kirito.ichiji.ui.components

import com.kirito.ichiji.ui.motion.*

import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.graphicsLayer
import kotlinx.coroutines.delay
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.platform.testTag
import androidx.annotation.DrawableRes
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.kirito.ichiji.R
import com.kirito.ichiji.ui.theme.IchijiTheme
import com.kirito.ichiji.ui.theme.pastels
import kotlin.math.roundToInt

@Composable
internal fun PrimaryButton(label: String, enabled: Boolean = true, modifier: Modifier = Modifier, action: () -> Unit) {
    val source = remember { MutableInteractionSource() }
    Button(action, modifier.fillMaxWidth().heightIn(min = 48.dp).pressScale(source),
        enabled = enabled, shape = CircleShape, interactionSource = source) {
        Text(label, textAlign = TextAlign.Center, style = MaterialTheme.typography.labelLarge)
    }
}

@Composable
internal fun SecondaryButton(label: String, modifier: Modifier = Modifier, action: () -> Unit) {
    val source = remember { MutableInteractionSource() }
    OutlinedButton(action, modifier.fillMaxWidth().heightIn(min = 48.dp).pressScale(source),
        shape = CircleShape, interactionSource = source) { Text(label, textAlign = TextAlign.Center) }
}

@Composable
internal fun SectionHeader(title: String, action: (() -> Unit)? = null, modifier: Modifier = Modifier) {
    Row(modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(title, Modifier.weight(1f).semantics { heading() }, style = MaterialTheme.typography.titleLarge)
        if (action != null) {
            val source = remember { MutableInteractionSource() }
            TextButton(onClick = action, modifier = Modifier.heightIn(min = 48.dp).pressScale(source),
                interactionSource = source) { Text(stringResource(R.string.polish_see_all)) }
        }
    }
}

@Composable
internal fun StatTile(title: String, value: String, modifier: Modifier = Modifier,
                      color: Color = MaterialTheme.colorScheme.surface) {
    PastelCard(modifier, color = color, contentPadding = PaddingValues(16.dp)) {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(title, style = MaterialTheme.typography.labelLarge)
            Text(value, style = MaterialTheme.typography.headlineMedium)
        }
    }
}

@Composable
internal fun animatedCount(value: Int): Int {
    val enabled = LocalPolishMotion.current
    val displayed = remember { Animatable(if (enabled) 0f else value.toFloat()) }
    LaunchedEffect(value, enabled) {
        if (enabled) displayed.animateTo(value.toFloat(), tween(Motion.Slow, easing = Motion.Emphasized))
        else displayed.snapTo(value.toFloat())
    }
    return displayed.value.roundToInt()
}

@Composable
internal fun ProgressBarAnimated(fraction: Float, modifier: Modifier = Modifier, thickness: androidx.compose.ui.unit.Dp = 10.dp) {
    val target = fraction.coerceIn(0f, 1f)
    val enabled = LocalPolishMotion.current
    val value = remember { Animatable(if (enabled) 0f else target) }
    LaunchedEffect(target, enabled) {
        if (enabled) value.animateTo(target, tween(Motion.Slow, easing = Motion.Emphasized))
        else value.snapTo(target)
    }
    val track = MaterialTheme.colorScheme.onSurface.copy(alpha = .14f)
    val ink = MaterialTheme.colorScheme.tertiary
    Canvas(modifier.fillMaxWidth().height(thickness).clip(CircleShape)
        .semantics { progressBarRangeInfo = ProgressBarRangeInfo(target, 0f..1f) }) {
        drawRect(track)
        drawRect(ink, size = size.copy(width = size.width * value.value))
    }
}

@Composable
internal fun SettingsGroup(title: Int, modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    PastelCard(modifier.fillMaxWidth(), contentPadding = PaddingValues(16.dp)) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(stringResource(title), Modifier.semantics { heading() }, style = MaterialTheme.typography.titleMedium)
            content()
        }
    }
}

@Composable
internal fun SettingsRow(
    title: String, supporting: String? = null, modifier: Modifier = Modifier, enabled: Boolean = true,
    @DrawableRes icon: Int, iconColor: Color = pastels.mint, value: String? = null,
    onClick: (() -> Unit)? = null, trailing: (@Composable () -> Unit)? = null
) {
    val source = remember { MutableInteractionSource() }
    val action = if (onClick == null) Modifier else Modifier.pressScale(source).clip(MaterialTheme.shapes.small)
        .clickable(interactionSource = source, indication = ripple(), enabled = enabled, role = Role.Button, onClick = onClick)
    Row(modifier.fillMaxWidth().heightIn(min = 48.dp).then(action).padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        TintedSymbol(icon, iconColor, Modifier.testTag("settings_icon_$icon"))
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(title, style = MaterialTheme.typography.titleSmall)
            if (supporting != null) Text(supporting, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        if (value != null) Text(value, Modifier.widthIn(max = 80.dp),
            textAlign = TextAlign.End, style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant)
        trailing?.invoke()
        if (onClick != null) Chevron()
    }
}

@Composable
internal fun MaterialSymbol(@DrawableRes icon: Int, modifier: Modifier = Modifier, tint: Color = LocalContentColor.current) {
    Icon(painterResource(icon), contentDescription = null, modifier = modifier.size(24.dp), tint = tint)
}

@Composable
internal fun TintedSymbol(@DrawableRes icon: Int, color: Color, modifier: Modifier = Modifier,
                          tint: Color = MaterialTheme.colorScheme.onSurface) {
    Box(modifier.size(40.dp).background(color, CircleShape), contentAlignment = Alignment.Center) {
        MaterialSymbol(icon, tint = tint)
    }
}

@Composable
internal fun Chevron() {
    MaterialSymbol(R.drawable.symbol_chevron_right, tint = MaterialTheme.colorScheme.onSurfaceVariant)
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun <T> SegmentedControl(options: List<T>, selected: T, label: @Composable (T) -> String, onSelect: (T) -> Unit) {
    val enabled = LocalPolishMotion.current
    val index by animateFloatAsState(options.indexOf(selected).coerceAtLeast(0).toFloat(),
        tween(motionMillis(Motion.Base, enabled), easing = Motion.Emphasized), label = "segment")
    BoxWithConstraints(Modifier.fillMaxWidth().clip(MaterialTheme.shapes.medium)
        .background(MaterialTheme.colorScheme.surfaceVariant).selectableGroup()) {
        val segment = maxWidth / options.size
        if (segment >= 68.dp) {
            Box(Modifier.matchParentSize()) {
                Box(Modifier.offset { androidx.compose.ui.unit.IntOffset((segment * index).roundToPx(), 0) }.width(segment).fillMaxHeight()
                    .padding(3.dp).background(pastels.mint, MaterialTheme.shapes.medium))
            }
            Row(Modifier.fillMaxWidth()) {
                options.forEach { option ->
                    SegmentLabel(label(option), option == selected, Modifier.weight(1f)) { onSelect(option) }
                }
            }
        } else {
            FlowRow(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                options.forEach { option ->
                    val color = if (option == selected) pastels.mint else Color.Transparent
                    SegmentLabel(label(option), option == selected, Modifier.background(color, CircleShape)) { onSelect(option) }
                }
            }
        }
    }
}

@Composable
private fun SegmentLabel(label: String, selected: Boolean, modifier: Modifier, action: () -> Unit) {
    val source = remember { MutableInteractionSource() }
    Box(modifier.heightIn(min = 48.dp).pressScale(source).clip(CircleShape)
        .selectable(selected, interactionSource = source, indication = ripple(), role = Role.RadioButton, onClick = action)
        .padding(horizontal = 8.dp, vertical = 6.dp), contentAlignment = Alignment.Center) {
        Text(label, textAlign = TextAlign.Center, style = MaterialTheme.typography.labelLarge)
    }
}

@Composable
internal fun IconPill(label: String, enabled: Boolean = true, action: () -> Unit, color: Color = pastels.mint, icon: @Composable () -> Unit) {
    val source = remember { MutableInteractionSource() }
    Surface(onClick = action, enabled = enabled, interactionSource = source, shape = CircleShape, color = color, contentColor = MaterialTheme.colorScheme.onSurface,
        modifier = Modifier.size(48.dp).pressScale(source).semantics { contentDescription = label }) {
        Box(contentAlignment = Alignment.Center) { icon() }
    }
}

@Composable
internal fun CompletionMark() {
    val enabled = LocalPolishMotion.current
    val scale = remember { Animatable(if (enabled) .72f else 1f) }
    LaunchedEffect(enabled) {
        if (enabled) scale.animateTo(1f, Motion.Settle) else scale.snapTo(1f)
    }
    TintedSymbol(R.drawable.symbol_check, pastels.mint, Modifier.graphicsLayer {
        scaleX = scale.value
        scaleY = scale.value
        alpha = ((scale.value - .72f) / .28f).coerceIn(0f, 1f)
    })
}

@Composable
internal fun EmptyState(message: String, actionLabel: String? = null, action: (() -> Unit)? = null) {
    Column(Modifier.fillMaxWidth().padding(vertical = 16.dp), horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp)) {
        val accent = pastels.lavender
        val ink = MaterialTheme.colorScheme.onSurfaceVariant
        Canvas(Modifier.size(64.dp)) {
            drawCircle(accent)
            drawRoundRect(ink, Offset(size.width * .32f, size.height * .26f),
                size = size.copy(width = size.width * .36f, height = size.height * .48f),
                style = androidx.compose.ui.graphics.drawscope.Stroke(2.dp.toPx()))
        }
        Text(message, textAlign = TextAlign.Center, style = MaterialTheme.typography.bodyLarge)
        if (action != null && actionLabel != null) SecondaryButton(actionLabel, action = action)
    }
}

@Composable
internal fun LoadingState() {
    val label = stringResource(R.string.catalog_loading)
    val tint = MaterialTheme.colorScheme.surfaceVariant
    val highlight = MaterialTheme.colorScheme.surface
    val enabled = LocalPolishMotion.current
    val shimmer = remember { Animatable(-.5f) }
    LaunchedEffect(enabled) {
        if (enabled) {
            delay(Motion.Base.toLong())
            while (true) {
                shimmer.snapTo(-.5f)
                shimmer.animateTo(1.5f, tween(950, easing = LinearEasing))
                delay(Motion.Base.toLong())
            }
        }
    }
    Column(Modifier.fillMaxWidth().clearAndSetSemantics { contentDescription = label },
        verticalArrangement = Arrangement.spacedBy(8.dp)) {
        repeat(3) { line ->
            Canvas(Modifier.fillMaxWidth(1f - line * .18f).height(16.dp).clip(CircleShape)) {
                drawRect(tint)
                if (enabled) {
                    val center = size.width * shimmer.value
                    val spread = size.width * .32f
                    drawRect(Brush.horizontalGradient(listOf(tint, highlight, tint), center - spread, center + spread))
                }
            }
        }
    }
}

@Composable
internal fun ScreenScaffold(
    topBar: @Composable () -> Unit = {}, bottomBar: @Composable () -> Unit = {},
    content: @Composable (PaddingValues) -> Unit
) {
    Scaffold(containerColor = MaterialTheme.colorScheme.background, topBar = topBar, bottomBar = bottomBar,
        contentWindowInsets = WindowInsets.safeDrawing, content = content)
}

@Preview(showBackground = true)
@Composable
private fun ControlsPreview() = IchijiTheme {
    ScreenScaffold { padding ->
        Column(Modifier.padding(padding).padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            PrimaryButton(stringResource(R.string.redesign_apply)) {}
            SecondaryButton(stringResource(R.string.browse_all)) {}
            SectionHeader(stringResource(R.string.redesign_your_progress), action = {})
            StatTile(stringResource(R.string.redesign_streak), "12")
            ProgressBarAnimated(.6f)
            SettingsGroup(R.string.settings_title) {
                SettingsRow(stringResource(R.string.settings_theme), icon = R.drawable.symbol_dark_mode, onClick = {})
                SegmentedControl(listOf(0, 1), 0, { stringResource(if (it == 0) R.string.theme_light else R.string.theme_dark) }) {}
            }
            IconPill(stringResource(R.string.redesign_next), action = {}) { Chevron() }
            EmptyState(stringResource(R.string.study_empty))
        }
    }
}
