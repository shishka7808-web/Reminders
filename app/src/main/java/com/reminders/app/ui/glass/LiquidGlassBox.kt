package com.reminders.app.ui.glass

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.reminders.app.ui.components.stitchGlassCard

/**
 * Restrained translucent surface for floating controls (rows, banners, empty
 * states). Now renders the Google Stitch `.liquid-glass-card` material.
 *
 * `spec`/`bezel` parameters are kept for API compatibility; the Stitch card
 * material does not use refraction optics.
 */
@Composable
fun LiquidGlassBox(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 24.dp,
    spec: Float = 0.55f,
    bezel: Dp = 22.dp,
    content: @Composable BoxScope.() -> Unit
) {
    Box(modifier = modifier.stitchGlassCard(cornerRadius = cornerRadius), content = content)
}