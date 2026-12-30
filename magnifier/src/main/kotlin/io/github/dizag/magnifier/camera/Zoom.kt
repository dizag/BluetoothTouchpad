package io.github.dizag.magnifier.camera

/** How much the picture is enlarged, within what the camera can do. */
class Zoom(private val least: Float, private val most: Float) {
    var ratio = OPENING.coerceIn(least, most)
        private set

    /** The new ratio after the fingers have spread by [factor]. */
    fun by(factor: Float): Float {
        if (factor.isFinite()) ratio = (ratio * factor).coerceIn(least, most)
        return ratio
    }

    private companion object {
        /** Small print is read more easily, and the phone need not come so near that it shades the page. */
        const val OPENING = 2f
    }
}
