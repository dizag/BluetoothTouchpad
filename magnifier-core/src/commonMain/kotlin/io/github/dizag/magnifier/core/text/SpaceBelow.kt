package io.github.dizag.magnifier.core.text

/**
 * Watches the page below a line that gave text, for the blank space that ends a paragraph. The height of that line is
 * the measure. Lines dropped as unsure still fill their place, but only boxes of about that height count: a speck or
 * a large blot says nothing about where the text runs.
 */
internal class SpaceBelow(kept: PageLine) {
    private val height = kept.bottom - kept.top
    private var lowest = kept.bottom

    var isParagraphBreak = false
        private set

    fun passDropped(box: PageLine) {
        if (box.bottom - box.top in height / 2..height * 2) reach(box)
    }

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
