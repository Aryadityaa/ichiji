package com.kirito.ichiji.ui.theme

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.unit.IntSize

private val LightColorScheme = lightColorScheme(
    primary = Color(0xFF365E54),
    onPrimary = Color.White,
    secondaryContainer = Color(0xFFCDE7DB),
    onSecondaryContainer = Color(0xFF17392E),
    tertiary = Color(0xFF80503A),
    background = Color(0xFFF1F5EE),
    onBackground = Color(0xFF1D2824),
    surface = Color(0xFFFAFCF7),
    onSurface = Color(0xFF1D2824),
    onSurfaceVariant = Color(0xFF404D47)
)

private val DarkColorScheme = darkColorScheme(
    primary = Color(0xFFA5D1C3),
    onPrimary = Color(0xFF17392E),
    secondaryContainer = Color(0xFF345249),
    onSecondaryContainer = Color(0xFFF0F9F4),
    tertiary = Color(0xFFF4B698),
    background = Color(0xFF111D1A),
    onBackground = Color(0xFFE3EDE7),
    surface = Color(0xFF1A2824),
    onSurface = Color(0xFFE3EDE7),
    onSurfaceVariant = Color(0xFFC0CEC7)
)

internal val LocalBackdropSize = staticCompositionLocalOf<State<IntSize>?> { null }

@Composable
fun IchijiTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme,
        typography = Typography
    ) {
        val backdropSize = remember { mutableStateOf(IntSize.Zero) }
        val colors = MaterialTheme.colorScheme
        Box(Modifier.fillMaxSize().onSizeChanged { backdropSize.value = it }) {
            Canvas(Modifier.matchParentSize()) {
                drawIchijiBackdrop(size, Offset.Zero, colors.background, colors.primary, colors.tertiary)
            }
            CompositionLocalProvider(LocalBackdropSize provides backdropSize, content = content)
        }
    }
}

internal fun DrawScope.drawIchijiBackdrop(
    sceneSize: Size,
    origin: Offset,
    background: Color,
    primary: Color,
    accent: Color
) {
    drawRect(background)
    val span = sceneSize.maxDimension.coerceAtLeast(1f)
    drawRect(
        Brush.radialGradient(
            listOf(primary.copy(alpha = 0.28f), primary.copy(alpha = 0f)),
            center = Offset(sceneSize.width * 0.08f, sceneSize.height * 0.29f) - origin,
            radius = span * 0.56f
        )
    )
    drawRect(
        Brush.radialGradient(
            listOf(accent.copy(alpha = 0.24f), accent.copy(alpha = 0f)),
            center = Offset(sceneSize.width * 0.94f, sceneSize.height * 0.76f) - origin,
            radius = span * 0.52f
        )
    )
}
