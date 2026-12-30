package io.github.dizag.magnifier.ocr

import android.graphics.Bitmap
import io.github.dizag.magnifier.core.ocr.Picture
import kotlin.math.roundToInt

/**
 * No side of a photo is longer. The lines are found in a copy of half of this, and are read from this one: letters of
 * 2 mm on a page of A4 still have some twenty pixels. Two such photos of 4:3 take about 60 MB.
 */
const val LONGEST_SIDE = 3200

/** By how much a photo is made smaller, so that no side is longer than [longest]. It is never made bigger. */
fun shrinking(width: Int, height: Int, longest: Int = LONGEST_SIDE): Float =
    minOf(1f, longest.toFloat() / maxOf(width, height))

/**
 * A copy with a long side of at most [longest]. It is made smaller before its pixels are taken, so that a big photo is
 * not in memory twice. This bitmap is left as it is; its pixels must be readable, not only on the graphics chip.
 */
fun Bitmap.toPicture(longest: Int = LONGEST_SIDE): Picture {
    val scale = shrinking(width, height, longest)
    if (scale == 1f) return copied()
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
