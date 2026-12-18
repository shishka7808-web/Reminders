package com.reminders.app.ui.components

import androidx.compose.animation.core.InfiniteTransition
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.reminders.app.ui.theme.OrbCoral
import com.reminders.app.ui.theme.OrbLavender
import com.reminders.app.ui.theme.OrbPink
import com.reminders.app.ui.theme.OrbViolet

/** Shared spring presets for the Fluid Motion language (no artificial FPS cap). */
object Motion {
    val press = spring<Float>(dampingRatio = 0.55f, stiffness = 900f)
    val bouncy = spring<Float>(dampingRatio = 0.62f, stiffness = 480f)
    val soft = spring<Float>(dampingRatio = 0.82f, stiffness = 350f)
}

/**
 * Drift phases of the four luminous orbs. Shared through composition so that the
 * Liquid Glass backdrop clone animates in exact sync with the real backdrop.
 */
class AuroraDrift(
    val d1: State<Float>,
    val d2: State<Float>,
    val d3: State<Float>,
    val d4: State<Float>
)

val LocalAuroraDrift = staticCompositionLocalOf<AuroraDrift?> { null }

/** One luminous orb: soft radial glow drifting slowly across the backdrop. */
@Composable
private fun Orb(
    sizePx: Float,
    cxPx: Float,
    cyPx: Float,
    color: Color,
    alpha: Float,
    drift: Float,
    driftPx: Float
) {
    val size = sizePx.toInt().coerceAtLeast(1)
    Box(
        modifier = Modifier
            .size(size.dp)
            .offset {
                IntOffset(
                    (cxPx + drift * driftPx - sizePx / 2f).toInt(),
                    (cyPx - drift * driftPx * 0.6f - sizePx / 2f).toInt()
                )
            }
            .background(
                Brush.radialGradient(
                    colors = listOf(color.copy(alpha = alpha), color.copy(alpha = alpha * 0.30f), Color.Transparent),
                    center = Offset.Unspecified,
                    radius = sizePx / 2f
                )
            )
    )
}

/**
 * The living ColorOS 17 backdrop: deep violet gradient plus four slowly drifting
 * luminous orbs. Animations run on the display refresh rate — up to 120 Hz.
 */
@Composable
fun AuroraLayer(modifier: Modifier = Modifier) {
    val dark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val drift = LocalAuroraDrift.current
    val d1 = drift?.d1?.value ?: 0f
    val d2 = drift?.d2?.value ?: 0f
    val d3 = drift?.d3?.value ?: 0f
    val d4 = drift?.d4?.value ?: 0f

    val base = MaterialTheme.colorScheme.background
    val orbAlpha = if (dark) 0.08f else 0.06f

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(
                        base,
                        androidx.compose.ui.graphics.lerp(base, OrbViolet, if (dark) 0.035f else 0.018f),
                        androidx.compose.ui.graphics.lerp(base, OrbLavender, if (dark) 0.025f else 0.035f)
                    )
                )
            )
    ) {
        val w = constraints.maxWidth.toFloat()
        val h = constraints.maxHeight.toFloat()
        val driftPx = w * 0.10f

        Orb(w * 0.95f, w * 0.85f, h * 0.08f, OrbViolet, orbAlpha, d1, driftPx)
        Orb(w * 0.70f, w * 0.05f, h * 0.38f, OrbCoral, orbAlpha * 0.55f, d2, driftPx)
        Orb(w * 1.10f, w * 0.45f, h * 1.02f, OrbLavender, orbAlpha * 0.80f, d3, driftPx)
        Orb(w * 0.50f, w * 0.10f, h * 0.02f, OrbPink, orbAlpha * 0.45f, d4, driftPx)
    }
}

/** Screen-level backdrop: provides the shared drift phases and draws the layer. */
@Composable
fun AuroraBackground(modifier: Modifier = Modifier) {
    val transition: InfiniteTransition = androidx.compose.animation.core.rememberInfiniteTransition(label = "aurora")
    val s1 = transition.animateFloat(
        0f, 1f,
        infiniteRepeatable(tween(16000, easing = LinearOutSlowInEasing), RepeatMode.Reverse),
        label = "orb1"
    )
    val s2 = transition.animateFloat(
        0f, 1f,
        infiniteRepeatable(tween(21000, easing = LinearOutSlowInEasing), RepeatMode.Reverse),
        label = "orb2"
    )
    val s3 = transition.animateFloat(
        0f, 1f,
        infiniteRepeatable(tween(13000, easing = LinearOutSlowInEasing), RepeatMode.Reverse),
        label = "orb3"
    )
    val s4 = transition.animateFloat(
        0f, 1f,
        infiniteRepeatable(tween(26000, easing = LinearOutSlowInEasing), RepeatMode.Reverse),
        label = "orb4"
    )
    val drift = androidx.compose.runtime.remember(s1, s2, s3, s4) { AuroraDrift(s1, s2, s3, s4) }
    androidx.compose.runtime.CompositionLocalProvider(LocalAuroraDrift provides drift) {
        AuroraLayer(modifier)
    }
}
