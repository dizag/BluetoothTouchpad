package io.github.dizag.magnifier.core.text

/**
 * Watches the page below a line, for the blank space that ends a paragraph. The height of [measure] is the measure.
 */
internal class SpaceBelow(measure: PageLine, private var lowest: Float) {
    private val height = measure.height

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
