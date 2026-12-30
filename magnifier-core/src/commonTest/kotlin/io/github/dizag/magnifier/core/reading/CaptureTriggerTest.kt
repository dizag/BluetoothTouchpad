package io.github.dizag.magnifier.core.reading

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class CaptureTriggerTest {
    private val trigger = CaptureTrigger()

    /** The times at which a photo is taken when sharp and still frames come every 100 ms. */
    private fun captures(times: IntProgression): List<Int> = times.filter { trigger.onFrame(look(it.toLong())) }

    @Test
    fun capturesOnceAfterItWasSharpAndStillLongEnough() {
        assertEquals(listOf(600), captures(0..3000 step 100))
    }

    @Test
    fun oneBlurredFrameStartsTheCountAgain() {
        captures(0..500 step 100)
        assertFalse(trigger.onFrame(look(550, sharpness = 0f)))
        assertEquals(listOf(1200), captures(600..2000 step 100))
    }

    @Test
    fun oneMovedFrameStartsTheCountAgain() {
        captures(0..500 step 100)
        assertFalse(trigger.onFrame(look(550, movement = 1f)))
        assertEquals(listOf(1200), captures(600..2000 step 100))
    }

    @Test
    fun capturesAgainOnlyWhenToldAndFromANewCount() {
        captures(0..1000 step 100)
        trigger.again()
        assertEquals(listOf(1700), captures(1100..3000 step 100))
    }

    @Test
    fun whatHappenedInALongGapIsNotKnownSoTheCountStartsAgain() {
        assertFalse(trigger.onFrame(look(0)))
        assertFalse(trigger.onFrame(look(5000)))
        assertEquals(listOf(5600), captures(5100..7000 step 100))
    }

    @Test
    fun aFrameFromThePastIsNotCounted() {
        captures(0..500 step 100)
        assertFalse(trigger.onFrame(look(200, sharpness = 0f)))
        assertFalse(trigger.onFrame(look(-900)))
        assertTrue(trigger.onFrame(look(600)))
    }

    @Test
    fun thresholdsThemselvesAreGoodEnough() {
        val edge = { time: Long -> look(time, AimingLimits.SHARP_FROM, AimingLimits.STILL_UP_TO) }
        assertEquals(listOf(600L), (0L..900L step 100).filter { trigger.onFrame(edge(it)) })
    }
}
