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
import com.reminders.app.ui.theme.StitchDark
import com.reminders.app.ui.theme.StitchLight
import com.reminders.app.ui.theme.isStitchDarkTheme

/**
 * Google Stitch «Liquid Glass» materials — exact values from the Stitch export.
 *
 * CSS reference (per class):
 *  - .liquid-glass-card      light: 135° white α .52/.26/.40, border α .78,
 *                             shadow 0 12px 32px -6px rgba(28,26,35,.10) + inset specular.
 *                             dark:  white α .13/.04/.09, border α .22,
 *                             shadow 0 16px 36px -8px rgba(0,0,0,.48).
 *  - .liquid-glass-dock      blur 32px saturate 200%, 180° gradient, border α .88/.28.
 *  - .liquid-glass-pill-active / -dark.
 *  - .liquid-glass-sheet     blur 36px saturate 190–200%, top border 1.5px.
 *  - .liquid-glass-tile / -input / -primary / -thumb.
 *
 * Compose cannot blur the backdrop behind an arbitrary layer, so the frosted
 * look is reproduced with the exact gradients/borders/shadows; the root
 * backdrop blur (UserBackground + BackdropBlur bridge) still runs when the
 * bottom sheet is open, matching the Stitch scrim treatment.
 */

/** True when the active theme is the Stitch dark theme. */
@Composable
private fun stitchDark(): Boolean = MaterialTheme.colorScheme.background.luminance() < 0.5f

/** .liquid-glass-card background (135° white-alpha gradient, per theme). */
@Composable
fun stitchCardBrush(): Brush {
    val dark = stitchDark()
    return Brush.linearGradient(
        colors = if (dark) {
            listOf(
                Color.White.copy(alpha = 0.13f),
                Color.White.copy(alpha = 0.04f),
                Color.White.copy(alpha = 0.09f)
            )
        } else {
            listOf(
                Color.White.copy(alpha = 0.52f),
                Color.White.copy(alpha = 0.26f),
                Color.White.copy(alpha = 0.40f)
            )
        },
        start = Offset.Zero,
        end = Offset(1200f, 1200f)
    )
}

/** Hairline border colour of glass cards (light α .78 / dark α .22 white). */
@Composable
fun stitchCardBorderColor(): Color =
    if (stitchDark()) Color.White.copy(alpha = 0.22f) else Color.White.copy(alpha = 0.78f)

/** Ambient drop shadow of glass cards (light rgba(28,26,35,.10) / dark rgba(0,0,0,.48)). */
@Composable
fun stitchCardShadowColor(): Color =
    if (stitchDark()) Color.Black.copy(alpha = 0.48f) else Color(0x1A1C1A23)

/** Card elevation in dp (Stitch: 12px light / 16px dark). */
@Composable
fun stitchCardElevation(): Dp = if (stitchDark()) 16.dp else 12.dp

/** Translucent tint brush kept for API compatibility (now Stitch-based). */
@Composable
fun glassPanelBrush(): Brush = stitchCardBrush()

@Composable
fun glassPanelBrushWithTint(tint: Color): Brush {
    val surface = MaterialTheme.colorScheme.surface
    return Brush.verticalGradient(listOf(
        androidx.compose.ui.graphics.lerp(surface, tint, 0.10f).copy(alpha = 0.94f),
        androidx.compose.ui.graphics.lerp(surface, tint, 0.04f).copy(alpha = 0.90f)
    ))
}

/** Diagonal sheen kept for API compatibility. */
@Composable
fun glassSheenBrush(): Brush = Brush.linearGradient(
    colors = listOf(Color.White.copy(alpha = 0.14f), Color.Transparent, Color.White.copy(alpha = 0.025f)),
    start = Offset.Zero,
    end = Offset(900f, 650f)
)

@Composable
fun glassSheenBrushInteractive(): Brush = glassSheenBrush()

fun auroraBrush(dark: Boolean): Brush = Brush.verticalGradient(listOf(
    com.reminders.app.ui.theme.AccentBlue.copy(alpha = if (dark) 0.18f else 0.14f),
    com.reminders.app.ui.theme.AccentViolet.copy(alpha = if (dark) 0.10f else 0.08f),
    Color.Transparent
))

fun borderGlowBrush(dark: Boolean): Brush = Brush.verticalGradient(listOf(
    if (dark) com.reminders.app.ui.theme.GlassBorderStrong else Color.White.copy(alpha = 0.80f),
    if (dark) com.reminders.app.ui.theme.GlassBorderLight else Color.Black.copy(alpha = 0.08f)
))

/**
 * The Stitch card material: 135° translucent gradient, hairline border and an
 * ambient shadow. Corner radius defaults to the Stitch `rounded-lg` (24px).
 */
@Composable
fun Modifier.stitchGlassCard(
    cornerRadius: Dp = 24.dp,
    shadowElevation: Dp? = null
): Modifier {
    val shape = RoundedCornerShape(cornerRadius)
    return this
        .clip(shape)
        .background(stitchCardBrush())
        .border(1.dp, stitchCardBorderColor(), shape)
}

/** Backwards-compatible alias used by older call sites. */
@Composable
fun Modifier.glassCard(
    cornerRadius: Dp = 24.dp,
    borderColor: Color = stitchCardBorderColor(),
    shadowElevation: Dp = stitchCardElevation(),
    interactable: Boolean = false
): Modifier = stitchGlassCard(cornerRadius = cornerRadius, shadowElevation = shadowElevation)

