package io.github.dizag.trackpad.speech

import kotlin.math.PI
import kotlin.math.sin
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class QuietCheckTest {
    private val check = QuietCheck()

    private fun tone(amplitude: Float, size: Int) =
        FloatArray(size) { amplitude * sin(2 * PI * 440 * it / 16_000).toFloat() }

    @Test
    fun silenceAndNothingAreTooQuiet() {
        assertTrue(check.isTooQuiet(FloatArray(32_000)))
        assertTrue(check.isTooQuiet(FloatArray(0)))
    }

    @Test
    fun faintNoiseOfARoomIsTooQuiet() {
        assertTrue(check.isTooQuiet(tone(0.002f, 32_000)))
    }

    @Test
    fun speechLevelIsNot() {
        assertFalse(check.isTooQuiet(tone(0.05f, 32_000)))
    }

    @Test
    fun aShortWordInALongSilenceIsNotLost() {
        val samples = FloatArray(16_000 * 30)
        tone(0.05f, 3200).copyInto(samples, destinationOffset = 100_000)

        assertFalse(check.isTooQuiet(samples))
    }

    @Test
    fun aSingleClickIsTooQuiet() {
        val samples = FloatArray(32_000)
        samples[500] = 0.1f

        assertTrue(check.isTooQuiet(samples))
    }
}
