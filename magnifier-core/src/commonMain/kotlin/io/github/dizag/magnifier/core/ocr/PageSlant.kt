package io.github.dizag.magnifier.core.ocr

/**
 * The slant of the rows of a page, in radians. A page seen from the side has rows that all lead to one far point, so
 * the slant changes evenly from row to row: it is [slant] in the row [at] and grows by [fan] for each point further
 * down. Rows are counted from the centre of the page, where they cross it.
 */
internal data class RowSlant(val slant: Float, val fan: Float = 0f, val at: Float = 0f) {
    fun of(row: Float): Float = slant + fan * (row - at)
}

/** Makes a page with the centre [centreX], [centreY] level, whose rows slant as [rows] says. */
internal class PageLevel(private val centreX: Float, private val centreY: Float, private val rows: RowSlant) {
    private val axis = Axis(rows.of(0f))

    fun along(line: LineBox): Float = axis.along(line.centreX - centreX, line.centreY - centreY)

    /** How far down the row of [line] is, where it crosses the middle of the page. */
    fun row(line: LineBox): Float = axis.across(line.centreX - centreX, line.centreY - centreY) / spacing(line)

    /** How far apart the rows are at [line], against the middle of the page. */
    private fun spacing(line: LineBox): Float = maxOf(1 + rows.fan * along(line), CLOSEST)

    private companion object {
        /** Nearer to the far point the rows run into one another. */
        const val CLOSEST = 0.3f
    }
}

/** The slant of a page as far as it can be known: the [best] one, and [others] that are nearly as likely. */
internal class PageSlant(private val best: PageLevel, private val others: List<PageLevel>) {
    fun placeOf(line: LineBox): LinePlace = LinePlace(
        line = line,
        along = best.along(line),
        middle = best.row(line),
        otherMiddles = others.map { it.row(line) },
    )
}
