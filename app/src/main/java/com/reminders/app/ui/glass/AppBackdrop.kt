package com.reminders.app.ui.glass

import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.kyant.backdrop.Backdrop
import com.kyant.backdrop.drawBackdrop
import com.kyant.backdrop.effects.blur
import com.kyant.backdrop.effects.lens
import com.kyant.backdrop.effects.vibrancy
import com.kyant.backdrop.highlight.Highlight
import com.kyant.backdrop.shadow.Shadow

/**
 * The app-wide [Backdrop] recorded by UserBackground.
 *
 * Null outside the main window (e.g. inside ModalBottomSheet dialogs, which are
 * separate compositions) — glass materials then fall back to their translucent
 * gradient treatment, so nothing ever breaks in a dialog window.
 */
val LocalAppBackdrop = compositionLocalOf<Backdrop?> { null }

/**
 * Applies a real Backdrop liquid-glass surface: the recorded backdrop layer is
 * drawn behind this element with color vibrancy, an optional blur and an
 * optional lens refraction, all executed as hardware RenderEffect/RuntimeShader
 * passes (API 31+/33+; the app's minSdk is 36, and the library degrades
 * gracefully if an effect is unavailable).
 *
 * No-op (returns `this`) when no backdrop is available.
 */
@Composable
fun Modifier.appBackdropGlass(
    shape: () -> Shape,
    blurRadius: Dp = 0.dp,
    refractionHeight: Dp = 0.dp,
    refractionAmount: Dp = 0.dp,
    highlight: (() -> Highlight?)? = null,
    shadow: (() -> Shadow?)? = null,
): Modifier {
    val backdrop = LocalAppBackdrop.current ?: return this
    val blurPx = with(LocalDensity.current) { blurRadius.toPx() }
    val refractionHPx = with(LocalDensity.current) { refractionHeight.toPx() }
    val refractionAPx = with(LocalDensity.current) { refractionAmount.toPx() }
    return this.then(
        Modifier.drawBackdrop(
            backdrop = backdrop,
            shape = shape,
            effects = {
                vibrancy()
                if (blurPx > 0f) blur(blurPx)
                if (refractionHPx > 0f && refractionAPx > 0f) {
                    lens(refractionHPx, refractionAPx)
                }
            },
            highlight = highlight,
            shadow = shadow,
        )
    )
}