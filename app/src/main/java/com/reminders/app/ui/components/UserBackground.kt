package com.reminders.app.ui.components

import android.graphics.BitmapFactory
import android.graphics.Bitmap
import android.net.Uri
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.produceState
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalConfiguration
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Blur radius (px) applied to the wallpaper layer when background blur is on. */
private const val WALLPAPER_BLUR_RADIUS_PX = 32f

/**
 * Single source of the app background. Renders the user-chosen wallpaper (or the
 * default ambient mesh) behind [content] for the whole app.
 *
 * The wallpaper layer is isolated in its own [Box] so an optional hardware
 * RenderEffect blur can be applied to the image only — UI content drawn on top
 * is never blurred. Decoding happens off the main thread and the resulting
 * bitmap is cached by [produceState] keyed on the uri, so toggling blur or
 * recomposition never re-decodes or re-allocates the bitmap.
 */
@Composable
fun UserBackground(
    uriString: String,
    backdropBlurRadius: Float = 0f,
    wallpaperBlur: Boolean = false,
    content: @Composable () -> Unit
) {
    val context = LocalContext.current
    val configuration = LocalConfiguration.current
    val targetWidth = configuration.screenWidthDp * context.resources.displayMetrics.density
    val targetHeight = configuration.screenHeightDp * context.resources.displayMetrics.density
    val bitmapState = produceState<android.graphics.Bitmap?>(initialValue = null, uriString) {
        value = if (uriString.isBlank()) null else withContext(Dispatchers.IO) {
            runCatching {
                val uri = Uri.parse(uriString)
                val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
                if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return@runCatching null
                val sample = calculateInSampleSize(bounds, targetWidth, targetHeight)
                val options = BitmapFactory.Options().apply {
                    inSampleSize = sample
                    inPreferredConfig = Bitmap.Config.ARGB_8888
                }
                context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, options) }
            }.getOrNull()
        }
    }
    Box(Modifier.fillMaxSize().liquidBackdropBlur(backdropBlurRadius)) {
        // Isolated background layer: the blur RenderEffect (if any) is applied
        // here only, so cards, text and navigation above stay sharp.
        Box(Modifier.fillMaxSize().liquidBackdropBlur(if (wallpaperBlur) WALLPAPER_BLUR_RADIUS_PX else 0f)) {
            val bitmap = bitmapState.value
            if (bitmap == null) {
                AuroraBackground()
            } else {
                Image(
                    bitmap = bitmap.asImageBitmap(),
                    contentDescription = null,
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop,
                    alpha = 1.0f
                )
            }
        }
        content()
    }
}

private fun calculateInSampleSize(
    options: BitmapFactory.Options,
    targetWidth: Float,
    targetHeight: Float
): Int {
    var sample = 1
    val target = maxOf(targetWidth, targetHeight, 1024f)
    while (options.outWidth / sample > target * 2 || options.outHeight / sample > target * 2) {
        sample *= 2
    }
    return sample
}