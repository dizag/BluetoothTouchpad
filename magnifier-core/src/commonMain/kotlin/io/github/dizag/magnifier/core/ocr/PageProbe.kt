package io.github.dizag.magnifier.core.ocr

/**
 * The first look at a [photo] turned by [turns] quarters: the [lines] found on it so, and the longest of them as [read].
 * The turned picture itself is not kept, for it is as large as the photo.
 */
internal class ProbedPage(
    private val photo: Picture,
    private val turns: Int,
    val lines: List<LineBox>,
    val read: Map<LineBox, ReadLine>,
) {
    /** The mean of the lines read, 0 without any. */
    val confidence: Float =
        if (read.isEmpty()) 0f else read.values.map { it.confidence }.average().toFloat()

    fun picture(): Picture = photo.turned(turns)
}

/** The one read with more confidence, this one if they are equal. */
internal fun ProbedPage?.orSurer(other: ProbedPage): ProbedPage =
    if (this == null || other.confidence > confidence) other else this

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
            val picture = photo.turned(turn)
            val lines = finder.find(picture)
            if (!wanted()) return null
            val longest = lines.sortedByDescending { it.length }.take(LINES)
            val probed = ProbedPage(photo, turn, lines, strips.read(picture, longest, reader))
            best = best.orSurer(probed)
            if (probed.confidence >= SURE || lines.isEmpty()) break
        }
        return best
    }

    private companion object {
        const val LINES = 3
        const val SURE = 0.8f
    }
}
