package com.reminders.app.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import com.reminders.app.ui.theme.isStitchDarkTheme
import com.kyant.backdrop.Backdrop
import com.kyant.backdrop.drawBackdrop
import com.kyant.backdrop.effects.blur
import com.kyant.backdrop.effects.lens
import com.kyant.backdrop.effects.vibrancy
import com.kyant.backdrop.highlight.Highlight

/**
 * Floating glass navigation dock — visual recreation of the Figma Make reference
 * «Стеклянные напоминания» (dock tokens taken from its export).
 *
 * Reference dock spec (Figma Make export, `--dock-*` tokens + `<nav>` markup):
 *  - shape: one full-width pill (rounded-full) with 16px side insets, 5px inner
 *        padding and a 1px rim (--rim: #ffffffca light / #eee2ff4a dark);
 *  - fill: --dock-fill = a radial sheen at 38% 0% over a 168° vertical gradient
 *        (#fffc → #f7f3ff68 → #fffc light, #473950ed → #32233fd4 → #473052eb
 *        dark) behind a small backdrop blur + saturation boost;
 *  - shadow: --dock-shadow = inset specular top/bottom + a soft violet-tinted
 *        ambient drop shadow (0 2px 7px #27173b18, 0 14px 32px #3d2b5c37);
 *  - cells: three equal destinations, icon-only (no labels); the active cell sits
 *        on a --selection wash (#633d9f19 light / #d7b1ff2b dark) with an inset
 *        top highlight, its icon in the accent colour; inactive icons use the
 *        full ink colour for contrast over scrolling content;
 *  - motion: press scale 0.95 on the Stitch 120 ms state-change curve.
 *
 * [backdrop] (the app-wide Liquid Glass backdrop wired by AppRoot) gives the dock a
 * live hardware backdrop blur and lens refraction, so the glass survives scrolling.
 *
 * Scope: this file owns the dock's appearance only — no navigation logic, routes,
 * props or handlers are changed here.
 */
/** Geometry of the dock, shared by the container and its cells. */
private val dockCellWidth = 62.dp
private val dockCellHeight = 50.dp
private val dockInnerPadding = 5.dp
private val dockCellGap = 4.dp

