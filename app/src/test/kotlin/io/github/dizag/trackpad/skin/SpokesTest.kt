package io.github.dizag.trackpad.skin

import kotlin.math.sqrt
import kotlin.test.Test
import kotlin.test.assertEquals

/** Half of the root of two: both parts of a direction half way between two axes. */
private val HALF_WAY = sqrt(0.5f)

class SpokesTest {
    @Test
    fun theyGoClockwiseFromTheTop() {
        val spokes = Spokes(count = 4, start = 0f)
        assertDirection(spokes, 0, HALF_WAY, -HALF_WAY)
        assertDirection(spokes, 1, HALF_WAY, HALF_WAY)
        assertDirection(spokes, 2, -HALF_WAY, HALF_WAY)
        assertDirection(spokes, 3, -HALF_WAY, -HALF_WAY)
    }

    @Test
    fun theyCanStartElsewhere() {
        assertDirection(Spokes(count = 4, start = 0.5f), 0, -HALF_WAY, HALF_WAY)
    }

    private fun assertDirection(spokes: Spokes, index: Int, x: Float, y: Float) {
        assertEquals(x, spokes.x[index], 0.001f)
        assertEquals(y, spokes.y[index], 0.001f)
    }
}
