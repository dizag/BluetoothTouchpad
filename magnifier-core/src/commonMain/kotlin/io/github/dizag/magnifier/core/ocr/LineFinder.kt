package io.github.dizag.magnifier.core.ocr

/**
 * Finds the lines of text on a mask. A point belongs to a line when it is over [threshold], a line counts when the mean
 * of its points is at least [minScore], and [unclip] says how much larger the text is than its mark on the mask.
 */
class LineFinder(threshold: Float = 0.3f, private val minScore: Float = 0.6f, unclip: Float = 1.5f) {
    private val regions = MaskRegions(threshold)
    private val growth = LineGrowth(unclip)

    /** In no special order, in the coordinates of [mask]. */
    fun find(mask: Mask): List<LineBox> =
        regions.of(mask).filter { it.size >= MIN_POINTS && it.score >= minScore }.map { growth.of(core(it), mask) }
            .filter { it.length <= LONGEST * it.height }

    /** The line as large as its region. Its height is that of the text after straightening, so a bend adds nothing. */
    private fun core(region: MaskRegion): LineBox {
        val angle = MarkAngle.of(region)
        val axis = Axis(angle)
        val along = Extent()
        region.forEach { x, y -> along.add(axis.along(x + 0.5f, y + 0.5f)) }

        val fit = CurveFit(if (isShort(along.size, region.size / along.size)) 0 else CURVE_DEGREE)
        region.forEach { x, y ->
            fit.add(along.partOf(axis.along(x + 0.5f, y + 0.5f)), axis.across(x + 0.5f, y + 0.5f))
        }
        val curve = fit.curve()
        val fromCurve = Extent()
        region.forEach { x, y ->
            val part = along.partOf(axis.along(x + 0.5f, y + 0.5f))
            fromCurve.add(axis.across(x + 0.5f, y + 0.5f) - curve.offsetAt(part))
        }

        val middle = curve.offsetAt(0.5f)
        return LineBox(
            centreX = axis.x(along.middle, middle + fromCurve.middle),
            centreY = axis.y(along.middle, middle + fromCurve.middle),
            length = along.size,
            height = fromCurve.size,
            angle = angle,
            curve = curve.plus(-middle),
        )
    }

    /** Too short, at its full size, to show a bend. */
    private fun isShort(length: Float, height: Float): Boolean {
        val added = 2 * growth.by(length, height)
        return length + added < CURVED_FROM * (height + added)
    }

    /** From the first to the last of some points, each one wide. */
    private class Extent {
        private var start = Float.MAX_VALUE
        private var end = -Float.MAX_VALUE

        val size: Float get() = end - start
        val middle: Float get() = (start + end) / 2

        fun add(place: Float) {
            start = minOf(start, place - 0.5f)
            end = maxOf(end, place + 0.5f)
        }

        fun partOf(place: Float): Float = (place - start) / size
    }

    private companion object {
        const val MIN_POINTS = 20
        const val CURVE_DEGREE = 4

        /** In heights of the line. */
        const val CURVED_FROM = 4

        /** In heights of the line. The smallest print along the long side of a sheet has about 140; a streak has more. */
        const val LONGEST = 200
    }
}
