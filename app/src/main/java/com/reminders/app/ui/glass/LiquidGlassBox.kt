package com.reminders.app.ui.glass

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** Restrained translucent surface for floating controls. The parent is not captured or blurred. */
@Composable
fun LiquidGlassBox(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 28.dp,
    spec: Float = 0.55f,
    bezel: Dp = 22.dp,
    content: @Composable BoxScope.() -> Unit
) {
    val dark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val shape = RoundedCornerShape(cornerRadius)
    val surface = MaterialTheme.colorScheme.surface
    Box(
        modifier = modifier
            .shadow(4.dp, shape, clip = false)
            .clip(shape)
            .background(
                Brush.verticalGradient(
                    listOf(
                        androidx.compose.ui.graphics.lerp(surface, Color.White, if (dark) 0.045f else 0.08f),
                        surface,
                        androidx.compose.ui.graphics.lerp(surface, MaterialTheme.colorScheme.primary, if (dark) 0.025f else 0.01f)
                    )
                )
            )
            .border(0.7.dp, Brush.verticalGradient(listOf(
                Color.White.copy(alpha = if (dark) 0.20f else 0.70f),
                Color.White.copy(alpha = if (dark) 0.06f else 0.18f)
            )), shape),
        content = content
    )
}
