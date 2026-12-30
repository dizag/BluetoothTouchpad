package io.github.dizag.magnifier.core.text

/**
 * Watches the page below a line that gave text, for the blank space that ends a paragraph. The height of that line is
 * the measure. A line dropped as unsure still fills its place, but a box far from that height is noise: a speck or a
 * large blot says nothing about where the text runs.
 */
internal class SpaceBelow(kept: PageLine) {
    private val height = kept.bottom - kept.top
    private var lowest = kept.bottom

    var isParagraphBreak = false
        private set

    fun isNoise(box: PageLine): Boolean = box.bottom - box.top !in height / 2..height * 2

    /** A new column starts above what is already filled, so it is no gap. */
    fun reach(line: PageLine) {
        if (line.top - lowest > PARAGRAPH_GAP * height) isParagraphBreak = true
        lowest = maxOf(lowest, line.bottom)
    }

    private companion object {
        /** In heights of the line. */
        const val PARAGRAPH_GAP = 0.8f
    }
}
