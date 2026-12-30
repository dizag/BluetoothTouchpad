package io.github.dizag.magnifier.core.ocr

import kotlin.math.hypot
import kotlin.test.Test
import kotlin.test.assertEquals

/** Tables whose cells are too short to show the slant of the page, so that a header or a title alone may show it. */
class DigitTableTest {
    /** The middle of the picture is [down] above the row of the line, which slants by [degrees]. */
    private fun onPage(along: Float, down: Float, length: Float, height: Float, degrees: Float): LineBox {
        val axis = Axis(radians(degrees))
        return straight(500f + axis.x(along, 0f), 300f + down + axis.y(along, 0f), length, height, radians(degrees))
    }

    /** Its box says nothing of the slant. */
    private fun digit(along: Float, down: Float, degrees: Float, length: Float = 16f, height: Float = 20f): LineBox =
        onPage(along, down, length, height, degrees).run { straight(centreX, centreY, length, height) }

    /** Where the columns are, evenly around the middle. */
    private fun columns(count: Int, apart: Float) = List(count) { (it - (count - 1) / 2f) * apart }

    private fun assertOrder(expected: List<LineBox>, message: String) {
        val got = ReadingOrder.of(expected.reversed()).map { expected.indexOf(it) }
        assertEquals(expected.indices.toList(), got, message)
    }

    /** The marks as the finder sees them, in the order in which they are given. */
    private fun assertDrawnOrder(marks: List<LineBox>, message: String) {
        val found = LineFinder().find(maskOf(1000, 600, *marks.toTypedArray()))
        val got = ReadingOrder.of(found).map { line ->
            marks.indices.minBy { hypot(marks[it].centreX - line.centreX, marks[it].centreY - line.centreY) }
        }
        assertEquals(marks.indices.toList(), got, message)
    }

    private val tilts = List(13) { it / 2f - 3 }

    @Test
    fun digitsUnderAHeaderOfWordsAreReadRowByRow() {
        for (count in listOf(2, 3)) for (apart in listOf(150f, 300f)) for (rows in listOf(3, 6)) for (tilt in tilts) {
            val header = columns(count, apart).mapIndexed { index, along ->
                onPage(along, -150f, 80f + 10 * index, 10f, tilt)
            }
            val digits = List(rows) { row ->
                columns(count, apart).map { onPage(it, -105f + row * 45, 8f, 10f, tilt) }
            }.flatten()
            assertDrawnOrder(header + digits, "$count columns $apart apart, $rows rows at $tilt degrees")
        }
    }

    @Test
    fun aHeaderWhoseWordsDifferALittleSaysLittleOfTheFan() {
        for ((down, degrees) in listOf(0f to 0f, 0.5f to 0f, 0.5f to 0.3f, -0.5f to 0.3f, 1f to 0.3f)) {
            val header = listOf(
                straight(200f, 100f, 120f, 30f, radians(degrees)),
                straight(500f, 100f + down, 110f, 30f, radians(-degrees)),
            )
            val digits = List(4) { row -> listOf(200f, 500f).map { straight(it, 150f + row * 50, 28f, 32f) } }.flatten()
            assertOrder(header + digits, "words $down lower and $degrees degrees off")
        }
    }

    /** Nothing is above or below, so there is no reach to hold a fan by. */
    @Test
    fun oneRowAtOneHeightShowsNoFan() {
        val words = listOf(100f, 300f, 500f).map { straight(it, 100f, 80f, 20f) }
        val page = SlantFinder.of(words)
        for (word in words) assertEquals(0f, page.placeOf(word).middle, 0.01f)
        assertOrder(words, "words")
        assertOrder(listOf(100f, 300f, 500f).map { straight(it, 100f, 16f, 20f) }, "digits")
    }

    @Test
    fun digitsUnderOneLongLineAreReadRowByRow() {
        for (rows in listOf(2, 3, 5)) for (tilt in tilts) {
            val title = onPage(0f, -100f, 400f, 24f, tilt)
            val digits = List(rows) { row ->
                columns(2, apart = 300f).map { digit(it, -55f + row * 45, tilt) }
            }.flatten()
            assertOrder(listOf(title) + digits, "$rows rows at $tilt degrees")
        }
    }

    @Test
    fun aTableUnderAWideTitleIsReadRowByRow() {
        for (rows in listOf(3, 4, 6)) for (tilt in tilts) {
            val title = onPage(0f, -90f, 800f, 10f, tilt)
            val cells = List(rows) { row -> listOf(-340f, 340f).map { digit(it, -30f + row * 30, tilt, 14f, 10f) } }
            assertOrder(listOf(title) + cells.flatten(), "$rows rows at $tilt degrees")
        }
    }

    /** Then nothing is known of the fan either, and columns are safer. */
    @Test
    fun aFannedTableOfDigitsAloneIsReadColumnByColumn() {
        for (tilt in listOf(-1f, 0f, 1f)) for (fan in listOf(-1.5f, 1.5f)) {
            val cells = List(4) { row ->
                val fromMiddle = row - 1.5f
                listOf(-340f, 340f).map { digit(it, fromMiddle * 30, tilt + fan * fromMiddle / 1.5f, 14f, 10f) }
            }
            assertOrder(cells.map { it[0] } + cells.map { it[1] }, "$tilt +- $fan degrees")
        }
    }
}
