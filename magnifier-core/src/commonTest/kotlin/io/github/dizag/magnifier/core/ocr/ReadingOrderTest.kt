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
}