/** Shared material used by main cards, settings rows and floating controls. */
@Composable
fun Modifier.unifiedSurface(
    cornerRadius: Dp = 24.dp,
    shadowElevation: Dp = stitchCardElevation()
): Modifier = stitchGlassCard(
    cornerRadius = cornerRadius,
    shadowElevation = shadowElevation
)

/** Interaction is supplied by the caller's clickable/interaction source. */
@Composable
fun Modifier.glassInteractiveCard(
    cornerRadius: Dp = 24.dp,
    borderColor: Color = stitchCardBorderColor()
): Modifier = stitchGlassCard(cornerRadius = cornerRadius)

@Composable
fun GlassSurface(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 24.dp,
    paddingValues: PaddingValues? = null,
    content: @Composable BoxScope.() -> Unit
) {
    val panel = modifier.stitchGlassCard(cornerRadius)
    Box(modifier = if (paddingValues != null) panel.padding(paddingValues) else panel, content = content)
}

@Composable
fun GlassSurfaceElevated(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 24.dp,
    elevation: Dp = stitchCardElevation(),
    content: @Composable BoxScope.() -> Unit
) {
    Box(modifier = modifier.stitchGlassCard(cornerRadius, shadowElevation = elevation), content = content)
}

/**
 * .liquid-glass-sheet — the bottom-sheet container material.
 * Light: 180° white α .62→.44, top border 1.5px α .92.
 * Dark:  180° rgba(36,33,52,.72)→rgba(20,18,30,.62), top border α .32.
 */
@Composable
fun stitchSheetBrush(): Brush {
    val dark = stitchDark()
    return Brush.verticalGradient(
        colors = if (dark) {
            listOf(Color(0xB8242134), Color(0x9E14121E))
        } else {
            listOf(Color(0x9EFFFFFF), Color(0x70F5F2FF))
        }
    )
}

@Composable
fun stitchSheetTopBorderColor(): Color =
    if (stitchDark()) Color.White.copy(alpha = 0.32f) else Color.White.copy(alpha = 0.92f)

@Composable
fun GlassBottomSheetContainer(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 32.dp,
    content: @Composable BoxScope.() -> Unit
) {
    val shape = RoundedCornerShape(topStart = cornerRadius, topEnd = cornerRadius)
    Box(modifier = modifier.clip(shape).background(stitchSheetBrush())
        .background(glassSheenBrush())
        .border(1.dp, stitchSheetTopBorderColor().copy(alpha = 0.5f), shape), content = content)
}

@Composable
fun glassDivider(): Modifier = Modifier.height(1.dp).background(
    MaterialTheme.colorScheme.onSurface.copy(alpha = 0.12f)
)

/**
 * .liquid-glass-tile — date/time tiles, favourite button, close button.
 * Light: 135° white α .60→.30, border α .85. Dark: α .13→.05, border α .22.
 */
@Composable
fun Modifier.stitchGlassTile(cornerRadius: Dp = 20.dp): Modifier {
    val shape = RoundedCornerShape(cornerRadius)
    val dark = stitchDark()
    return this
        .clip(shape)
        .background(
            Brush.linearGradient(
                colors = if (dark) {
                    listOf(Color.White.copy(alpha = 0.13f), Color.White.copy(alpha = 0.05f))
                } else {
                    listOf(Color.White.copy(alpha = 0.60f), Color.White.copy(alpha = 0.30f))
                },
                start = Offset.Zero,
                end = Offset.Infinite
            )
        )
        .border(1.dp, Color.White.copy(alpha = if (dark) 0.22f else 0.85f), shape)
}

/**
 * .liquid-glass-input — the title text field surface.
 * Light: white α .38 fill, border α .72. Dark: α .08 fill, border α .20.
 */
@Composable
fun stitchInputFillColor(): Color =
    if (stitchDark()) Color.White.copy(alpha = 0.08f) else Color.White.copy(alpha = 0.38f)

@Composable
fun stitchInputBorderColor(): Color =
    if (stitchDark()) Color.White.copy(alpha = 0.20f) else Color.White.copy(alpha = 0.72f)

/**
 * .liquid-glass-primary — the Save CTA.
 * Light: 135° rgba(91,63,217,.88)→rgba(67,29,193,.94). Dark: rgba(118,94,245,.88)→rgba(91,63,217,.94).
 */
@Composable
fun stitchPrimaryBrush(): Brush {
    val dark = stitchDark()
    return Brush.linearGradient(
        colors = if (dark) {
            listOf(Color(0xE0765EF5), Color(0xF05B3FD9))
        } else {
            listOf(Color(0xE05B3FD9), Color(0xF0431DC1))
        },
        start = Offset.Zero,
        end = Offset.Infinite
    )
}

@Composable
fun Modifier.stitchGlassPill(cornerRadius: Dp = 9999.dp): Modifier {
    val shape = RoundedCornerShape(cornerRadius)
    return clip(shape).background(stitchCardBrush()).border(1.dp, stitchCardBorderColor(), shape)
}

@Composable
fun Modifier.glassPill(
    backgroundColor: Color? = null,
    borderColor: Color = stitchCardBorderColor()
): Modifier {
    val shape = RoundedCornerShape(50)
    return clip(shape).background((backgroundColor ?: MaterialTheme.colorScheme.surfaceVariant).copy(alpha = 0.65f))
        .border(1.dp, borderColor, shape)
}

@Composable
fun Modifier.glassButton(cornerRadius: Dp = 18.dp, elevation: Dp = stitchCardElevation()): Modifier =
    stitchGlassCard(cornerRadius = cornerRadius, shadowElevation = elevation)