package com.kirito.ichiji.ui.components

import com.kirito.ichiji.ui.motion.*

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.material3.ripple
import androidx.compose.runtime.remember
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp

@Composable
internal fun PastelCard(
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(20.dp),
    onClickLabel: String? = null,
    onClick: (() -> Unit)? = null,
    color: Color = MaterialTheme.colorScheme.surface,
    contentColor: Color = MaterialTheme.colorScheme.onSurface,
    content: @Composable BoxScope.() -> Unit
) {
    val source = remember { MutableInteractionSource() }
    val shell = if (onClick == null) modifier else modifier.pressScale(source)
    Surface(shell, shape = MaterialTheme.shapes.large, color = color, contentColor = contentColor,
        border = BorderStroke(1.dp, contentColor.copy(alpha = .09f)), shadowElevation = 1.dp) {
        val action = if (onClick == null) Modifier else Modifier.clickable(
            interactionSource = source, indication = ripple(), onClickLabel = onClickLabel, role = Role.Button, onClick = onClick)
        Box(action.padding(contentPadding), content = content)
    }
}
