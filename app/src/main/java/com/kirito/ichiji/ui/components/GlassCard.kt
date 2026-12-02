package com.kirito.ichiji.ui.components

import android.os.Build
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ProvideTextStyle
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.kirito.ichiji.ui.theme.LocalBackdropSize
import com.kirito.ichiji.ui.theme.drawIchijiBackdrop

@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(24.dp),
    onClickLabel: String? = null,
    onClick: (() -> Unit)? = null,
    blurBackdrop: Boolean = true,
    content: @Composable BoxScope.() -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val shape = RoundedCornerShape(28.dp)
    val backdropSize = LocalBackdropSize.current
    val origin = remember { mutableStateOf(Offset.Zero) }
    val interaction = if (onClick != null) {
        Modifier.clickable(onClickLabel = onClickLabel, role = Role.Button, onClick = onClick)
    } else {
        Modifier
    }

    Box(
        modifier = modifier
            .shadow(4.dp, shape)
            .clip(shape)
            .border(1.dp, colors.primary.copy(alpha = 0.25f), shape)
            .then(interaction)
    ) {
        if (blurBackdrop && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && backdropSize != null) {
            Canvas(
                Modifier.matchParentSize()
                    .onGloballyPositioned { origin.value = it.positionInRoot() }
                    .blur(28.dp)
            ) {
                // Draw the matching region of the theme backdrop on its own blur layer.
                val scene = backdropSize.value
                drawIchijiBackdrop(
                    Size(scene.width.toFloat(), scene.height.toFloat()),
                    origin.value,
                    colors.background,
                    colors.primary,
                    colors.tertiary
                )
            }
        }
        Box(
            Modifier.matchParentSize().background(
                Brush.linearGradient(
                    listOf(colors.surface.copy(alpha = 0.88f), colors.surface.copy(alpha = 0.54f))
                )
            )
        )
        CompositionLocalProvider(LocalContentColor provides colors.onSurface) {
            ProvideTextStyle(MaterialTheme.typography.bodyLarge) {
                Box(modifier = Modifier.padding(contentPadding), content = content)
            }
        }
    }
}
