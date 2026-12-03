package com.kirito.ichiji.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.runtime.getValue
import com.kirito.ichiji.ui.motion.LocalPolishMotion
import com.kirito.ichiji.ui.motion.Motion
import com.kirito.ichiji.ui.motion.motionMillis
import com.kirito.ichiji.ui.motion.PolishMotionProvider
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Surface
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

internal data class Pastels(val mint: Color, val sky: Color, val pink: Color, val lavender: Color, val green: Color)

private val lightPastels = Pastels(Color(0xFFC7F0E2), Color(0xFFD1ECF8), Color(0xFFFBDCE7), Color(0xFFE9E1F6), Color(0xFFD1F2D0))
private val darkPastels = Pastels(Color(0xFF29423C), Color(0xFF2C4050), Color(0xFF4A3441), Color(0xFF403950), Color(0xFF334432))
private val localPastels = staticCompositionLocalOf { lightPastels }

internal val pastels: Pastels
    @Composable get() = localPastels.current

private val light = lightColorScheme(
    primary = Color(0xFF151515), onPrimary = Color.White,
    background = Color(0xFFFAF6F3), onBackground = Color(0xFF171717),
    surface = Color.White, onSurface = Color(0xFF171717),
    onSurfaceVariant = Color(0xFF514C49), surfaceVariant = Color(0xFFF4F0EF),
    tertiary = Color(0xFF287668),
    secondaryContainer = lightPastels.mint, onSecondaryContainer = Color(0xFF171717)
)
private val dark = darkColorScheme(
    primary = Color(0xFFF3EAE5), onPrimary = Color(0xFF171717),
    background = Color(0xFF1B181A), onBackground = Color(0xFFF8EFF1),
    surface = Color(0xFF30292D), onSurface = Color(0xFFF8EFF1),
    onSurfaceVariant = Color(0xFFD6C9CC), surfaceVariant = Color(0xFF393236),
    tertiary = Color(0xFF8CD5BE),
    secondaryContainer = darkPastels.mint, onSecondaryContainer = Color(0xFFF8EFF1)
)

@Composable
fun IchijiTheme(darkTheme: Boolean = isSystemInDarkTheme(), content: @Composable () -> Unit) {
    PolishMotionProvider {
        val target = if (darkTheme) dark else light
        val targetAccents = if (darkTheme) darkPastels else lightPastels
        val palette = target.copy(
            primary = themeColor(target.primary), onPrimary = themeColor(target.onPrimary),
            background = themeColor(target.background), onBackground = themeColor(target.onBackground),
            surface = themeColor(target.surface), onSurface = themeColor(target.onSurface),
            onSurfaceVariant = themeColor(target.onSurfaceVariant), surfaceVariant = themeColor(target.surfaceVariant),
            tertiary = themeColor(target.tertiary), secondaryContainer = themeColor(target.secondaryContainer),
            onSecondaryContainer = themeColor(target.onSecondaryContainer),
            outline = themeColor(target.outline), outlineVariant = themeColor(target.outlineVariant)
        )
        val accents = Pastels(
            themeColor(targetAccents.mint), themeColor(targetAccents.sky), themeColor(targetAccents.pink),
            themeColor(targetAccents.lavender), themeColor(targetAccents.green)
        )
        MaterialTheme(
            colorScheme = palette, typography = Typography,
            shapes = Shapes(medium = RoundedCornerShape(24.dp), large = RoundedCornerShape(24.dp))
        ) {
            CompositionLocalProvider(localPastels provides accents) {
                Surface(color = palette.background, content = content)
            }
        }
    }
}

@Composable
private fun themeColor(target: Color): Color {
    val color by animateColorAsState(target,
        tween(motionMillis(Motion.Fast, LocalPolishMotion.current), easing = Motion.Emphasized), label = "theme")
    return color
}
