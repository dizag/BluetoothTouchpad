package io.github.dizag.magnifier.core.ocr

import kotlin.math.abs
import kotlin.math.atan2

/** The rectangle of the least area around a region. One of its sides always lies on a side of the convex hull. */
internal object SmallestRectangle {
    /**
     * Of its sides the one within 45 degrees of level, clockwise in radians: print runs left to right. A round letter
     * has nearly the same area at every angle, so it counts as level unless a slant saves a clear part.
     */
    fun angleOf(region: MaskRegion): Float {
        val hull = Hull(region)
        var angle = 0f
        var smallest = hull.areaAt(Axis(angle)) * CLEARLY_LESS
        for (side in 0 until hull.sides) {
            val sideAngle = nearestToLevel(hull.x(side + 1) - hull.x(side), hull.y(side + 1) - hull.y(side))
            val area = hull.areaAt(Axis(sideAngle))
            if (area < smallest) {
                smallest = area
                angle = sideAngle
            }
        }
        return angle
    }

    private fun nearestToLevel(x: Int, y: Int): Float {
        val level = if (abs(x) >= abs(y)) x else y
        val rest = if (abs(x) >= abs(y)) y else -x
        return atan2(if (level < 0) -rest.toFloat() else rest.toFloat(), abs(level).toFloat())
    }

    private const val CLEARLY_LESS = 0.95f

    /** The corners of the convex hull in turn, the first one again at the end. */
    private class Hull(region: MaskRegion) {
        private val xs: IntArray
        private val ys: IntArray
        private val corners: IntArray
        val sides: Int

        init {
            var top = Int.MAX_VALUE
            var bottom = 0
            region.forEach { _, y ->
                top = minOf(top, y)
                bottom = maxOf(bottom, y)
            }
            // Only the two ends of each row can be corners; row after row they are already sorted.
            val count = 2 * (bottom - top + 1)
            xs = IntArray(count) { if (it % 2 == 0) Int.MAX_VALUE else -1 }
            ys = IntArray(count) { top + it / 2 }
            region.forEach { x, y ->
                val left = 2 * (y - top)
                xs[left] = minOf(xs[left], x)
                xs[left + 1] = maxOf(xs[left + 1], x)
            }
            corners = IntArray(2 * count)
            var size = 0
            fun add(point: Int, keep: Int) {
                while (size >= keep + 2 && !turnsAt(corners[size - 2], corners[size - 1], point)) size--
                corners[size++] = point
            }
            for (point in 0 until count) add(point, keep = 0)
            val half = size - 1
            for (point in count - 2 downTo 0) add(point, keep = half)
            sides = size - 1
        }

        fun x(corner: Int): Int = xs[corners[corner]]
        fun y(corner: Int): Int = ys[corners[corner]]

        fun areaAt(axis: Axis): Float {
            var left = Float.MAX_VALUE
            var right = -Float.MAX_VALUE
            var top = Float.MAX_VALUE
            var bottom = -Float.MAX_VALUE
            for (corner in 0 until sides) {
                val along = axis.along(x(corner).toFloat(), y(corner).toFloat())
                val across = axis.across(x(corner).toFloat(), y(corner).toFloat())
                left = minOf(left, along)
                right = maxOf(right, along)
                top = minOf(top, across)
                bottom = maxOf(bottom, across)
            }
            // The corners are middles of points, and a point is one wide.
            return (right - left + 1) * (bottom - top + 1)
        }

        private fun turnsAt(a: Int, b: Int, c: Int): Boolean =
            (xs[b] - xs[a]) * (ys[c] - ys[a]) - (ys[b] - ys[a]) * (xs[c] - xs[a]) > 0
    }
}
