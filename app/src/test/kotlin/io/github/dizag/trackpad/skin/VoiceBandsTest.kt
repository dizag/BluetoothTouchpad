package io.github.dizag.trackpad.skin

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.ln
import kotlin.math.log10
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals
import kotlin.test.assertTrue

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
        val nearest = (0 until config.bands).minBy { abs(frequency(it) - 1000f) }
        settle(tone(frequency(nearest), amplitude(share = 0.5f)))
        assertEquals(2 * config.bands, bands.heights.size)
        val highest = bands.heights.max()
        assertTrue(highest < 1f, "clipped")
        val mirrored = bands.heights.lastIndex - nearest
        assertEquals(listOf(nearest, mirrored), bands.heights.indices.filter { bands.heights[it] == highest })
        for (i in bands.heights.indices) assertEquals(bands.heights[i], bands.heights[bands.heights.lastIndex - i])
    }

    @Test
    fun aToneBetweenTwoBandsIsHeardAsWellAsOnOne() {
        for (band in 0 until config.bands - 1) {
            assertHeard((frequency(band) + frequency(band + 1)) / 2)
        }
    }

    @Test
    fun everyToneFromTheLowestToTheHighestMovesABar() {
        var frequency = config.lowestFrequency
        while (frequency <= config.highestFrequency) {
            assertHeard(frequency)
            frequency += 7f
        }
    }

    /**
     * A fixed number on purpose, so that probes set too far apart fail here. Half way between
     * two probes the window has lost 1.4 dB at 50 Hz apart, a dip of 0.04, and 6 dB at 100 Hz
     * apart, a dip of 0.17.
     */
    @Test
    fun aGlidingToneDoesNotPulse() {
        val tops = ArrayList<Float>()
        var frequency = config.lowestFrequency
        while (frequency <= config.highestFrequency) {
            bands.silence()
            settle()
            settle(tone(frequency, amplitude(share = 0.75f)))
            tops.add(bands.heights.max())
            frequency += 7f
        }
        assertTrue(tops.max() - tops.min() <= 0.08f, "from ${tops.min()} to ${tops.max()}")
    }

    @Test
    fun louderIsHigher() {
        val peaks = listOf(0.25f, 0.5f, 0.75f).map { peak(amplitude(share = it)) }
        assertTrue(peaks[0] < peaks[1] && peaks[1] < peaks[2], "$peaks")
    }

    @Test
    fun quietStaysLow() {
        settle(tone(frequency(20), amplitude(share = 0.5f)))
        assertEquals(0.5f.pow(config.loudnessPower), bands.heights[20], 0.01f)
    }

    @Test
    fun theLevelFollowsTheWholeSound() {
        // The mean square root of a sine is its amplitude over the root of two.
        settle(tone(frequency = 1000f, amplitude(share = 0.5f) * sqrt(2f)))
        assertEquals(0.5f.pow(config.loudnessPower), bands.level, 0.01f)
    }

    @Test
    fun theLoudnessIsOfTheNewestPieceAtOnce() {
        val sound = tone(frequency = 1000f, amplitude(share = 0.5f) * sqrt(2f))
        bands.hear(sound)
        assertEquals(0.5f.pow(config.loudnessPower), bands.loudness, 0.01f)

        bands.hear(ShortArray(PIECE))
        assertEquals(0f, bands.loudness)

        bands.hear(sound)
        bands.silence()
        assertEquals(0f, bands.loudness)
    }

    @Test
    fun fullScaleStaysWithinOne() {
        settle(ShortArray(PIECE) { if (it / 8 % 2 == 0) 32767 else -32767 })
        for (value in bands.heights + bands.level) assertTrue(value in 0f..1f, "$value")
        assertEquals(1f, bands.level, 0.001f)
    }

    @Test
    fun itRisesFasterThanItFalls() {
        val sound = tone(frequency = 1000f, amplitude(share = 0.5f))
        val full = peak(amplitude(share = 0.5f))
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
        assertRestsAfterMoving(config.riseRate)
        assertEquals(bands.loudness, bands.level)

        bands.silence()
        assertRestsAfterMoving(config.fallRate)
        assertTrue(shown().all { it == 0f })
    }

    /** Runs only until [SkinConfig.restHeight] is reached at [rate]: without it the bands would still move. */
    private fun assertRestsAfterMoving(rate: Float) {
        val before = shown()
        bands.step(FRAME)
        assertNotEquals(before, shown())

        repeat(ceil(ln(1 / config.restHeight) / rate / FRAME).toInt()) { bands.step(FRAME) }
        val settled = shown()
        bands.step(FRAME)
        assertEquals(settled, shown())
    }

    /** Everything that is seen of the bands now. */
    private fun shown() = bands.heights.toList() + bands.level

    @Test
    fun aShortPieceIsAccepted() {
        for (size in listOf(0, 5, PIECE, 5)) {
            bands.hear(ShortArray(size) { 1000 })
            bands.step(FRAME)
            assertTrue(bands.heights.all { it in 0f..1f } && bands.level in 0f..1f)
        }
    }

    /**
     * A tone is at most half a spacing from a probed one, where the Hann window has lost
     * [worstLoss] of its amplitude. The bar may be lower by no more than that.
     */
    private fun assertHeard(frequency: Float) {
        val share = 0.75f
        bands.silence()
        settle()
        settle(tone(frequency, amplitude(share)))
        val range = config.ceilingDb - config.floorDb
        val least = (share + 20 * log10(1 - worstLoss) / range).pow(config.loudnessPower)
        val highest = bands.heights.max()
        assertTrue(highest >= least - 0.01f, "$frequency Hz gives $highest, at least $least expected")
    }

    /** The part of its amplitude that a tone half a spacing away from the probed one loses. */
    private val worstLoss: Float = run {
        val bins = config.toneSpacing / 2 * PIECE / config.soundRate
        var real = 0.0
        var imaginary = 0.0
        var sum = 0.0
        for (i in 0 until PIECE) {
            val window = 0.5 - 0.5 * cos(2 * PI * i / PIECE)
            real += window * cos(2 * PI * bins * i / PIECE)
            imaginary += window * sin(2 * PI * bins * i / PIECE)
            sum += window
        }
        (1 - hypot(real, imaginary) / sum).toFloat()
    }

    /** Of a sine whose loudness is [share] of the way from the floor to the ceiling. */
    private fun amplitude(share: Float) =
        32768f * 10f.pow((config.floorDb + share * (config.ceilingDb - config.floorDb)) / 20)

    private fun peak(amplitude: Float): Float {
        settle(tone(frequency = 1000f, amplitude))
        return bands.heights.max()
    }

    private fun settle(sound: ShortArray) {
        bands.hear(sound)
        settle()
    }

    private fun settle() = repeat(10) { bands.step(1f) }

    private fun frequency(band: Int) =
        config.lowestFrequency * (config.highestFrequency / config.lowestFrequency).pow(band / (config.bands - 1f))

    private fun tone(frequency: Float, amplitude: Float) = ShortArray(PIECE) {
        (amplitude * sin(2 * PI * frequency * it / config.soundRate)).roundToInt().toShort()
    }
}
