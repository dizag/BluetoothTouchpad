package io.github.dizag.magnifier.core.ocr

import kotlin.math.hypot
import kotlin.test.Test
import kotlin.test.assertEquals

/** The finder and the order together: tables of short cells, drawn on a mask as a camera would see them. */
class SlantedTableTest {
    private class Cell(val name: String, val mark: LineBox)

    private class Column(val name: String, val middle: Float, val length: Float)

    private val far = listOf(Column("name", 0f, 40f), Column("dose", 680f, 30f))
    private val near = listOf(Column("name", 0f, 70f), Column("dose", 400f, 40f))
    private val three = listOf(Column("name", 0f, 60f), Column("dose", 250f, 40f), Column("times", 600f, 30f))

    /** A cell in each row and column. [slant] gives the degrees for a row, counted from the middle one. */
    private fun table(columns: List<Column>, rows: Int, step: Float, slant: (Float) -> Float): List<Cell> =
        List(rows) { row ->
            val fromMiddle = row - (rows - 1) / 2f
            columns.map { Cell("${it.name}$row", mark(it.middle - 340f, fromMiddle * step, it.length, slant(fromMiddle))) }
        }.flatten()

    /** On a line that crosses the middle of the picture [down] below its centre. */
    private fun mark(along: Float, down: Float, length: Float, degrees: Float): LineBox {
        val axis = Axis(radians(degrees))
        return straight(500f + axis.x(along, 0f), 300f + down + axis.y(along, 0f), length, 10f, radians(degrees))
    }

    private fun read(cells: List<Cell>): List<String> =
        ReadingOrder.of(LineFinder().find(maskOf(1000, 600, *cells.map { it.mark }.toTypedArray()))).map { line ->
            cells.minBy { hypot(it.mark.centreX - line.centreX, it.mark.centreY - line.centreY) }.name
        }

    private fun assertRead(cells: List<Cell>, message: String) = assertEquals(cells.map { it.name }, read(cells), message)

    @Test
    fun aTiltedTableOfShortCellsIsReadRowByRow() {
        for (columns in listOf(far, near, three)) for (rows in listOf(3, 5, 10)) for (half in -10..10) {
            val degrees = half / 2f
            val table = table(columns, rows, step = 30f) { degrees }
            val above = -(rows - 1) / 2f * 30 - 60
            val message = "${columns.size} columns to ${columns.last().middle}, $rows rows at $degrees degrees"
            assertRead(table, message)
            assertRead(listOf(Cell("title", mark(0f, above, 500f, degrees))) + table, "$message, a title")
            assertRead(listOf(Cell("title", mark(-300f, above, 80f, degrees))) + table, "$message, a short title")
        }
    }

    @Test
    fun aFannedTableOfShortCellsIsReadRowByRow() {
        for (columns in listOf(far, near, three)) for ((rows, most) in listOf(3 to 3, 5 to 4, 10 to 6)) {
            for (half in -most..most) for (tilt in listOf(-2f, 0f, 2f)) {
                val slant = { row: Float -> tilt + half / 2f * row / ((rows - 1) / 2f) }
                val table = table(columns, rows, step = 36f, slant)
                val message = "${columns.size} columns to ${columns.last().middle}, $rows rows, $tilt +- ${half / 2f}"
                assertRead(table, message)
                val first = -(rows - 1) / 2f
                val title = mark(0f, first * 36 - 60, 500f, slant(first - 60 / 36f))
                assertRead(listOf(Cell("title", title)) + table, "$message, a title")
            }
        }
    }
}
