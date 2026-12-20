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
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.unit.dp
import com.reminders.app.ui.theme.StitchDark
import com.reminders.app.ui.theme.StitchLight
import kotlin.math.max
import kotlin.math.sqrt

/** Shared spring presets for the Fluid Motion language (no artificial FPS cap). */
object Motion {
    val press = spring<Float>(dampingRatio = 0.55f, stiffness = 900f)
    val bouncy = spring<Float>(dampingRatio = 0.62f, stiffness = 480f)
    val soft = spring<Float>(dampingRatio = 0.82f, stiffness = 350f)
}

/**
 * Drift phases of the four luminous orbs. Shared through composition so that the
 * Liquid Glass backdrop clone animates in exact sync with the real backdrop.
 *
 * Kept for API compatibility; the Stitch design uses a static ambient mesh, so
 * the orbs are no longer drawn (see [StitchAmbientMesh]).
 */
class AuroraDrift(
    val d1: State<Float>,
    val d2: State<Float>,
    val d3: State<Float>,
    val d4: State<Float>
)

val LocalAuroraDrift = staticCompositionLocalOf<AuroraDrift?> { null }

/**
 * One CSS radial-gradient layer of the Stitch ambient backdrop:
 * `radial-gradient(circle at X% Y%, color 0%, transparent stop%)`.
 * The gradient ray of a CSS circle ending at the farthest corner has radius =
 * distance from the centre to the farthest corner; the colour stop marks where
 * the fade to transparent completes.
 */
private fun androidx.compose.ui.graphics.drawscope.DrawScope.stitchAmbientLayer(
    widthPx: Float,
    heightPx: Float,
    cxFraction: Float,
    cyFraction: Float,
    color: Color,
    stopFraction: Float
) {
    val cx = widthPx * cxFraction
    val cy = heightPx * cyFraction
    val farthest = sqrt(
        max(cx, widthPx - cx).pow2() + max(cy, heightPx - cy).pow2()
    )
    drawRect(
        Brush.radialGradient(
            colors = listOf(color, Color.Transparent),
            center = Offset(cx, cy),
            radius = farthest * stopFraction
        )
    )
}

private fun Float.pow2(): Float = this * this

/**
 * The Google Stitch ambient backdrop: a base colour plus five soft radial
 * gradients (indigo / sky / violet / pink / pearl in light; indigo / sky /
 * violet / fuchsia / ink in dark). Static, exactly as in the Stitch export.
 */
@Composable
fun StitchAmbientMesh(modifier: Modifier = Modifier) {
    val dark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    BoxWithConstraints(modifier.fillMaxSize()) {
        val w = constraints.maxWidth.toFloat()
        val h = constraints.maxHeight.toFloat()
        androidx.compose.foundation.Canvas(modifier = Modifier.fillMaxSize()) {
            drawRect(color = if (dark) StitchDark.ambientBase else StitchLight.ambientBase)
            if (dark) {
                stitchAmbientLayer(w, h, 0.14f, 0.14f, StitchDark.ambientIndigo, 0.46f)
                stitchAmbientLayer(w, h, 0.86f, 0.20f, StitchDark.ambientSky, 0.46f)
                stitchAmbientLayer(w, h, 0.76f, 0.74f, StitchDark.ambientViolet, 0.50f)
                stitchAmbientLayer(w, h, 0.20f, 0.82f, StitchDark.ambientFuchsia, 0.48f)
                stitchAmbientLayer(w, h, 0.50f, 0.45f, StitchDark.ambientInk, 0.65f)
            } else {
                stitchAmbientLayer(w, h, 0.12f, 0.14f, StitchLight.ambientIndigo, 0.45f)
                stitchAmbientLayer(w, h, 0.88f, 0.18f, StitchLight.ambientSky, 0.46f)
                stitchAmbientLayer(w, h, 0.78f, 0.72f, StitchLight.ambientViolet, 0.50f)
                stitchAmbientLayer(w, h, 0.20f, 0.82f, StitchLight.ambientPink, 0.48f)
                stitchAmbientLayer(w, h, 0.50f, 0.45f, StitchLight.ambientPearl, 0.65f)
            }
        }
    }
}

/** Backwards-compatible alias: the Stitch ambient mesh is the app backdrop now. */
@Composable
fun AuroraLayer(modifier: Modifier = Modifier) {
    StitchAmbientMesh(modifier)
}

/** Screen-level backdrop: keeps the shared drift phases (API compatibility). */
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
        StitchAmbientMesh(modifier)
    }
}