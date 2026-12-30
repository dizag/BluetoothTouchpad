package io.github.dizag.magnifier.camera

import kotlin.test.Test
import kotlin.test.assertEquals

class ZoomTest {
    @Test
    fun opensAtTwiceTheSize() = assertEquals(2f, Zoom(0.5f, 10f).ratio)

    @Test
    fun opensAtWhatTheCameraHas() {
        assertEquals(1.5f, Zoom(1f, 1.5f).ratio)
        assertEquals(3f, Zoom(3f, 5f).ratio)
    }

    @Test
    fun opensWhereItIsTold() = assertEquals(1f, Zoom(1f, 8f, opening = 1f).ratio)

    @Test
    fun growsWithTheFingersFromWhereItIs() {
        val zoom = Zoom(1f, 10f)
        assertEquals(3f, zoom.by(1.5f))
        assertEquals(6f, zoom.by(2f))
        assertEquals(1.5f, zoom.by(0.25f))
    }

    @Test
    fun stopsAtTheLimitsAndComesBackAtOnce() {
        val zoom = Zoom(1f, 10f)
        assertEquals(10f, zoom.by(100f))
        assertEquals(5f, zoom.by(0.5f))
        assertEquals(1f, zoom.by(0.001f))
    }

    @Test
    fun aFactorThatIsNoNumberChangesNothing() {
        val zoom = Zoom(1f, 10f)
        assertEquals(2f, zoom.by(Float.NaN))
        assertEquals(2f, zoom.by(Float.POSITIVE_INFINITY))
    }
}
