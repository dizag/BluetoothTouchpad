package io.github.dizag.magnifier.core.ocr

import kotlin.math.roundToInt

/** A picture in memory, its [pixels] as ARGB, row after row. */
class Picture(val width: Int, val height: Int, val pixels: IntArray) {
    /** Turned clockwise by [quarters] of a full turn. */
    fun turned(quarters: Int): Picture = when (quarters.mod(4)) {
        1 -> rearranged(height, width, start = (height - 1) * width, stepRight = -width, stepDown = 1)
        2 -> rearranged(width, height, start = width * height - 1, stepRight = -1, stepDown = -width)
        3 -> rearranged(height, width, start = width - 1, stepRight = width, stepDown = -1)
        else -> this
    }

    /** Each new pixel is a mix of the four nearest, which is smooth down to about half of the size. */
    fun scaled(width: Int, height: Int): Picture {
        val stepX = this.width.toFloat() / width
        val stepY = this.height.toFloat() / height
        val result = IntArray(width * height)
        var next = 0
        for (y in 0 until height) {
            for (x in 0 until width) result[next++] = colourAt((x + 0.5f) * stepX, (y + 0.5f) * stepY)
        }
        return Picture(width, height, result)
    }

    /**
     * The colour at a place between the pixels, mixed from the four nearest. The middle of the first pixel is at
     * 0.5, 0.5. Outside the picture it is the colour of the nearest edge.
     */
    internal fun colourAt(x: Float, y: Float): Int {
        val fromLeft = (x - 0.5f).coerceIn(0f, width - 1f)
        val fromTop = (y - 0.5f).coerceIn(0f, height - 1f)
        val left = fromLeft.toInt()
        val top = fromTop.toInt()
        val toRight = if (left < width - 1) 1 else 0
        val toBottom = if (top < height - 1) width else 0
        val rightShare = ((fromLeft - left) * WHOLE).roundToInt()
        val bottomShare = ((fromTop - top) * WHOLE).roundToInt()

        val corner = top * width + left
        val a = pixels[corner]
        val b = pixels[corner + toRight]
        val c = pixels[corner + toBottom]
        val d = pixels[corner + toBottom + toRight]
        var colour = 0
        for (shift in 0..24 step 8) {
            val above = (a ushr shift and 255) * (WHOLE - rightShare) + (b ushr shift and 255) * rightShare
            val below = (c ushr shift and 255) * (WHOLE - rightShare) + (d ushr shift and 255) * rightShare
            val mixed = above * (WHOLE - bottomShare) + below * bottomShare
            colour = colour or ((mixed + WHOLE * WHOLE / 2) / (WHOLE * WHOLE) shl shift)
        }
        return colour
    }

    private fun rearranged(width: Int, height: Int, start: Int, stepRight: Int, stepDown: Int): Picture {
        val result = IntArray(width * height)
        var next = 0
        for (y in 0 until height) {
            var from = start + y * stepDown
            for (x in 0 until width) {
                result[next++] = pixels[from]
                from += stepRight
            }
        }
        return Picture(width, height, result)
    }

    private companion object {
        /** Shares of a mix are counted in parts of this. */
        const val WHOLE = 256
    }
}
