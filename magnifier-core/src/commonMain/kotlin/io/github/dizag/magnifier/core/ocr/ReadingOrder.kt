package io.github.dizag.magnifier.core.ocr

/**
 * Puts the lines of a page in the order in which they are read: column after column, but a table row after row. Where
 * it cannot be told which cells share a row, columns are safer: then no value is read as that of another label.
 *
 * That doubt is looked for only across an open channel. Where a wide line, such as a title close to the table, closes
 * the channel and no band parts it from the rows, they are read as they line up best, without asking.
 */
object ReadingOrder {
    fun of(lines: List<LineBox>): List<LineBox> {
        if (lines.isEmpty()) return lines
        val slant = SlantFinder.of(lines)
        return ordered(lines.map { slant.placeOf(it) }).map { it.line }
    }

    /** A white channel outside a table divides left from right, else a white band divides above from below. */
    private fun ordered(block: List<LinePlace>): List<LinePlace> {
        val lineHeight = block.map { it.height }.median()
        val parts = block.channels(lineHeight).firstOrNull { (left, right) -> divides(left, right, lineHeight) }
            ?: block.bands(lineHeight).firstOrNull()
            ?: return TableRows.read(block, lineHeight)
        return ordered(parts.first) + ordered(parts.second)
    }

    private fun divides(left: List<LinePlace>, right: List<LinePlace>, lineHeight: Float): Boolean {
        val pairs = RowPairs(left, right)
        return pairs.isDoubtful ||
            minOf(left.size, right.size) >= MIN_IN_COLUMN && !TableRule.joins(pairs, lineHeight)
    }

    private const val MIN_IN_COLUMN = 3
}
