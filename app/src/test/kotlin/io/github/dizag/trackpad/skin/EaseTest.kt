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

    @Test
    fun settleEasesWhileTheTargetIsFartherThanTheRest() {
        assertEquals(ease(0f, 1f, 9f, FRAME), settle(0f, target = 1f, rate = 9f, seconds = FRAME, rest = 0.01f))
    }

    @Test
    fun settleTakesTheTargetItselfOnceWithinTheRestFromEitherSide() {
        assertEquals(1f, settle(0.99f, target = 1f, rate = 9f, seconds = FRAME, rest = 0.01f))
        assertEquals(0f, settle(0.01f, target = 0f, rate = 9f, seconds = FRAME, rest = 0.01f))
    }
}
