package io.github.dizag.trackpad.skin

import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sqrt

/**
 * How strong each of a few frequencies is in a piece of sound, by the Goertzel algorithm over
 * a Hann window. Cheaper than a Fourier transform for so few, and at any frequency. A piece
 * needs at least 2 samples, as the window of a shorter one is nothing.
 */
internal class ToneMeter(frequencies: FloatArray, soundRate: Int) {
    private val coefficients = DoubleArray(frequencies.size) { 2 * cos(2 * PI * frequencies[it] / soundRate) }
    private var window = FloatArray(0)
    private var windowSum = 0f

    /** Amplitude of a sine at the frequency of [index], in units of a sample. */
    fun amplitude(sound: ShortArray, index: Int): Float {
        if (sound.size != window.size) makeWindow(sound.size)
        val coefficient = coefficients[index]
        var last = 0.0
        var before = 0.0
        for (i in sound.indices) {
            val next = sound[i] * window[i] + coefficient * last - before
            before = last
            last = next
        }
        val power = last * last + before * before - coefficient * last * before
        // Rounding can leave a silent piece a little below nothing.
        return 2 * sqrt(power.coerceAtLeast(0.0)).toFloat() / windowSum
    }

    private fun makeWindow(size: Int) {
        window = FloatArray(size) { (0.5 - 0.5 * cos(2 * PI * it / size)).toFloat() }
        windowSum = window.sum()
    }
}
