package io.github.dizag.magnifier.ui

import io.github.dizag.magnifier.camera.Zoom

/**
 * How much of a photo is seen in its view, and which part. It starts whole; a new photo or a changed size of the view
 * needs a new one.
 */
class Enlargement(
    private val viewWidth: Int,
    private val viewHeight: Int,
    private val photoWidth: Int,
    private val photoHeight: Int,
) {
    private val whole =
        if (photoWidth > 0 && photoHeight > 0) {
            minOf(viewWidth.toFloat() / photoWidth, viewHeight.toFloat() / photoHeight)
        } else {
            0f
        }
    private val zoom = Zoom(WHOLE, MOST, opening = WHOLE)

    /** From the pixels of the photo to those of the view. */
    val scale: Float
        get() = whole * zoom.ratio

    /** Where the corner of the photo lies in the view. */
    var left = 0f
        private set
    var top = 0f
        private set

    init {
        moveTo(0f, 0f)
    }

    /** The fingers have spread by [factor] around a point of the view, which stays under them. */
    fun enlargeBy(factor: Float, x: Float, y: Float) {
        val before = zoom.ratio
        val growth = zoom.by(factor) / before
        moveTo(x - (x - left) * growth, y - (y - top) * growth)
    }

    fun moveBy(x: Float, y: Float) = moveTo(left + x, top + y)

    /** Enlarges a whole photo around the point, and shows an enlarged one whole. */
    fun tapTwiceAt(x: Float, y: Float) = enlargeBy(if (zoom.ratio > WHOLE) 0f else BY_TAPS, x, y)

    private fun moveTo(left: Float, top: Float) {
        this.left = within(viewWidth, photoWidth * scale, left)
        this.top = within(viewHeight, photoHeight * scale, top)
    }

    /** On one axis: a photo larger than its place leaves no empty edge, a smaller one stays in the middle. */
    private fun within(place: Int, size: Float, start: Float): Float {
        val free = place - size
        return if (free < 0) start.coerceIn(free, 0f) else free / 2
    }

    private companion object {
        const val WHOLE = 1f
        const val MOST = 8f
        const val BY_TAPS = 3f
    }
}
