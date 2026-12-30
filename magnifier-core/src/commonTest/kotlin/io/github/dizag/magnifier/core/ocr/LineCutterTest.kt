package io.github.dizag.magnifier.core.ocr

import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals

class LineCutterTest {
    /** Black in the upper half of [line], grey in the lower, white around it. */
    private fun twoColoured(line: LineBox): Picture {
        val upper = line.copy(height = line.height / 2, curve = line.curve.plus(-line.height / 4))
        return pictureOf(600, 400) { x, y ->
            if (covers(upper, x, y)) BLACK else if (covers(line, x, y)) GREY else WHITE
        }
    }

    /** The line comes out with its upper half at the top all along. */
    private fun assertLevel(line: LineBox) {
        val strip = LineCutter.cut(twoColoured(line), line)
        assertEquals(500 * 48 / 40, strip.width)
        assertEquals(48, strip.height)
        for (x in 4 until strip.width - 4) {
            assertEquals(BLACK, strip.pixels[4 * strip.width + x], "above at $x")
            assertEquals(BLACK, strip.pixels[21 * strip.width + x], "above the middle at $x")
            assertEquals(GREY, strip.pixels[26 * strip.width + x], "below the middle at $x")
            assertEquals(GREY, strip.pixels[43 * strip.width + x], "below at $x")
        }
    }

    @Test
    fun straightLineIsCopied() {
        val picture = pictureOf(120, 80) { x, y -> BLACK or (x shl 16) or (y shl 8) }
        val strip = LineCutter.cut(picture, straight(60f, 40f, length = 100f, height = 48f))
        assertEquals(100 to 48, strip.width to strip.height)
        val expected = pictureOf(100, 48) { x, y -> BLACK or (x + 10 shl 16) or (y + 16 shl 8) }
        assertContentEquals(expected.pixels, strip.pixels)
    }

    @Test
    fun slantedLineComesOutLevel() {
        for (degrees in listOf(-15, 15)) assertLevel(straight(300f, 200f, 500f, 40f, radians(degrees)))
    }

    @Test
    fun arcComesOutLevel() {
        for (bend in listOf(-30f, 30f)) assertLevel(straight(300f, 200f, 500f, 40f, radians(5)).copy(curve = arc(bend)))
    }

    @Test
    fun outsideThePictureIsTheNearestEdge() {
        val picture = pictureOf(20, 20) { x, _ -> if (x < 10) BLACK else GREY }
        val strip = LineCutter.cut(picture, straight(10f, 0f, length = 48f, height = 48f))
        assertEquals(BLACK, strip.pixels.first())
        assertEquals(GREY, strip.pixels.last())
    }

    private companion object {
        const val GREY = 0xFF808080.toInt()
    }
}
