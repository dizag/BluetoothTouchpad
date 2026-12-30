package io.github.dizag.magnifier.core.ocr

import kotlin.test.Test
import kotlin.test.assertEquals

class ReadingOrderTest {
    /** 20 high, with its left end at [left]. */
    private fun line(left: Float, middle: Float, length: Float = 200f) =
        straight(left + length / 2, middle, length, height = 20f)

    /** [expected] is given in the order of reading, and mixed up before it is put in order again. */
    private fun assertOrder(vararg expected: LineBox) {
        val lines = expected.toList()
        assertEquals(lines, ReadingOrder.of(lines.reversed()))
        assertEquals(lines, ReadingOrder.of(lines.sortedBy { it.centreY }))
    }

    @Test
    fun noLinesAreNoLines() {
        assertEquals(emptyList(), ReadingOrder.of(emptyList()))
    }

    @Test
    fun oneColumnFromTopToBottom() {
        assertOrder(line(0f, 10f), line(0f, 35f, length = 90f), line(20f, 60f), line(0f, 120f))
    }

    @Test
    fun twoColumnsOneAfterTheOther() {
        assertOrder(
            line(0f, 10f), line(0f, 35f), line(0f, 60f),
            line(230f, 12f), line(230f, 37f), line(230f, 62f),
        )
    }

    @Test
    fun threeColumnsOneAfterTheOther() {
        assertOrder(*Array(9) { line(left = it / 3 * 230f, middle = 10f + it % 3 * 25f) })
    }

    @Test
    fun aNarrowChannelIsNoColumn() {
        assertOrder(
            line(0f, 10f), line(219f, 10f),
            line(0f, 35f), line(219f, 35f),
            line(0f, 60f), line(219f, 60f),
        )
    }

    @Test
    fun aTitleOverTwoColumnsIsFirst() {
        assertOrder(
            line(50f, 10f, length = 300f),
            line(0f, 60f), line(0f, 85f), line(0f, 110f),
            line(230f, 60f), line(230f, 85f), line(230f, 110f),
        )
    }

    @Test
    fun labelAndValueAreOneRow() {
        assertOrder(line(0f, 10f, length = 80f), line(300f, 13f), line(0f, 35f, length = 80f), line(300f, 33f))
    }

    @Test
    fun slightlySlantedRowsStayRows() {
        for (degrees in listOf(-4, 4)) {
            val level = listOf(line(0f, 10f), line(400f, 10f), line(0f, 35f), line(400f, 35f))
            val turn = Axis(radians(degrees))
            assertOrder(
                *level.map {
                    straight(
                        turn.x(it.centreX, it.centreY), turn.y(it.centreX, it.centreY),
                        it.length, it.height, radians(degrees),
                    )
                }.toTypedArray(),
            )
        }
    }

    /** A cell for each of [columns], given by left end and length, in each of [rows], one row after another. */
    private fun table(top: Float, rows: Int, vararg columns: Pair<Float, Float>, step: Float = 25f) =
        List(rows) { row -> columns.map { (left, length) -> line(left, top + row * step, length) } }.flatten()

    /** Lines of running text under one another, the last one short. */
    private fun text(left: Float, top: Float, lines: Int, step: Float = 25f) =
        List(lines) { line(left, top + it * step, length = if (it == lines - 1) 60f else 300f) }

    private fun assertOrder(expected: List<LineBox>) = assertOrder(*expected.toTypedArray())

    @Test
    fun aTableOfLabelsAndValuesIsReadRowByRow() {
        for (rows in listOf(3, 6, 12)) assertOrder(table(10f, rows, 0f to 90f, 300f to 120f))
    }

    @Test
    fun aTableWithLongValuesIsReadRowByRow() {
        assertOrder(table(10f, 6, 0f to 90f, 300f to 350f))
    }

    @Test
    fun aValueOfTwoLinesStaysWithItsLabel() {
        assertOrder(
            List(4) { row ->
                val top = 10f + row * 50
                listOf(line(0f, top, 90f), line(300f, top, 150f), line(300f, top + 25, 80f))
            }.flatten(),
        )
    }

    @Test
    fun aTableOfThreeOrFourColumnsIsReadRowByRow() {
        assertOrder(table(10f, 5, 0f to 90f, 150f to 100f, 320f to 120f))
        assertOrder(table(10f, 5, 0f to 90f, 150f to 100f, 320f to 120f, 500f to 100f))
    }

    @Test
    fun aLongLastColumnStaysInItsTable() {
        assertOrder(table(10f, 5, 0f to 90f, 150f to 100f, 320f to 300f))
    }

    @Test
    fun aTableUnderATitleIsReadRowByRow() {
        for (title in listOf(line(0f, 10f, 80f), line(50f, 10f, 350f))) {
            for (top in listOf(35f, 80f)) assertOrder(listOf(title) + table(top, 5, 0f to 90f, 300f to 120f))
        }
    }

    @Test
    fun aTableUnderAParagraphIsReadRowByRow() {
        val paragraph = List(4) { line(0f, 10f + it * 25, 420f) }
        for (top in listOf(110f, 160f)) assertOrder(paragraph + table(top, 5, 0f to 90f, 300f to 120f))
    }

    @Test
    fun aTableCutByBandsIsReadRowByRow() {
        val cells = arrayOf(0f to 90f, 300f to 120f)
        assertOrder(table(10f, 4, *cells) + table(150f, 3, *cells) + table(260f, 1, *cells) + table(310f, 2, *cells))
        assertOrder(table(10f, 5, *cells, step = 60f))
    }

    @Test
    fun aTableInsideAColumnIsReadWithThatColumn() {
        fun column(left: Float) = arrayOf(left to 90f, left + 180 to 120f)
        fun withText(left: Float) =
            text(left, 10f, lines = 3) + table(110f, 5, *column(left)) + text(left, 260f, lines = 3)

        assertOrder(text(0f, 10f, lines = 13) + withText(340f))
        assertOrder(withText(0f) + text(340f, 10f, lines = 13))
        // Nothing but a table in the column.
        for (lines in listOf(13, 20)) assertOrder(text(0f, 10f, lines) + table(10f, 8, *column(340f)))
        assertOrder(table(10f, 8, *column(0f)) + text(340f, 10f, lines = 13))
    }

    @Test
    fun columnsOfRunningTextWithAlignedRowsStayColumns() {
        assertOrder(text(0f, 10f, lines = 8) + text(340f, 10f, lines = 8))
        assertOrder(text(0f, 10f, lines = 3) + text(340f, 10f, lines = 3))
        assertOrder(text(0f, 10f, lines = 8) + text(340f, 10f, lines = 5))
    }

    @Test
    fun narrowColumnsWhoseRowsDoNotMeetStayColumns() {
        assertOrder(table(10f, 6, 0f to 150f) + table(22.5f, 6, 200f to 150f))
    }
}
