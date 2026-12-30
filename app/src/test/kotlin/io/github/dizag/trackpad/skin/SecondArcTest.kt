package io.github.dizag.trackpad.skin

import kotlin.test.Test
import kotlin.test.assertEquals

class SecondArcTest {
    private val arc = Arc(from = 0.5f, share = 0.5f)

    @Test
    fun itFillsDuringOneSecond() {
        assertArc(seconds = 0f, from = 0f, share = 0f)
        assertArc(seconds = 0.25f, from = 0f, share = 0.25f)
        assertArc(seconds = 1f, from = 0f, share = 1f)
    }

    @Test
    fun itEmptiesFromItsStartDuringTheNext() {
        assertArc(seconds = 1.25f, from = 0.25f, share = 0.75f)
        assertArc(seconds = 2f, from = 0f, share = 0f)
    }

    @Test
    fun itDoesNotJumpAtAWholeSecond() {
        for (second in 1..60) {
            secondArc(second - 0.001f, arc)
            val before = arc.share
            secondArc(second + 0.001f, arc)
            assertEquals(before, arc.share, 0.01f, "at $second s")
        }
    }

    private fun assertArc(seconds: Float, from: Float, share: Float) {
        secondArc(seconds, arc)
        assertEquals(from, arc.from, 0.001f, "from at $seconds s")
        assertEquals(share, arc.share, 0.001f, "share at $seconds s")
    }
}
