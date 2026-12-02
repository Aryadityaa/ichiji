package com.kirito.ichiji.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val LightColorScheme = lightColorScheme(
    primary = Color(0xFF365E54),
    tertiary = Color(0xFF80503A),
    background = Color(0xFFF1F5EE),
    onBackground = Color(0xFF1D2824),
    surface = Color(0xFFFAFCF7),
    onSurface = Color(0xFF1D2824),
    onSurfaceVariant = Color(0xFF404D47)
)

private val DarkColorScheme = darkColorScheme(
    primary = Color(0xFFA5D1C3),
    tertiary = Color(0xFFF4B698),
    background = Color(0xFF111D1A),
    onBackground = Color(0xFFE3EDE7),
    surface = Color(0xFF1A2824),
    onSurface = Color(0xFFE3EDE7),
    onSurfaceVariant = Color(0xFFC0CEC7)
)

@Composable
fun IchijiTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme,
        typography = Typography,
        content = content
    )
}
