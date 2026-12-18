package com.reminders.app.ui.components

import android.graphics.BitmapFactory
import android.graphics.Bitmap
import android.net.Uri
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.produceState
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalConfiguration
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Composable
fun UserBackground(
    uriString: String,
    backdropBlurRadius: Float = 0f,
    content: @Composable () -> Unit
) {
    val dark = MaterialTheme.colorScheme.background.luminance() < 0.5f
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
        val bitmap = bitmapState.value
        if (bitmap == null) {
            AuroraBackground()
        } else {
            Image(
                bitmap = bitmap.asImageBitmap(),
                contentDescription = null,
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop,
                alpha = if (dark) 0.30f else 0.24f
            )
            Box(
                Modifier.fillMaxSize().background(
                    if (dark) Color.Black.copy(alpha = 0.48f) else Color.White.copy(alpha = 0.50f)
                )
            )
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
