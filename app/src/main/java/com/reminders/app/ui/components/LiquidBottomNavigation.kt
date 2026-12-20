package com.reminders.app.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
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
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Settings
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
import com.reminders.app.ui.theme.isStitchDarkTheme
import dev.chrisbanes.haze.HazeInput
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.blur.HazeBlurStyle
import dev.chrisbanes.haze.blur.hazeBlur

/**
 * Google Stitch floating Liquid Glass navigation dock.
 *
 * CSS reference:
 *  - .liquid-glass-dock      blur 32px saturate 200%; 180° gradient
 *                            light α .56→.28, dark α .15→.05; border α .88/.28;
 *                            shadow 0 18px 40px -8px + violet glow.
 *  - .liquid-glass-pill-active  light: 180° white α .86 → #E5DEFF α .72;
 *                            dark: rgba(200,191,255,.30) → rgba(91,63,217,.34),
 *                            border α .34.
 *  - Buttons: 48px circles, gap 8px, container padding 4px, active:scale-95.
 *
 * When [hazeState] is provided (AppRoot wires it to the NavHost content marked
 * with `hazeSource`), the dock gets a live hardware backdrop blur (Haze 2)
 * instead of relying on the gradient alone — the real «liquid glass» effect.
 */
private val dockBlurStyle = HazeBlurStyle {
    blurRadius(24.dp)
    noiseFactor(0f)
    backgroundColor(androidx.compose.ui.graphics.Color.Transparent)
}

@Composable
fun LiquidBottomNavigation(
    selected: String,
    onHome: () -> Unit,
    onAdd: () -> Unit,
    onSettings: () -> Unit,
    hazeState: HazeState? = null,
    modifier: Modifier = Modifier
) {
    val dark = isStitchDarkTheme()
    val shape = CircleShape // full pill for the whole dock
    val dockShape = RoundedCornerShape(9999.dp)

    val dockBrush = Brush.verticalGradient(
        colors = if (dark) {
            listOf(Color.White.copy(alpha = 0.15f), Color.White.copy(alpha = 0.05f))
        } else {
            listOf(Color.White.copy(alpha = 0.56f), Color.White.copy(alpha = 0.28f))
        }
    )
    val dockBorder = if (dark) Color.White.copy(alpha = 0.28f) else Color.White.copy(alpha = 0.88f)
    val dockShadow = if (dark) Color.Black.copy(alpha = 0.58f) else Color(0x2E1C1A23)
    val dockGlow = if (dark) Color(0x385B3FD9) else Color(0x14431DC1)

    Box(
        modifier = modifier
            .clip(dockShape)
            .then(
                if (hazeState != null) {
                    Modifier.hazeBlur(input = HazeInput.Sources(hazeState), style = dockBlurStyle)
                } else Modifier
            )
            .background(dockBrush)
            .border(1.dp, dockBorder, dockShape)
            .padding(horizontal = 4.dp, vertical = 4.dp)
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            LiquidNavAction("main", selected, onHome, Icons.Filled.Home, Icons.Outlined.Home)
            LiquidNavAction("add", selected, onAdd, Icons.Filled.Add, Icons.Outlined.Add)
            LiquidNavAction("settings", selected, onSettings, Icons.Filled.Settings, Icons.Outlined.Settings)
        }
    }
}

@Composable
private fun RowScope.LiquidNavAction(
    route: String,
    selected: String,
    onClick: () -> Unit,
    filledIcon: androidx.compose.ui.graphics.vector.ImageVector,
    outlinedIcon: androidx.compose.ui.graphics.vector.ImageVector
) {
    val dark = isStitchDarkTheme()
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val selectedNow = route == selected
    // Stitch active:scale-95 over the 120ms state-change curve.
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.95f else 1f,
        animationSpec = androidx.compose.animation.core.tween(
            durationMillis = 120,
            easing = com.reminders.app.ui.theme.StitchMotion.StateChange
        ),
        label = "liquid nav press"
    )
    val activeBrush = if (dark) {
        Brush.verticalGradient(
            listOf(Color(0x4DC8BFFF), Color(0x575B3FD9))
        )
    } else {
        Brush.verticalGradient(
            listOf(Color.White.copy(alpha = 0.86f), Color(0xB8E5DEFF))
        )
    }
    val activeBorder = if (dark) Color.White.copy(alpha = 0.34f) else Color.Transparent
    val activeShadow = if (dark) Color(0x595B3FD9) else Color(0x29431DC1)

    Box(
        modifier = Modifier
            .size(48.dp)
            .scaleCompat(scale)
            .clip(CircleShape)
            .then(
                if (selectedNow) {
                    Modifier
                        .background(activeBrush)
                        .border(1.dp, activeBorder, CircleShape)
                } else Modifier
            )
            .clickable(interactionSource = interaction, indication = null, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = if (selectedNow) filledIcon else outlinedIcon,
            contentDescription = null,
            tint = if (selectedNow) {
                if (dark) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.primary
            } else {
                MaterialTheme.colorScheme.onSurfaceVariant
            }
        )
    }
}

private fun Modifier.scaleCompat(scale: Float): Modifier =
    graphicsLayer { scaleX = scale; scaleY = scale }