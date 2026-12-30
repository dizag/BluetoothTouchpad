package io.github.dizag.magnifier.core.ocr

import kotlin.math.abs

/** Puts the lines of a page in the order in which they are read, column after column. */
object ReadingOrder {
    fun of(lines: List<LineBox>): List<LineBox> {
        if (lines.isEmpty()) return lines
        val level = Axis(slantOf(lines))
        return ordered(lines.map { Place(it, level) }).map { it.line }
    }

    /** A page is slanted as a whole. Long lines show it best. */
    private fun slantOf(lines: List<LineBox>): Float =
        (lines.sumOf { (it.angle * it.length).toDouble() } / lines.sumOf { it.length.toDouble() }).toFloat()

    /** A white channel divides left from right, else a white band divides above from below. */
    private fun ordered(block: List<Place>): List<Place> {
        val lineHeight = block.map { it.height }.sorted()[block.size / 2]
        val parts = divided(block.sortedBy { it.left }, lineHeight, MIN_IN_COLUMN, { it.left }, { it.right })
            ?: divided(block.sortedBy { it.top }, lineHeight, 1, { it.top }, { it.bottom })
            ?: return rows(block)
        return ordered(parts.first) + ordered(parts.second)
    }

    /** [sorted] by [start] and cut at the first gap of at least [gap] that leaves [least] lines on each side. */
    private fun divided(
        sorted: List<Place>,
        gap: Float,
        least: Int,
        start: (Place) -> Float,
        end: (Place) -> Float,
    ): Pair<List<Place>, List<Place>>? {
        var reached = end(sorted.first())
        for (index in 1..sorted.size - least) {
            if (index >= least && start(sorted[index]) - reached >= gap) {
                return sorted.subList(0, index) to sorted.subList(index, sorted.size)
            }
            reached = maxOf(reached, end(sorted[index]))
        }
        return null
    }

    private fun rows(block: List<Place>): List<Place> {
        val rows = mutableListOf<MutableList<Place>>()
        for (place in block.sortedBy { it.middle }) {
            val row = rows.lastOrNull()
            if (row != null && row.first().isBeside(place)) row.add(place) else rows.add(mutableListOf(place))
        }
        return rows.flatMap { row -> row.sortedBy { it.left } }
    }

    /** Where a line would be if the page were level. */
    private class Place(val line: LineBox, level: Axis) {
        val height = line.height
        val left = level.along(line.centreX, line.centreY) - line.length / 2
        val right = left + line.length
        val middle = level.across(line.centreX, line.centreY)
        val top = middle - height / 2
        val bottom = middle + height / 2

        /** Less than half of their mean height apart. */
        fun isBeside(other: Place): Boolean = abs(middle - other.middle) < (height + other.height) / 4
    }

    private const val MIN_IN_COLUMN = 3
}
