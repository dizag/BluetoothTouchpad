package io.github.dizag.magnifier.core.ocr

/**
 * A channel runs inside a table, and so does not divide columns of text, when at least half of the lines on the side
 * with fewer lines share a row with a line of the other side and the lines on at least one side are short.
 *
 * Only one thing is stronger: a side of short lines may be a whole table in its own column of the page. It is taken for
 * that when its rows are wide and the other side looks like running text, unless each line on both sides has one beside
 * it.
 */
internal object TableRule {
    fun joins(pairs: RowPairs, lineHeight: Float): Boolean {
        if (!pairs.joinMost) return false
        val short = SHORT * lineHeight
        val (shortSides, longSides) = listOf(pairs.left, pairs.right)
            .partition { side -> side.map { it.length }.median() < short }
        return when (shortSides.size) {
            0 -> false
            1 -> pairs.joinAll || shortSides.single().rowWidth() < short || !longSides.single().isRunningText()
            else -> true
        }
    }

    private fun List<LinePlace>.rowWidth(): Float =
        inRows().map { row -> row.maxOf { it.right } - row.first().left }.median()

    /**
     * Evenly spaced lines, nearly all of full width, and enough of them to tell. Cells of one and of two lines leave
     * uneven gaps.
     */
    private fun List<LinePlace>.isRunningText(): Boolean {
        if (size < ENOUGH_TO_TELL) return false
        val gaps = map { it.middle }.sorted().zipWithNext { above, below -> below - above }
        val usual = gaps.median()
        val uneven = gaps.count { it > usual * 1.3f || it < usual * 0.7f }
        val full = maxOf { it.length } * 0.8f
        return uneven * 5 < gaps.size && count { it.length < full } <= maxOf(1, size / 4)
    }

    private const val ENOUGH_TO_TELL = 6

    /** In heights of a line: about 25 letters. Running text in columns is longer. */
    private const val SHORT = 10
}
