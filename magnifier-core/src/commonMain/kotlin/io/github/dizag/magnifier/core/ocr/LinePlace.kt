package io.github.dizag.magnifier.core.ocr

import kotlin.math.abs

/** Where a line would be if the page, slanted along [level], were level. */
internal class LinePlace(val line: LineBox, level: Axis) {
    val length = line.length
    val height = line.height
    val left = level.along(line.centreX, line.centreY) - length / 2
    val right = left + length
    val middle = level.across(line.centreX, line.centreY)
    val top = middle - height / 2
    val bottom = middle + height / 2

    /** In one row: less than half of their mean height apart. */
    fun isBeside(other: LinePlace): Boolean = abs(middle - other.middle) < (height + other.height) / 4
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
