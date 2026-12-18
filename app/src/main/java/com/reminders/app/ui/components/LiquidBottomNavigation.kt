package com.reminders.app.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.unit.dp
import androidx.compose.ui.graphics.graphicsLayer

/**
 * One continuous floating-island material. The layered fill, edge highlight,
 * inset tint and shadow are deliberately applied to the whole object, not to
 * individual buttons. This mirrors the ColorOS floating-island reference and
 * keeps the Liquid Glass treatment limited to navigation.
 */
@Composable
fun LiquidBottomNavigation(
    selected: String,
    onHome: () -> Unit,
    onAdd: () -> Unit,
    onSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    val dark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val shape = RoundedCornerShape(38.dp)
    val surface = MaterialTheme.colorScheme.surface

    Box(
        modifier = modifier
            .shadow(18.dp, shape, clip = false)
            .clip(shape)
            .background(
                Brush.verticalGradient(
                    listOf(
                        Color.White.copy(alpha = if (dark) 0.18f else 0.78f),
                        surface.copy(alpha = if (dark) 0.66f else 0.84f),
                        MaterialTheme.colorScheme.primary.copy(alpha = if (dark) 0.10f else 0.035f)
                    )
                )
            )
            .border(
                width = 1.dp,
                brush = Brush.verticalGradient(
                    listOf(
                        Color.White.copy(alpha = if (dark) 0.48f else 0.92f),
                        Color.White.copy(alpha = if (dark) 0.10f else 0.38f)
                    )
                ),
                shape = shape
            )
            .padding(horizontal = 14.dp, vertical = 10.dp)
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            LiquidNavAction("main", selected, onHome, Icons.Filled.Home)
            LiquidNavAction("add", selected, onAdd, Icons.Filled.Add)
            LiquidNavAction("settings", selected, onSettings, Icons.Filled.Settings)
        }
    }
}

@Composable
private fun RowScope.LiquidNavAction(
    route: String,
    selected: String,
    onClick: () -> Unit,
    icon: androidx.compose.ui.graphics.vector.ImageVector
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val selectedNow = route == selected
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.88f else 1f,
        animationSpec = spring(dampingRatio = 0.68f, stiffness = 700f),
        label = "liquid nav press"
    )
    val lensAlpha by animateFloatAsState(
        targetValue = if (selectedNow) 1f else 0f,
        animationSpec = spring(dampingRatio = 0.82f, stiffness = 520f),
        label = "liquid nav lens"
    )
    val lensColor by animateColorAsState(
        targetValue = if (selectedNow) MaterialTheme.colorScheme.primary.copy(alpha = 0.16f) else Color.Transparent,
        animationSpec = spring(dampingRatio = 0.82f, stiffness = 520f),
        label = "liquid nav tint"
    )
    Box(
        modifier = Modifier
            .size(52.dp)
            .scaleCompat(scale)
            .clip(CircleShape)
            // Preserve the material alpha; copying alpha=1 here turns the lens
            // into an opaque purple disk and hides the icon (the previous bug).
            .background(lensColor)
            .border(
                width = 1.dp,
                color = Color.White.copy(alpha = 0.10f * lensAlpha),
                shape = CircleShape
            )
            .clickable(interactionSource = interaction, indication = null, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (selectedNow) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

private fun Modifier.scaleCompat(scale: Float): Modifier =
    graphicsLayer { scaleX = scale; scaleY = scale }
