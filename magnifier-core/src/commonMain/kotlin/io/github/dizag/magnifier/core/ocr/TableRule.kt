package io.github.dizag.magnifier.core.ocr

/**
 * A channel runs inside a table, and so does not divide columns of text, when at least half of the lines on the side
 * with fewer lines lie beside a line of the other side and the lines on at least one side are short.
 *
 * A side of short lines next to one of long lines may also be a whole table in its own column of the page. It is taken
 * for that when its rows are wide, unless each line on both sides has one beside it.
 */
internal object TableRule {
    fun joins(left: List<LinePlace>, right: List<LinePlace>, lineHeight: Float): Boolean {
        val (fewer, more) = if (left.size <= right.size) left to right else right to left
        if (fewer.countBeside(more) * 2 < fewer.size) return false

        val short = SHORT * lineHeight
        val shortSides = listOf(left, right).filter { side -> side.map { it.length }.median() < short }
        return when (shortSides.size) {
            0 -> false
            1 -> shortSides.single().rowWidth() < short || (fewer.allBeside(more) && more.allBeside(fewer))
            else -> true
        }
    }

    private fun List<LinePlace>.countBeside(others: List<LinePlace>): Int =
        count { place -> others.any { it.isBeside(place) } }

    private fun List<LinePlace>.allBeside(others: List<LinePlace>): Boolean = countBeside(others) == size

    private fun List<LinePlace>.rowWidth(): Float =
        inRows().map { row -> row.maxOf { it.right } - row.first().left }.median()

    /** In heights of a line: about 25 letters. Running text in columns is longer. */
    private const val SHORT = 10
}
