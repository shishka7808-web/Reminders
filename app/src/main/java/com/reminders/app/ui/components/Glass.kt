package com.reminders.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.reminders.app.ui.theme.AccentBlue
import com.reminders.app.ui.theme.AccentViolet
import com.reminders.app.ui.theme.GlassBorderLight
import com.reminders.app.ui.theme.GlassBorderStrong

/** Translucent tint, not a backdrop blur: Compose blur affects only its own layer. */
@Composable
fun glassPanelBrush(): Brush {
    val surface = MaterialTheme.colorScheme.surface
    val dark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    return Brush.verticalGradient(listOf(
        androidx.compose.ui.graphics.lerp(surface, Color.White, if (dark) 0.08f else 0.12f).copy(alpha = if (dark) 0.96f else 0.98f),
        surface.copy(alpha = if (dark) 0.91f else 0.97f),
        androidx.compose.ui.graphics.lerp(surface, AccentViolet, if (dark) 0.04f else 0.02f).copy(alpha = if (dark) 0.94f else 0.98f)
    ))
}

@Composable
fun glassPanelBrushWithTint(tint: Color): Brush {
    val surface = MaterialTheme.colorScheme.surface
    return Brush.verticalGradient(listOf(
        androidx.compose.ui.graphics.lerp(surface, tint, 0.10f).copy(alpha = 0.94f),
        androidx.compose.ui.graphics.lerp(surface, tint, 0.04f).copy(alpha = 0.90f)
    ))
}

@Composable
fun glassSheenBrush(): Brush = Brush.linearGradient(
    colors = listOf(Color.White.copy(alpha = 0.14f), Color.Transparent, Color.White.copy(alpha = 0.025f)),
    start = Offset.Zero,
    end = Offset(900f, 650f)
)

@Composable
fun glassSheenBrushInteractive(): Brush = glassSheenBrush()

fun auroraBrush(dark: Boolean): Brush = Brush.verticalGradient(listOf(
    AccentBlue.copy(alpha = if (dark) 0.18f else 0.14f),
    AccentViolet.copy(alpha = if (dark) 0.10f else 0.08f),
    Color.Transparent
))

fun borderGlowBrush(dark: Boolean): Brush = Brush.verticalGradient(listOf(
    if (dark) GlassBorderStrong else Color.White.copy(alpha = 0.80f),
    if (dark) GlassBorderLight else Color.Black.copy(alpha = 0.08f)
))

@Composable
fun Modifier.glassCard(
    cornerRadius: Dp = 24.dp,
    borderColor: Color = GlassBorderLight,
    shadowElevation: Dp = 8.dp,
    interactable: Boolean = false
): Modifier {
    val shape = RoundedCornerShape(cornerRadius)
    val dark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val edge = Brush.verticalGradient(listOf(
        if (dark) Color.White.copy(alpha = 0.09f) else Color.White.copy(alpha = 0.68f),
        if (dark) borderColor.copy(alpha = 0.45f) else MaterialTheme.colorScheme.primary.copy(alpha = 0.045f)
    ))
    return this.shadow(shadowElevation, shape, clip = false)
        .clip(shape)
        .background(glassPanelBrush())
        .border(0.6.dp, edge, shape)
}

/** Shared material used by main cards, settings rows and floating controls. */
@Composable
fun Modifier.unifiedSurface(
    cornerRadius: Dp = 24.dp,
    shadowElevation: Dp = 4.dp
): Modifier = glassCard(
    cornerRadius = cornerRadius,
    shadowElevation = shadowElevation
)

/** Interaction is supplied by the caller's clickable/interaction source. */
@Composable
fun Modifier.glassInteractiveCard(
    cornerRadius: Dp = 24.dp,
    borderColor: Color = GlassBorderLight
): Modifier = glassCard(cornerRadius, borderColor)

@Composable
fun GlassSurface(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 24.dp,
    paddingValues: PaddingValues? = null,
    content: @Composable BoxScope.() -> Unit
) {
    val panel = modifier.glassCard(cornerRadius)
    Box(modifier = if (paddingValues != null) panel.padding(paddingValues) else panel, content = content)
}

@Composable
fun GlassSurfaceElevated(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 24.dp,
    elevation: Dp = 12.dp,
    content: @Composable BoxScope.() -> Unit
) {
    Box(modifier = modifier.glassCard(cornerRadius, shadowElevation = elevation), content = content)
}

@Composable
fun GlassBottomSheetContainer(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 28.dp,
    content: @Composable BoxScope.() -> Unit
) {
    val shape = RoundedCornerShape(topStart = cornerRadius, topEnd = cornerRadius)
    Box(modifier = modifier.clip(shape).background(glassPanelBrush())
        .background(glassSheenBrush()).border(1.dp, GlassBorderLight, shape), content = content)
}

@Composable
fun glassDivider(): Modifier = Modifier.height(1.dp).background(
    MaterialTheme.colorScheme.onSurface.copy(alpha = 0.12f)
)

@Composable
fun Modifier.glassPill(
    backgroundColor: Color? = null,
    borderColor: Color = GlassBorderLight
): Modifier {
    val shape = RoundedCornerShape(50)
    return clip(shape).background((backgroundColor ?: MaterialTheme.colorScheme.surfaceVariant).copy(alpha = 0.65f))
        .border(1.dp, borderColor, shape)
}

@Composable
fun Modifier.glassButton(cornerRadius: Dp = 18.dp, elevation: Dp = 6.dp): Modifier =
    glassCard(cornerRadius = cornerRadius, shadowElevation = elevation)
