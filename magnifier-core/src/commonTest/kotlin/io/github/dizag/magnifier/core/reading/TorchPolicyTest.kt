package io.github.dizag.magnifier.core.reading

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class TorchPolicyTest {
    private val policy = TorchPolicy()

    private fun dark(timeMs: Long) = policy.onFrame(look(timeMs, light = 0f))
    private fun bright(timeMs: Long) = policy.onFrame(look(timeMs))
    private fun darkFrames(times: LongProgression): List<Boolean> = times.map { dark(it) }

    @Test
    fun comesOnAfterHalfASecondOfDarkness() {
        assertEquals(List(5) { false } + true, darkFrames(0L..500L step 100))
    }

    @Test
    fun oneDarkFrameIsNotDarkness() {
        assertFalse(bright(0))
        assertFalse(dark(100))
        assertFalse(bright(200))
        assertEquals(List(5) { false } + true, darkFrames(300L..800L step 100))
    }

    @Test
    fun itsOwnLightDoesNotTurnItOff() {
        darkFrames(0L..500L step 100)
        assertTrue((600L..5000L step 100).all { bright(it) })
    }

    @Test
    fun offByHandWinsUntilReset() {
        darkFrames(0L..500L step 100)
        policy.setByHand(false)
        assertTrue(darkFrames(600L..3000L step 100).none { it })
        policy.again()
        assertTrue(darkFrames(3100L..5000L step 100).none { it })
        policy.reset()
        assertEquals(List(5) { false } + true, darkFrames(5100L..5600L step 100))
    }

    @Test
    fun onByHandNeedsNoDarknessAndOutlivesThePage() {
        policy.setByHand(true)
        assertTrue(bright(0))
        policy.again()
        assertTrue(bright(100))
        policy.reset()
        assertFalse(bright(200))
    }

    @Test
    fun aNewPageIsJudgedAnew() {
        darkFrames(0L..500L step 100)
        policy.again()
        assertFalse(bright(600))
        assertEquals(List(5) { false } + true, darkFrames(700L..1200L step 100))
    }

    @Test
    fun framesThatAreLateOrOutOfOrderDoNotLightIt() {
        assertFalse(dark(0))
        assertFalse(dark(5000)) // nothing is known of the time between
        assertFalse(dark(4000))
        assertFalse(bright(4100)) // from the past, so it does not end the darkness
        assertEquals(List(4) { false } + true, darkFrames(5100L..5500L step 100))
        assertTrue(bright(10))
    }
}
