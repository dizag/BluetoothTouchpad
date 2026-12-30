package io.github.dizag.magnifier.core.ocr

import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals

class PictureTest {
    /** 1 2 3 above 4 5 6. */
    private val picture = Picture(3, 2, intArrayOf(1, 2, 3, 4, 5, 6))

    private fun assertPicture(width: Int, height: Int, pixels: List<Int>, actual: Picture) {
        assertEquals(width to height, actual.width to actual.height)
        assertContentEquals(pixels.toIntArray(), actual.pixels)
    }

    @Test
    fun turnsClockwise() {
        assertPicture(3, 2, listOf(1, 2, 3, 4, 5, 6), picture.turned(0))
        assertPicture(2, 3, listOf(4, 1, 5, 2, 6, 3), picture.turned(1))
        assertPicture(3, 2, listOf(6, 5, 4, 3, 2, 1), picture.turned(2))
        assertPicture(2, 3, listOf(3, 6, 2, 5, 1, 4), picture.turned(3))
    }

    @Test
    fun halfTheSizeIsTheMeanOfFour() {
        val colours = intArrayOf(0xFF102030.toInt(), 0xFF304050.toInt(), 0xFF102030.toInt(), 0xFF304050.toInt())
        assertPicture(1, 1, listOf(0xFF203040.toInt()), Picture(2, 2, colours).scaled(1, 1))
    }

    @Test
    fun theSameSizeIsTheSamePicture() {
        assertPicture(3, 2, listOf(1, 2, 3, 4, 5, 6), picture.scaled(3, 2))
    }
}