@Composable
fun LiquidBottomNavigation(
    selected: String,
    onHome: () -> Unit,
    onAdd: () -> Unit,
    onSettings: () -> Unit,
    backdrop: Backdrop? = null,
    modifier: Modifier = Modifier
) {
    val dark = isStitchDarkTheme()
    val dockShape = RoundedCornerShape(9999.dp)

    // --dock-fill: translucent glass body. Kept sheerer than the Figma export so
    // the scrolled content stays readable through the dock (true glassmorphism).
    val dockBrush = if (dark) {
        Brush.verticalGradient(
            listOf(
                Color(0x994A3F5E),
                Color(0x8C32233F),
                Color(0x99473052)
            )
        )
    } else {
        Brush.verticalGradient(
            listOf(
                Color.White.copy(alpha = 0.78f),
                Color(0x8AE5DEFF),
                Color.White.copy(alpha = 0.72f)
            )
        )
    }
    // --rim: 1px hairline that keeps the pill contour legible on any backdrop.
    val dockBorder = if (dark) Color(0x4AEEE2FF) else Color(0xCAFFFFFF)
    // --dock-shadow ambient colour: soft violet lift instead of pure black.
    val dockShadow = if (dark) Color(0x990C0618) else Color(0x373D2B5C)
    // Specular top edge (inset 0 1px 0 #fff7 / #f7e9ff72 in the reference).
    val dockSheen = if (dark) Color.White.copy(alpha = 0.22f) else Color.White.copy(alpha = 0.62f)

    Box(modifier = modifier) {
        Box(
            Modifier
                .shadow(
                    elevation = 16.dp,
                    shape = dockShape,
                    clip = false,
                    ambientColor = dockShadow,
                    spotColor = dockShadow
                )
                .then(
                    if (backdrop != null) {
                        // Real Liquid Glass: sample the recorded app backdrop (wallpaper
                        // + scrolling content) with vibrancy, blur and lens refraction,
                        // then tint the glass body with the dock gradient.
                        Modifier.drawBackdrop(
                            backdrop = backdrop,
                            shape = { dockShape },
                            effects = {
                                vibrancy()
                                blur(18.dp.toPx())
                                lens(20.dp.toPx(), 24.dp.toPx())
                            },
                            highlight = { Highlight.Default },
                            shadow = null,
                            onDrawSurface = { drawRect(brush = dockBrush) }
                        )
                    } else {
                        Modifier.clip(dockShape)
                    }
                )
                .border(1.dp, dockBorder, dockShape)
        ) {
            // Inset specular highlight along the top rim (the reference's ::after
            // inset shadow), faded out quickly so it reads as a glass bevel.
            Box(
                Modifier
                    .matchParentSize()
                    .background(
                        Brush.linearGradient(
                            0f to dockSheen,
                            0.28f to Color.Transparent,
                            1f to Color.Transparent,
                            start = Offset.Zero,
                            end = Offset.Infinite
                        )
                    )
            )
            Row(
                modifier = Modifier.padding(
                    horizontal = dockInnerPadding,
                    vertical = dockInnerPadding
                ),
                horizontalArrangement = Arrangement.spacedBy(dockCellGap),
                verticalAlignment = Alignment.CenterVertically
            ) {
                DockCell(
                    modifier = Modifier
                        .size(width = dockCellWidth, height = dockCellHeight),
                    selected = selected == "main",
                    onClick = onHome,
                    icon = Icons.Outlined.Home,
                    iconSize = 22.dp
                )
                DockCell(
                    modifier = Modifier
                        .size(width = dockCellWidth, height = dockCellHeight),
                    selected = false,
                    onClick = onAdd,
                    icon = Icons.Outlined.Add,
                    iconSize = 26.dp,
                    accent = true
                )
                DockCell(
                    modifier = Modifier
                        .size(width = dockCellWidth, height = dockCellHeight),
                    selected = selected == "settings",
                    onClick = onSettings,
                    icon = Icons.Outlined.Settings,
                    iconSize = 22.dp
                )
            }
        }
    }
}

@Composable
private fun DockCell(
    modifier: Modifier = Modifier,
    selected: Boolean,
    onClick: () -> Unit,
    icon: ImageVector,
    iconSize: androidx.compose.ui.unit.Dp,
    accent: Boolean = false
) {
    val dark = isStitchDarkTheme()
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    // --selection wash fades in/out on the Stitch state-change curve.
    val selectionAlpha by animateFloatAsState(
        targetValue = if (selected) 1f else 0f,
        animationSpec = tween(
            durationMillis = com.reminders.app.ui.theme.StitchMotion.StateChangeMs,
            easing = com.reminders.app.ui.theme.StitchMotion.StateChange
        ),
        label = "dock selection"
    )
    // active:scale-95 from the reference.
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.95f else 1f,
        animationSpec = tween(
            durationMillis = com.reminders.app.ui.theme.StitchMotion.StateChangeMs,
            easing = com.reminders.app.ui.theme.StitchMotion.StateChange
        ),
        label = "dock press"
    )
    // Active and the persistent «+» action carry the accent colour; the remaining
    // destinations use full ink so they stay high-contrast over scrolling content.
    val tint = if (selected || accent) {
        MaterialTheme.colorScheme.primary
    } else {
        MaterialTheme.colorScheme.onSurface
    }
    val wash = if (dark) Color(0x2BD7B1FF) else Color(0x19633D9F)
    val washAlpha = wash.alpha * selectionAlpha

    Box(
        modifier = modifier.graphicsLayer {
            scaleX = scale
            scaleY = scale
        },
        contentAlignment = Alignment.Center
    ) {
        if (washAlpha > 0.001f) {
            Box(
                Modifier
                    .matchParentSize()
                    .clip(CircleShape)
                    .background(wash.copy(alpha = washAlpha))
            )
        }
        Box(
            Modifier
                .matchParentSize()
                .clickable(
                    interactionSource = interaction,
                    indication = null,
                    onClick = onClick
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = tint,
                modifier = Modifier.size(iconSize)
            )
        }
    }
}
