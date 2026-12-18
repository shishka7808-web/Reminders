package com.reminders.app.ui.components

import android.graphics.RenderEffect as AndroidRenderEffect
import android.graphics.Shader
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.RenderEffect
import androidx.compose.ui.graphics.graphicsLayer

/**
 * Backdrop blur bridge for API 31+. Compose's AndroidRenderEffect wrapper is
 * internal in the current UI artifact, so it is created through its public
 * bytecode constructor. Failure is safe: the layer simply remains sharp.
 */
@Composable
fun Modifier.liquidBackdropBlur(radius: Float): Modifier {
    if (radius <= 0.1f) return this
    val effect = remember(radius) {
        runCatching {
            val native = AndroidRenderEffect.createBlurEffect(radius, radius, Shader.TileMode.CLAMP)
            val wrapper = Class.forName("androidx.compose.ui.graphics.AndroidRenderEffect")
                .getConstructor(AndroidRenderEffect::class.java)
                .newInstance(native) as RenderEffect
            wrapper
        }.getOrNull()
    }
    return if (effect == null) this else graphicsLayer { renderEffect = effect }
}
