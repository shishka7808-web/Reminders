package com.reminders.app.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.reminders.app.ui.theme.StitchMotion
import com.reminders.app.ui.theme.isStitchDarkTheme

/**
 * Google Stitch repeat toggle (CSS `.liquid-glass-thumb` + toggle-label
 * component): 56×32 track, 24px thumb, 120ms state-change motion.
 *
 * Light track off: surface-container-highest/70 + container-lowest/80 border.
 * Dark track off: same roles through the colour scheme.
 * On: primary-container track + primary border (JS toggle classes).
 */
@Composable
fun StitchToggle(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val dark = isStitchDarkTheme()
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()

    val trackTarget = if (checked) MaterialTheme.colorScheme.primaryContainer
        else MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.7f)
    val borderTarget = if (checked) MaterialTheme.colorScheme.primary
        else MaterialTheme.colorScheme.surfaceContainerLowest.copy(alpha = 0.8f)
    val trackColor by animateColorTie(trackTarget)
    val borderColor by animateColorTie(borderTarget)
    val thumbColor = if (dark) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.surfaceContainerLowest
    // The thumb travel must be density-independent: 24dp at every screen
    // density, so the thumb sits flush against the track edge when checked.
    val thumbTravelPx = with(LocalDensity.current) { 24.dp.toPx() }
    val thumbOffset by animateFloatAsState(
        targetValue = if (checked) thumbTravelPx else 0f,
        animationSpec = tween(StitchMotion.StateChangeMs, easing = StitchMotion.StateChange),
        label = "stitch toggle thumb"
    )
    val pressScale by animateFloatAsState(
        targetValue = if (pressed) 0.97f else 1f,
        animationSpec = tween(StitchMotion.StateChangeMs, easing = StitchMotion.StateChange),
        label = "stitch toggle scale"
    )

    Box(
        modifier = modifier
            .size(width = 56.dp, height = 32.dp)
            .scaleTie(pressScale)
            .clip(RoundedCornerShape(50))
            .background(trackColor)
            .border(1.dp, borderColor, RoundedCornerShape(50))
            .clickable(
                interactionSource = interaction,
                indication = null
            ) { onCheckedChange(!checked) },
        contentAlignment = Alignment.CenterStart
    ) {
        Box(
            modifier = Modifier
                .padding(start = 4.dp)
                .offsetTie(thumbOffset)
                .size(24.dp)
                .shadow(4.dp, CircleShape, clip = false, ambientColor = Color.Black.copy(alpha = 0.2f))
                .clip(CircleShape)
                .background(thumbColor)
        )
    }
}

@Composable
private fun animateColorTie(target: Color) =
    animateColorAsState(
        targetValue = target,
        animationSpec = tween(StitchMotion.StateChangeMs, easing = StitchMotion.StateChange),
        label = "stitch toggle color"
    )

private fun Modifier.scaleTie(scale: Float): Modifier =
    graphicsLayer { scaleX = scale; scaleY = scale }

private fun Modifier.offsetTie(offsetPx: Float): Modifier =
    offset { IntOffset(offsetPx.toInt(), 0) }
