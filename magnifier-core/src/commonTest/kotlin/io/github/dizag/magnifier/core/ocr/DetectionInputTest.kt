package io.github.dizag.magnifier.core.ocr

import kotlin.test.Test
import kotlin.test.assertEquals

class DetectionInputTest {
    private fun shapeOf(width: Int, height: Int) = DetectionInput.of(pictureOf(width, height) { _, _ -> WHITE }).shape

    @Test
    fun aPixelBecomesBlueGreenAndRed() {
        val input = DetectionInput.of(pictureOf(32, 32) { _, _ -> 0xFF336699.toInt() })
        assertEquals((0x99 / 255f - 0.485f) / 0.229f, input.values[0], 1e-5f)
        assertEquals((0x66 / 255f - 0.456f) / 0.224f, input.values[32 * 32], 1e-5f)
        assertEquals((0x33 / 255f - 0.406f) / 0.225f, input.values[2 * 32 * 32], 1e-5f)
    }

    @Test
    fun theLongSideIsAtMost1600() {
        assertEquals(listOf(1, 3, 1184, 1600), shapeOf(3200, 2400))
        assertEquals(listOf(1, 3, 1600, 800), shapeOf(1600, 3200))
    }

    @Test
    fun aSmallPictureIsNotEnlarged() {
        assertEquals(listOf(1, 3, 320, 640), shapeOf(671, 351))
    }

    @Test
    fun aSideIsNeverZero() {
        assertEquals(listOf(1, 3, 32, 1600), shapeOf(3200, 10))
        assertEquals(listOf(1, 3, 32, 32), shapeOf(1, 1))
    }
}
