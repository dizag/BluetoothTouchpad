package io.github.dizag.magnifier.ocr

import android.graphics.Bitmap
import io.github.dizag.magnifier.core.ocr.Picture
import kotlin.math.roundToInt

/**
 * A copy with a long side of at most [longest]. It is made smaller before its pixels are taken, so that a big photo is
 * not in memory twice. This bitmap is left as it is; its pixels must be readable, not only on the graphics chip.
 */
fun Bitmap.toPicture(longest: Int = 3200): Picture {
    val scale = longest.toFloat() / maxOf(width, height)
    if (scale >= 1) return copied()
    val smaller = Bitmap.createScaledBitmap(this, scaled(width, scale), scaled(height, scale), true)
    return try {
        smaller.copied()
    } finally {
        smaller.recycle()
    }
}

private fun scaled(side: Int, scale: Float): Int = (side * scale).roundToInt().coerceAtLeast(1)

private fun Bitmap.copied(): Picture {
    val pixels = IntArray(width * height)
    getPixels(pixels, 0, width, 0, 0, width, height)
    return Picture(width, height, pixels)
}
