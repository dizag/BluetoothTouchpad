package io.github.dizag.magnifier.core.text

/**
 * Watches the page below a line, for the blank space that ends a paragraph. The height of [measure] is the measure. A
 * box far from that height is noise: a speck or a large blot says nothing about where the text runs.
 */
internal class SpaceBelow(measure: PageLine, private var lowest: Float) {
    private val height = measure.bottom - measure.top

    fun isNoise(box: PageLine): Boolean = box.bottom - box.top !in height / 2..height * 2

    /**
     * Whether [line] begins a paragraph under what is above it. A new column starts above what is already filled, so it
     * is no gap.
     */
    fun isGapBefore(line: PageLine): Boolean {
        val isGap = line.top - lowest > PARAGRAPH_GAP * height
        lowest = maxOf(lowest, line.bottom)
        return isGap
    }

    private companion object {
        /** In heights of the line. */
        const val PARAGRAPH_GAP = 0.8f
    }
}
