package io.github.dizag.trackpad.ui.settings

import java.util.Locale
import kotlin.test.Test
import kotlin.test.assertEquals

class SpeedScaleTest {
    private val scale = SpeedScale(min = 0.25f, max = 4f)

    @Test
    fun theEndsAreTheLimits() {
        assertEquals(0.25f, scale.speedAt(0))
        assertEquals(4f, scale.speedAt(scale.steps))
    }

    @Test
    fun theMiddleIsOne() {
        assertEquals(1f, scale.speedAt(scale.steps / 2))
        assertEquals(scale.steps / 2, scale.stepOf(1f))
    }

    @Test
    fun theScaleIsLogarithmic() {
        assertEquals(0.5f, scale.speedAt(scale.steps / 4))
        assertEquals(2f, scale.speedAt(scale.steps * 3 / 4))
    }

    @Test
    fun everyStepComesBackFromItsSpeed() {
        for (step in 0..scale.steps) assertEquals(step, scale.stepOf(scale.speedAt(step)))
    }

    @Test
    fun aSpeedOutsideTheScaleSitsAtAnEnd() {
        assertEquals(0, scale.stepOf(0.01f))
        assertEquals(scale.steps, scale.stepOf(50f))
    }

    @Test
    fun neighbouringStepsReadDifferently() {
        val values = (0..scale.steps).map { speedText(scale.speedAt(it), Locale.ENGLISH) }
        assertEquals(values.size, values.distinct().size)
    }

    @Test
    fun theValueIsWrittenAsTheLanguageDoes() {
        assertEquals("1.0×", speedText(1f, Locale.ENGLISH))
        assertEquals("0.25×", speedText(0.25f, Locale.ENGLISH))
        assertEquals("4,0×", speedText(4f, Locale.forLanguageTag("bg")))
        assertEquals("1,03×", speedText(1.0281f, Locale.FRENCH))
    }
}
