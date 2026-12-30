package io.github.dizag.trackpad.skin

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class VoiceTraceTest {
    private val config = SkinConfig()
    private val trace = VoiceTrace(config)

    @Test
    fun aQuieterPieceDoesNotLowerTheLine() {
        trace.hear(second = 0, loudness = 0.8f)
        trace.hear(second = 0, loudness = 0.2f)
        settle()
        assertEquals(0.8f, trace.heights[0])
    }

    @Test
    fun eachSecondHasItsOwnLine() {
        assertEquals(60, trace.heights.size)
        trace.hear(second = 1, loudness = 0.3f)
        trace.hear(second = 2, loudness = 0.6f)
        settle()
        assertEquals(listOf(0f, 0.3f, 0.6f, 0f), trace.heights.take(4))
    }

    @Test
    fun aSecondPastTheLastGoesToTheLast() {
        trace.hear(second = 60, loudness = 0.4f)
        trace.hear(second = 75, loudness = 0.5f)
        settle()
        assertEquals(0.5f, trace.heights.last())
        assertTrue(trace.heights.dropLast(1).all { it == 0f })
    }

    @Test
    fun aLineComesSmoothly() {
        trace.hear(second = 0, loudness = 1f)
        assertEquals(0f, trace.heights[0])

        trace.step(FRAME)

        assertEquals(ease(0f, 1f, config.riseRate, FRAME), trace.heights[0])
    }

    @Test
    fun clearEmptiesAtOnceAndForGood() {
        trace.hear(second = 0, loudness = 1f)
        trace.step(FRAME)

        trace.clear()

        assertTrue(trace.heights.all { it == 0f })
        settle()
        assertTrue(trace.heights.all { it == 0f })
    }

    private fun settle() = trace.step(1f)
}
