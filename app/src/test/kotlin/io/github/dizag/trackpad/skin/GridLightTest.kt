package io.github.dizag.trackpad.skin

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

private const val FRAME = 1f / 60

class GridLightTest {
    private val light = GridLight(SkinConfig())

    @Test
    fun untouchedTheGridIsQuietAndAtRest() {
        assertEquals(0.3f, light.opacity)
        assertFalse(light.step(touched = false, FRAME))
    }

    @Test
    fun aTouchStartsToBrightenTheGrid() {
        assertTrue(light.step(touched = true, FRAME))
        assertEquals(between(0.3f, 1f, ease(0f, 1f, 6f, FRAME)), light.opacity)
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
        assertEquals(0.3f, light.opacity)
        assertFalse(light.step(touched = false, FRAME))
    }

    /** Five seconds of frames. */
    private fun hold(touched: Boolean) = repeat(300) { light.step(touched, FRAME) }
}
