package com.kirito.ichiji.ui.motion

import android.content.ContentResolver
import android.database.ContentObserver
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalView
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flowOn

internal object Motion {
    const val Fast = 150
    const val Base = 250
    const val Slow = 400
    const val Stagger = 48
    const val Route = 300
    const val RouteFade = 90
    val Emphasized = CubicBezierEasing(.2f, 0f, 0f, 1f)
    val Accelerate = CubicBezierEasing(.3f, 0f, .8f, .15f)
    val Press = spring<Float>(dampingRatio = .6f, stiffness = 400f)
    val Settle = spring<Float>(dampingRatio = .8f, stiffness = 200f)
}

internal val LocalTabEntrance = staticCompositionLocalOf { false }
internal val LocalPolishMotion = staticCompositionLocalOf { true }
internal fun motionMillis(duration: Int, enabled: Boolean): Int = if (enabled) duration else 0
internal fun allowsMotion(animatorScale: Float, transitionScale: Float): Boolean =
    animatorScale > 0f && transitionScale > 0f

@Composable
internal fun PolishMotionProvider(content: @Composable () -> Unit) {
    val resolver = LocalContext.current.contentResolver
    val enabled by remember(resolver) { observeMotion(resolver) }.collectAsState(initial = false)
    CompositionLocalProvider(LocalPolishMotion provides enabled, content = content)
}

private fun observeMotion(resolver: ContentResolver) = callbackFlow {
    val keys = listOf(Settings.Global.ANIMATOR_DURATION_SCALE, Settings.Global.TRANSITION_ANIMATION_SCALE)
    val observer = object : ContentObserver(Handler(Looper.getMainLooper())) {
        override fun onChange(selfChange: Boolean) {
            launch(Dispatchers.IO) {
                trySend(allowsMotion(
                    Settings.Global.getFloat(resolver, keys[0], 1f),
                    Settings.Global.getFloat(resolver, keys[1], 1f)
                ))
            }
        }
    }
    keys.forEach { resolver.registerContentObserver(Settings.Global.getUriFor(it), false, observer) }
    observer.onChange(false)
    awaitClose { resolver.unregisterContentObserver(observer) }
}.distinctUntilChanged().flowOn(Dispatchers.IO)

@Composable
internal fun Modifier.pressScale(source: MutableInteractionSource): Modifier {
    val down by source.collectIsPressedAsState()
    val enabled = LocalPolishMotion.current
    val scale = animateFloatAsState(if (down && enabled) .97f else 1f,
        if (!enabled) snap() else if (down) Motion.Press else Motion.Settle, label = "press")
    return graphicsLayer { scaleX = scale.value; scaleY = scale.value }
}

@Composable
internal fun Modifier.entrance(index: Int): Modifier {
    if (!LocalPolishMotion.current || !LocalTabEntrance.current) return this
    var shown by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { shown = true }
    val progress = animateFloatAsState(if (shown) 1f else 0f,
        tween(Motion.Base, delayMillis = Motion.Route + index.coerceAtMost(6) * Motion.Stagger,
            easing = Motion.Emphasized), label = "tab entrance")
    return graphicsLayer { alpha = progress.value; translationY = 10 * density * (1 - progress.value) }
}

@Composable
internal fun rememberLightHaptic(): () -> Unit {
    val view = LocalView.current
    val feedback = LocalHapticFeedback.current
    return remember(view, feedback) {
        { if (view.isHapticFeedbackEnabled) feedback.performHapticFeedback(HapticFeedbackType.TextHandleMove) }
    }
}
