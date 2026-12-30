package io.github.dizag.magnifier.core.ocr

import kotlin.math.PI
import kotlin.test.Test
import kotlin.test.assertEquals

class LineBoxTest {
    @Test
    fun aCurveIsTheSameSeenFromAnotherStretch() {
        val curve = LineCurve(floatArrayOf(3f, -2f, 5f, 1f, -4f))
        val part = curve.between(start = -0.1f, end = 1.2f)
        for (step in 0..4) {
            assertEquals(curve.offsetAt(-0.1f + 1.3f * step / 4), part.offsetAt(step / 4f), 1e-4f)
        }
    }

    @Test
    fun aLargerPictureHasTheSameLineLarger() {
        val line = straight(10f, 20f, length = 100f, height = 8f, angle = 0.2f).copy(curve = arc(5f)).scaled(2f, 2f)
        assertEquals(20f, line.centreX)
        assertEquals(40f, line.centreY)
        assertEquals(200f, line.length, 1e-3f)
        assertEquals(16f, line.height, 1e-3f)
        assertEquals(0.2f, line.angle, 1e-5f)
        assertEquals(10f, line.curve.offsetAt(1f), 1e-3f)
    }

    @Test
    fun aPictureStretchedToOneSideTurnsItsLines() {
        val line = straight(0f, 0f, length = 10f, height = 2f, angle = (PI / 4).toFloat()).scaled(1f, 0.5f)
        assertEquals(0.46365f, line.angle, 1e-4f)
        assertEquals(10f * 0.790569f, line.length, 1e-3f)
        assertEquals(10f, line.length * line.height, 1e-3f, "the area is halved")
    }
}
