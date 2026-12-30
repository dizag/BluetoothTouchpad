package io.github.dizag.magnifier.core.ocr

/** Puts the lines of a page in the order in which they are read: column after column, but a table row after row. */
object ReadingOrder {
    fun of(lines: List<LineBox>): List<LineBox> {
        if (lines.isEmpty()) return lines
        val level = Axis(slantOf(lines))
        return ordered(lines.map { LinePlace(it, level) }).map { it.line }
    }

    /** A page is slanted as a whole. Long lines show it best. */
    private fun slantOf(lines: List<LineBox>): Float =
        (lines.sumOf { (it.angle * it.length).toDouble() } / lines.sumOf { it.length.toDouble() }).toFloat()

    /** A white channel outside a table divides left from right, else a white band divides above from below. */
    private fun ordered(block: List<LinePlace>): List<LinePlace> {
        val lineHeight = block.map { it.height }.median()
        val parts = divisions(block.sortedBy { it.left }, lineHeight, { it.left }, { it.right })
            .filter { (left, right) -> minOf(left.size, right.size) >= MIN_IN_COLUMN }
            .firstOrNull { (left, right) -> !TableRule.joins(left, right, lineHeight) }
            ?: divisions(block.sortedBy { it.top }, lineHeight, { it.top }, { it.bottom }).firstOrNull()
            ?: return block.inRows().flatten()
        return ordered(parts.first) + ordered(parts.second)
    }

    /** The ways to cut [sorted], which is sorted by [start], at a gap of at least [gap]. */
    private fun divisions(
        sorted: List<LinePlace>,
        gap: Float,
        start: (LinePlace) -> Float,
        end: (LinePlace) -> Float,
    ): Sequence<Pair<List<LinePlace>, List<LinePlace>>> = sequence {
        var reached = end(sorted.first())
        for (index in 1 until sorted.size) {
            if (start(sorted[index]) - reached >= gap) {
                yield(sorted.subList(0, index) to sorted.subList(index, sorted.size))
            }
            reached = maxOf(reached, end(sorted[index]))
        }
    }

    private const val MIN_IN_COLUMN = 3
}
