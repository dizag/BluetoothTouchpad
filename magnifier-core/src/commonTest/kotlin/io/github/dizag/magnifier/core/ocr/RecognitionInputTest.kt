package io.github.dizag.magnifier.core.ocr

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class RecognitionInputTest {
    @Test
    fun aPixelBecomesBlueGreenAndRed() {
        val strip = pictureOf(400, 48) { x, y -> if (x == 7 && y == 5) 0xFF336699.toInt() else BLACK }
        val input = RecognitionInput.of(strip)
        assertEquals(listOf(1, 3, 48, 400), input.shape)
        val plane = 48 * 400
        val pixel = 5 * 400 + 7
        assertEquals(0x99 / 127.5f - 1, input.values[pixel], 1e-5f)
        assertEquals(0x66 / 127.5f - 1, input.values[plane + pixel], 1e-5f)
        assertEquals(0x33 / 127.5f - 1, input.values[2 * plane + pixel], 1e-5f)
        assertEquals(-1f, input.values[pixel + 1], 1e-5f)
    }

    @Test
    fun aNarrowStripIsPaddedWithZeros() {
        val input = RecognitionInput.of(pictureOf(100, 48) { _, _ -> WHITE })
        assertEquals(listOf(1, 3, 48, 320), input.shape)
        assertTrue(input.values.withIndex().all { (index, value) -> value == if (index % 320 < 100) 1f else 0f })
    }
}
