package com.kirito.ichiji.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ProvideTextStyle
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.BlurredEdgeTreatment
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.unit.dp

@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val shape = RoundedCornerShape(32.dp)

    Box(
        modifier = modifier
            .shadow(8.dp, shape)
            .clip(shape)
            .background(colors.surface.copy(alpha = 0.7f))
            .border(1.dp, colors.primary.copy(alpha = 0.25f), shape)
    ) {
        Canvas(
            modifier = Modifier
                .matchParentSize()
                .blur(24.dp, BlurredEdgeTreatment.Unbounded)
        ) {
            // The radial gradient stays soft on devices where Compose blur is unavailable.
            drawRect(
                brush = Brush.radialGradient(
                    colors = listOf(
                        colors.primary.copy(alpha = 0.23f),
                        colors.tertiary.copy(alpha = 0.12f),
                        colors.tertiary.copy(alpha = 0f)
                    ),
                    center = Offset(size.width * 0.24f, size.height * 0.2f),
                    radius = size.maxDimension * 0.8f
                )
            )
        }
        CompositionLocalProvider(LocalContentColor provides colors.onSurface) {
            ProvideTextStyle(MaterialTheme.typography.bodyLarge) {
                Box(modifier = Modifier.padding(24.dp), content = content)
            }
        }
    }
}
