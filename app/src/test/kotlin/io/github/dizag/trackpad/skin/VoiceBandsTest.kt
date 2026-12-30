package io.github.dizag.trackpad.skin

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** 20 ms at 16 kHz, as the microphone gives it. */
private const val PIECE = 320

class VoiceBandsTest {
    private val config = SkinConfig()
    private val bands = VoiceBands(config)

    @Test
    fun silenceIsFlat() {
        settle(ShortArray(PIECE))
        for (height in bands.heights) assertEquals(0f, height, 0.001f)
        assertEquals(0f, bands.level, 0.001f)
    }

    @Test
    fun aToneRaisesItsBandMost() {
        settle(tone(frequency = 1000f, amplitude = 8000f))
        val nearest = (0 until config.bands).minBy { abs(frequency(it) - 1000f) }
        assertEquals(72, bands.heights.size)
        val highest = bands.heights.max()
        assertEquals(listOf(nearest, 71 - nearest), bands.heights.indices.filter { bands.heights[it] == highest })
        for (i in bands.heights.indices) assertEquals(bands.heights[i], bands.heights[71 - i])
    }

    @Test
    fun louderIsHigher() {
        val peaks = listOf(80f, 800f, 8000f).map { peak(amplitude = it) }
        assertTrue(peaks[0] < peaks[1] && peaks[1] < peaks[2], "$peaks")
    }

    @Test
    fun quietStaysLow() {
        // -42.5 dB of full scale is half way from the floor at -65 to the ceiling at -20.
        val amplitude = 32768f * 10f.pow(-42.5f / 20)
        settle(tone(frequency(20), amplitude))
        assertEquals(0.354f, bands.heights[20], 0.01f)
    }

    @Test
    fun theLevelFollowsTheWholeSound() {
        // The mean square root of a sine is its amplitude over the root of two.
        val amplitude = 32768f * 10f.pow(-42.5f / 20) * sqrt(2f)
        settle(tone(frequency = 1000f, amplitude))
        assertEquals(0.354f, bands.level, 0.01f)
    }

    @Test
    fun fullScaleStaysWithinOne() {
        settle(ShortArray(PIECE) { if (it / 8 % 2 == 0) 32767 else -32767 })
        for (value in bands.heights + bands.level) assertTrue(value in 0f..1f, "$value")
        assertEquals(1f, bands.level, 0.001f)
    }

    @Test
    fun itRisesFasterThanItFalls() {
        val sound = tone(frequency = 1000f, amplitude = 800f)
        val full = peak(amplitude = 800f)
        bands.silence()
        settle()
        bands.hear(sound)
        bands.step(0.05f)
        val up = bands.heights.max() / full
        settle()
        bands.silence()
        bands.step(0.05f)
        val down = 1 - bands.heights.max() / full
        assertTrue(up > down, "up $up, down $down")
    }

    @Test
    fun itRestsOnceItHasArrived() {
        bands.hear(tone(frequency = 1000f, amplitude = 8000f))
        assertTrue(bands.step(0.016f))
        settle()
        assertFalse(bands.step(0.016f))
        bands.silence()
        assertTrue(bands.step(0.016f))
        settle()
        assertFalse(bands.step(0.016f))
    }

    @Test
    fun aShortPieceIsAccepted() {
        for (size in listOf(0, 5, PIECE, 5)) {
            bands.hear(ShortArray(size) { 1000 })
            bands.step(0.016f)
            assertTrue(bands.heights.all { it in 0f..1f } && bands.level in 0f..1f)
        }
    }

    private fun peak(amplitude: Float): Float {
        settle(tone(frequency = 1000f, amplitude))
        return bands.heights.max()
    }

    private fun settle(sound: ShortArray) {
        bands.hear(sound)
        settle()
    }

    private fun settle() = repeat(10) { bands.step(1f) }

    private fun frequency(band: Int) = 100f * 60f.pow(band / 35f)

    private fun tone(frequency: Float, amplitude: Float) = ShortArray(PIECE) {
        (amplitude * sin(2 * PI * frequency * it / 16000)).roundToInt().toShort()
    }
}
