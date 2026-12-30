package io.github.dizag.magnifier.core.ocr

import kotlin.test.Test
import kotlin.test.assertEquals

class SlantFinderTest {
    /** How far down its row each of [lines] is, from the first. */
    private fun rows(lines: List<LineBox>): List<Float> {
        val slant = SlantFinder.of(lines)
        val rows = lines.map { slant.placeOf(it).middle }
        return rows.map { it - rows.first() }
    }

    private fun assertRows(expected: List<Float>, lines: List<LineBox>) =
        rows(lines).forEachIndexed { index, row -> assertEquals(expected[index], row, 1f, "line $index") }

    /** Lines in one column, each further to the right, on rows that slant by [degrees]. */
    private fun stairs(degrees: Float, length: Float) = List(5) { row ->
        val axis = Axis(radians(degrees))
        straight(axis.x(row * 15f, row * 30f), axis.y(row * 15f, row * 30f), length, 20f, radians(degrees))
    }

    @Test
    fun withoutLinesBesideOneAnotherTheMarksAreBelieved() {
        for (degrees in listOf(-4f, 0f, 4f)) assertRows(List(5) { it * 30f }, stairs(degrees, length = 80f))
    }

    @Test
    fun lettersInOneColumnAreTakenForLevel() {
        assertRows(List(5) { it * 30f }, stairs(degrees = 0f, length = 22f))
    }

    @Test
    fun aStrokeAcrossThePageSaysNothingOfTheSlant() {
        val table = List(4) { row -> listOf(60f, 640f).map { straight(it, row * 30f, 90f, 20f) } }.flatten()
        val stroke = straight(350f, 45f, 500f, 10f, radians(30f))
        assertRows(List(4) { listOf(it * 30f, it * 30f) }.flatten() + 45f, table + stroke)
    }
}
