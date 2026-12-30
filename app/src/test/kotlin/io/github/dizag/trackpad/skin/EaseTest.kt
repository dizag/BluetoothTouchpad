package io.github.dizag.trackpad.skin

import kotlin.test.Test
import kotlin.test.assertEquals

class EaseTest {
    @Test
    fun easeIsTheSameAtAnyFrameRate() {
        var often = 0f
        repeat(10) { often = ease(often, target = 1f, rate = 9f, seconds = 0.01f) }
        assertEquals(ease(0f, target = 1f, rate = 9f, seconds = 0.1f), often, 0.001f)
    }

    @Test
    fun easeCoversTheShareOfTheWayThatTheRateGives() {
        assertEquals(0.593f, ease(0f, target = 1f, rate = 9f, seconds = 0.1f), 0.001f)
    }
}
