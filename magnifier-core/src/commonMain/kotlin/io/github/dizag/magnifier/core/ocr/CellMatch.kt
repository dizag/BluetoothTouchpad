package io.github.dizag.magnifier.core.ocr

import kotlin.math.abs

/**
 * Shares out the lines of one column of a table among the labels of its rows. A label stands either at the first line
 * of its cell or at its middle, the same in the whole column; the way that fits better is taken.
 */
internal class CellMatch(private val labels: List<Float>, column: List<LinePlace>, private val lineHeight: Float) {
    private val lines = column.sortedBy { it.middle }
    private val middles = lines.map { it.middle }

    /** For each label its lines, and before them those above the first label. */
    val cells: List<List<LinePlace>> = run {
        val top = best(aboveFirst = true) { from, _ -> middles[from] }
        val middle = best(aboveFirst = false) { from, to -> (middles[from] + middles[to - 1]) / 2 }
        val ends = (if (middle.cost < top.cost) middle else top).ends
        ends.indices.map { lines.subList(if (it == 0) 0 else ends[it - 1], ends[it]) }
    }

    /** What it costs to share out the lines so that cell after cell ends before the lines [ends]. */
    private class Shares(val cost: Float, val ends: List<Int>)

    /** [stand] is where a label should be for a cell of the lines from one to before another. */
    private fun best(aboveFirst: Boolean, stand: (from: Int, to: Int) -> Float): Shares {
        var shares = List(lines.size + 1) { count ->
            Shares(if (count == 0 || aboveFirst) count * lineHeight / 4 else Float.MAX_VALUE, listOf(count))
        }
        for (label in labels) {
            shares = List(lines.size + 1) { to ->
                val (cost, from) = (0..to).map { from -> shares[from].cost + costOf(label, from, to, stand) to from }
                    .minBy { it.first }
                Shares(cost, shares[from].ends + to)
            }
        }
        return shares.last()
    }

    private fun costOf(label: Float, from: Int, to: Int, stand: (Int, Int) -> Float): Float {
        if (from == to) return lineHeight / 2
        return beyond(abs(stand(from, to) - label))
    }

    /** Boxes are never quite where the letters are. */
    private fun beyond(difference: Float): Float = maxOf(0f, difference - lineHeight * 0.2f)
}
