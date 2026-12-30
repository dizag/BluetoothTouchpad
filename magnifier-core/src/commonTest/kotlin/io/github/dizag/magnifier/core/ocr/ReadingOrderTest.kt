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

    /** Rows of name, dose and instructions; those of the rows [wrapped] take a second line. */
    private fun doses(rows: Int, wrapped: Set<Int>, second: Float = 150f) = List(rows) { row ->
        val top = 10f + row * 50
        listOf(line(0f, top, 90f), line(150f, top, 100f), line(320f, top, 300f)) +
            if (row in wrapped) listOf(line(320f, top + 25, second)) else emptyList()
    }.flatten()

    @Test
    fun instructionsOfTwoLinesStayWithTheirDose() {
        assertOrder(doses(3, wrapped = setOf(0, 2)))
        assertOrder(doses(3, wrapped = setOf(0, 2), second = 290f))
        assertOrder(doses(3, wrapped = setOf(1)))
        assertOrder(doses(6, wrapped = setOf(0, 1, 4)))
        assertOrder(doses(4, wrapped = setOf(0, 1, 2, 3)))
    }

    @Test
    fun fullSecondLinesLeaveUnevenGapsAndStayWithTheirDose() {
        var top = 10f
        assertOrder(
            listOf(true, false, true, false, false, true, false).flatMap { wrapped ->
                val row = listOf(line(0f, top, 90f), line(150f, top, 100f), line(320f, top, 300f))
                val second = if (wrapped) listOf(line(320f, top + 25, 300f)) else emptyList()
                top += if (wrapped) 64 else 39
                row + second
            },
        )
    }

    @Test
    fun aHeadingOverTheValuesIsNoPartOfTheFirst() {
        for (rows in listOf(3, 5)) for (heading in listOf(59f, 70f)) {
            val table = List(rows) { row ->
                listOf(45f to 90f, 375f to 150f).map { (x, length) -> straight(x, 100f + row * 30, length, 22f) }
            }.flatten()
            assertOrder(listOf(straight(375f, heading, 150f, 22f)) + table)
        }
    }

    /** Rows of a label at the middle of a value of [lines] lines, 25 apart, in boxes [height] high. */
    private fun centred(rows: Int, lines: List<Int>, height: Float): List<LineBox> {
        var top = 10f
        return List(rows) { row ->
            val count = lines[row % lines.size]
            val middle = top + (count - 1) * 12.5f
            val value = List(count) { straight(375f, top + it * 25, 150f, height) }
            top += count * 25
            listOf(straight(45f, middle, 90f, height)) + value
        }.flatten()
    }

    @Test
    fun aLabelBesideTheMiddleOfItsValueComesBeforeIt() {
        for (height in 20..26) for (rows in listOf(1, 2, 3, 5)) {
            for (lines in listOf(listOf(2), listOf(3), listOf(4), listOf(2, 3), listOf(3, 2, 2))) {
                assertOrder(centred(rows, lines, height.toFloat()))
            }
        }
    }

    /** Rows that all pass through one far point: the first slants [degrees] down to the right, the last as much up. */
    private fun fan(rows: Int, degrees: Float, step: Float = 36f) = List(rows) { row ->
        val angle = radians(degrees * (1 - 2f * row / (rows - 1)))
        val axis = Axis(angle)
        listOf(60f to 120f, 700f to 90f).map { (along, length) ->
            straight(axis.x(along, 0f), row * step + axis.y(along, 0f), length, 25f, angle)
        }
    }.flatten()

    @Test
    fun rowsThatFanOutAreFollowedEachAlongItsOwnSlant() {
        for (degrees in listOf(-1.5f, -1f, 1f, 1.5f)) for (rows in listOf(3, 5, 10)) assertOrder(fan(rows, degrees))
        for (degrees in listOf(-3f, -2f, 2f, 3f)) for (rows in listOf(6, 10)) assertOrder(fan(rows, degrees))
    }

    @Test
    fun whereRowsRunTogetherNoValueFollowsAWrongLabel() {
        val table = fan(3, degrees = 3f)
        val labels = table.filterIndexed { index, _ -> index % 2 == 0 }
        assertEquals(labels, ReadingOrder.of(table.reversed()).take(3))
    }

    /** Cells of one or two letters say nothing of the slant. */
    private fun digits(distance: Float, degrees: Float) = List(5) { row ->
        listOf(0f, distance).map { along ->
            val axis = Axis(radians(degrees))
            straight(axis.x(along, row * 30f), axis.y(along, row * 30f), 22f, 20f)
        }
    }.flatten()

    @Test
    fun cellsThatShowNoSlantAreReadAsTheyLineUp() {
        for (degrees in listOf(-5f, -3f, 0f, 3f, 5f)) assertOrder(digits(distance = 100f, degrees))
    }

    @Test
    fun cellsThatCouldPairEitherWayAreReadColumnByColumn() {
        for (degrees in listOf(0f, 2f)) {
            val table = digits(distance = 680f, degrees)
            val (left, right) = table.partition { it.centreX < 300f }
            assertEquals(left + right, ReadingOrder.of(table.reversed()))
        }
    }
}
