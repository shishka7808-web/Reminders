package com.reminders.app.ui.theme

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Easing
import androidx.compose.runtime.Composable
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.unit.dp

/**
 * Google Stitch «Reminders Liquid Glass» layout tokens.
 *
 * Spacing rhythm, corner radii and motion curves taken verbatim from the
 * Stitch project export (tailwind.config embedded in every screen HTML).
 */
object StitchSpacing {
    val Xs = 4.dp
    val Sm = 8.dp
    val Md = 16.dp
    val Lg = 24.dp
    val Xl = 32.dp
    val Section = 48.dp
    val PageMargin = 20.dp
}

object StitchRadii {
    val Sm = 8.dp
    val Default = 16.dp
    val Md = 20.dp
    val Lg = 24.dp
    val Xl = 32.dp
    val Full = 9999.dp
}

/** Stitch motion tokens: state-change / surface-enter / surface-exit. */
object StitchMotion {
    const val StateChangeMs = 120
    const val SurfaceEnterMs = 280
    const val SurfaceExitMs = 180

    val StateChange: Easing = CubicBezierEasing(0.2f, 0.8f, 0.2f, 1f)
    val SurfaceEnter: Easing = CubicBezierEasing(0.16f, 1f, 0.3f, 1f)
    val SurfaceExit: Easing = CubicBezierEasing(0.4f, 0f, 1f, 1f)
}

/** True when the active theme is the Stitch dark theme. */
@Composable
fun isStitchDarkTheme(): Boolean = MaterialTheme.colorScheme.background.luminance() < 0.5f