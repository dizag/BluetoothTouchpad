package io.github.dizag.magnifier.core.voice

import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.pow
import kotlin.math.sqrt
import kotlin.math.tan

private const val HISS_FROM = 4500.0
private const val MOST_DECIBELS = 6.0

/** The share of the hiss in the sound at which it begins to be turned down, and that at which it is down fully. */
private const val HISS_BEGINS = 0.35
private const val HISS_IS_FULL = 0.65

private const val SHORTEST = 64
private const val SMOOTH_SECONDS = 0.004

/** Turns down the band of с, ш and ц where it is most of the sound: the voice says them too sharply. */
internal fun softerHiss(wave: FloatArray): FloatArray {
    if (wave.size < SHORTEST) return wave
    val high = highBand(wave)
    val highPower = DoubleArray(wave.size) { (high[it] * high[it]).toDouble() }.also(::smooth)
    val power = DoubleArray(wave.size) { wave[it].toDouble() * wave[it] }.also(::smooth)
    return FloatArray(wave.size) {
        val share = highPower[it] / (power[it] + 1e-9)
        val part = ((share - HISS_BEGINS) / (HISS_IS_FULL - HISS_BEGINS)).coerceIn(0.0, 1.0)
        val decibels = MOST_DECIBELS * part * part * (3 - 2 * part)
        (wave[it] - (1 - 10.0.pow(-decibels / 20)) * high[it]).toFloat()
    }
}

/** What is above [HISS_FROM]. It is filtered there and back, so that nothing is moved in time. */
private fun highBand(wave: FloatArray): FloatArray {
    val high = wave.copyOf()
    filter(high, high.indices)
    filter(high, high.indices.reversed())
    return high
}

/** A second-order high-pass filter, in place. */
private fun filter(wave: FloatArray, order: IntProgression) {
    val w = tan(PI * HISS_FROM / SoundShape.RATE)
    val b0 = 1 / (1 + w * sqrt(2.0) + w * w)
    val a1 = 2 * (w * w - 1) * b0
    val a2 = (1 - w * sqrt(2.0) + w * w) * b0
    var x1 = 0.0
    var x2 = 0.0
    var y1 = 0.0
    var y2 = 0.0
    for (at in order) {
        val x = wave[at].toDouble()
        val y = b0 * (x - 2 * x1 + x2) - a1 * y1 - a2 * y2
        x2 = x1
        x1 = x
        y2 = y1
        y1 = y
        wave[at] = y.toFloat()
    }
}

/** A moving average there and back, in place. */
private fun smooth(values: DoubleArray) {
    val kept = exp(-1 / (SMOOTH_SECONDS * SoundShape.RATE))
    for (order in listOf(values.indices, values.indices.reversed())) {
        var average = 0.0
        for (at in order) {
            average = kept * average + (1 - kept) * values[at]
            values[at] = average
        }
    }
}
