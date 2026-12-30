package io.github.dizag.magnifier.core.ocr

/** Points of a mask that touch one another. They lie in [points] from [from] on, each as y * [maskWidth] + x. */
internal class MaskRegion(
    private val maskWidth: Int,
    private val points: IntArray,
    private val from: Int,
    val size: Int,
    /** The mean of the mask over the region. */
    val score: Float,
) {
    inline fun forEach(action: (x: Int, y: Int) -> Unit) {
        for (index in from until from + size) action(points[index] % maskWidth, points[index] / maskWidth)
    }
}

/** Finds the regions of a mask over a threshold. */
internal class MaskRegions(private val threshold: Float) {
    fun of(mask: Mask): List<MaskRegion> {
        val growth = Growth(mask)
        val regions = mutableListOf<MaskRegion>()
        for (point in mask.values.indices) growth.from(point)?.let { regions.add(it) }
        return regions
    }

    /** All regions share one array: it is the queue while a region grows and its list of points afterwards. */
    private inner class Growth(private val mask: Mask) {
        private val points = IntArray(mask.values.size)
        private val taken = BooleanArray(mask.values.size)
        private var end = 0

        /** The region of the point [seed], unless it has none or is already in one. */
        fun from(seed: Int): MaskRegion? {
            val start = end
            take(seed)
            var sum = 0.0
            var next = start
            while (next < end) {
                val point = points[next++]
                sum += mask.values[point]
                val x = point % mask.width
                if (x > 0) take(point - 1)
                if (x < mask.width - 1) take(point + 1)
                if (point >= mask.width) take(point - mask.width)
                if (point < points.size - mask.width) take(point + mask.width)
            }
            val size = end - start
            return if (size == 0) null else MaskRegion(mask.width, points, start, size, (sum / size).toFloat())
        }

        private fun take(point: Int) {
            if (taken[point] || mask.values[point] <= threshold) return
            taken[point] = true
            points[end++] = point
        }
    }
}
