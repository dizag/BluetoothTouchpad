package io.github.dizag.magnifier.core.ocr

/** A page and the first look at it: its longest lines as [read]. */
internal class ProbedPage(val page: PageLines, val read: Map<LineBox, ReadLine>) {
    /** The mean of the lines read, 0 without any. */
    val confidence: Float =
        if (read.isEmpty()) 0f else read.values.map { it.confidence }.average().toFloat()
}

/** Reads the longest lines of a photo to learn how surely it can be read and which way up it is. */
internal class PageProbe(
    private val finder: PageLineFinder,
    private val strips: StripReader,
    private val reader: LineReader,
) {
    /**
     * The photo turned so that it is read well, or as well as it can be. A photo without lines is not turned: they
     * would be found on their side too. Null when no longer [wanted].
     */
    fun look(photo: Picture, wanted: () -> Boolean): ProbedPage? {
        var best: ProbedPage? = null
        for (turn in 0..3) {
            if (!wanted()) return null
            val page = finder.find(photo.turned(turn))
            if (!wanted()) return null
            val longest = page.lines.sortedByDescending { it.length }.take(LINES)
            val probed = ProbedPage(page, strips.read(page.picture, longest, reader))
            if (best == null || probed.confidence > best.confidence) best = probed
            if (probed.confidence >= SURE || page.lines.isEmpty()) break
        }
        return best
    }

    private companion object {
        const val LINES = 3
        const val SURE = 0.8f
    }
}
