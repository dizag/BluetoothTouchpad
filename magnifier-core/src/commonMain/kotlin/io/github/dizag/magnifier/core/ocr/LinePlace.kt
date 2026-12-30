package io.github.dizag.magnifier.core.ocr

import kotlin.math.abs

/**
 * Where a line is on the page made level, from the centre of the page: [along] is the middle of the line on its row,
 * [middle] is how far down the row is. [otherMiddles] are the same for the other likely slants.
 */
internal class LinePlace(
    val line: LineBox,
    along: Float,
    val middle: Float,
    private val otherMiddles: List<Float>,
) {
    val length = line.length
    val height = line.height
    val left = along - length / 2
    val right = along + length / 2
    val top = middle - height / 2
    val bottom = middle + height / 2

    /** In one row: less than half of their mean height apart. */
    fun isBeside(other: LinePlace): Boolean = abs(middle - other.middle) < (height + other.height) / 4

    /** Whether they would be in one row at another likely slant. */
    fun mayBeBeside(other: LinePlace): Boolean {
        val near = (height + other.height) / 4
        return otherMiddles.indices.any { abs(otherMiddles[it] - other.otherMiddles[it]) < near }
    }

    /** They share at least a quarter of their mean height, as a label does with both lines of a value next to it. */
    fun overlaps(other: LinePlace): Boolean = abs(middle - other.middle) <= (height + other.height) / 2 * 0.75f
}

/** From top to bottom, each row from left to right. */
internal fun List<LinePlace>.inRows(): List<List<LinePlace>> {
    val rows = mutableListOf<MutableList<LinePlace>>()
    for (place in sortedBy { it.middle }) {
        val row = rows.lastOrNull()
        if (row != null && row.first().isBeside(place)) row.add(place) else rows.add(mutableListOf(place))
    }
    return rows.map { row -> row.sortedBy { it.left } }
}

/** The upper one of the two in the middle when their number is even. */
internal fun List<Float>.median(): Float = sorted()[size / 2]
