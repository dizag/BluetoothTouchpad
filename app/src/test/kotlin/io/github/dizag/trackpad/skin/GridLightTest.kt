package io.github.dizag.trackpad.skin

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class GridLightTest {
    private val config = SkinConfig()
    private val light = GridLight(config)

    @Test
    fun untouchedTheGridIsQuietAndAtRest() {
        assertEquals(config.gridAtRest, light.opacity)
        assertFalse(light.step(touched = false, FRAME))
    }

    @Test
    fun aTouchStartsToBrightenTheGrid() {
        assertTrue(light.step(touched = true, FRAME))
        assertEquals(between(config.gridAtRest, 1f, ease(0f, 1f, config.litRate, FRAME)), light.opacity)
    }

    @Test
    fun aHeldFingerBringsTheFullLookAndThenNothingMoves() {
        hold(touched = true)

        assertEquals(1f, light.opacity)
        assertFalse(light.step(touched = true, FRAME))
    }

    @Test
    fun afterTheFingerTheGridFadesSlowlyToRest() {
        hold(touched = true)

        assertTrue(light.step(touched = false, FRAME))
        assertTrue(light.opacity > 0.95f)

        hold(touched = false)
        assertEquals(config.gridAtRest, light.opacity)
        assertFalse(light.step(touched = false, FRAME))
    }

    /** Five seconds of frames. */
    private fun hold(touched: Boolean) = repeat((5 / FRAME).toInt()) { light.step(touched, FRAME) }
}
