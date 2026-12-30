package io.github.dizag.magnifier.core.ocr

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.hypot

/** The slant of a mark, clockwise in radians, within 45 degrees of level. */
internal object MarkAngle {
    /**
     * A long line has the angle of its smallest rectangle. For a short word that rectangle is hardly smaller than the
     * level one, but all its points together still show where it leans. A round mark leans nowhere.
     */
    fun of(region: MaskRegion): Float {
        val spread = Spread(region)
        // For a rectangle this is its length by its height; a bend does not change it.
        val proportion = 12 * spread.alongAxis / region.size
        return if (proportion in SHORT && abs(spread.axis) < PI / 4) spread.axis else SmallestRectangle.angleOf(region)
    }

    /** How the points lie around their middle: the direction in which they spread most, and their variance along it. */
    private class Spread(region: MaskRegion) {
        val axis: Float
        val alongAxis: Double

        init {
            var x = 0.0
            var y = 0.0
            region.forEach { pointX, pointY ->
                x += pointX
                y += pointY
            }
            x /= region.size
            y /= region.size
            var xx = 0.0
            var xy = 0.0
            var yy = 0.0
            region.forEach { pointX, pointY ->
                xx += (pointX - x) * (pointX - x)
                xy += (pointX - x) * (pointY - y)
                yy += (pointY - y) * (pointY - y)
            }
            axis = (atan2(2 * xy, xx - yy) / 2).toFloat()
            alongAxis = (xx + yy + hypot(2 * xy, xx - yy)) / 2 / region.size
        }
    }

    /** Length by height of a mark that is neither round nor long. */
    private val SHORT = 1.8..8.0
}
