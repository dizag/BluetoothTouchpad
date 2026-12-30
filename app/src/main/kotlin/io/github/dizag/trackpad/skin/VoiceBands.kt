package io.github.dizag.trackpad.skin

import kotlin.math.log10
import kotlin.math.pow
import kotlin.math.sqrt

private const val FULL_SCALE = 32768f

/**
 * The heights of the bars around a circle, 0..1, from pieces of sound. They are mirrored:
 * the first and the last bar show the lowest band, the two in the middle the highest.
 * [hear] and [step] allocate nothing while the pieces keep their length.
 */
class VoiceBands(private val config: SkinConfig) {
    val heights = FloatArray(2 * config.bands)

    /** 0..1, of the whole sound. */
    var level = 0f
        private set

    /** 0..1, of the newest piece, where [level] comes to smoothly. */
    var loudness = 0f
        private set

    private val meter = BandMeter(config)
    private val targets = FloatArray(config.bands)

    fun hear(sound: ShortArray) {
        // Less than two samples say nothing about any frequency.
        if (sound.size < 2) return
        for (band in targets.indices) targets[band] = loudnessOf(meter.amplitude(sound, band))
        var squares = 0.0
        for (sample in sound) squares += sample.toDouble() * sample
        loudness = loudnessOf(sqrt(squares / sound.size).toFloat())
    }

    fun silence() {
        targets.fill(0f)
        loudness = 0f
    }

    /** False once at rest. */
    fun step(seconds: Float): Boolean {
        level = follow(level, loudness, seconds)
        var moving = level != loudness
        for (band in targets.indices) {
            val height = follow(heights[band], targets[band], seconds)
            heights[band] = height
            heights[heights.lastIndex - band] = height
            if (height != targets[band]) moving = true
        }
        return moving
    }

    private fun follow(value: Float, target: Float, seconds: Float): Float =
        settle(value, target, if (target > value) config.riseRate else config.fallRate, seconds, config.restHeight)

    /** 0..1 for an amplitude in units of a sample. */
    private fun loudnessOf(amplitude: Float): Float {
        val decibels = 20 * log10(amplitude / FULL_SCALE)
        val share = (decibels - config.floorDb) / (config.ceilingDb - config.floorDb)
        return share.coerceIn(0f, 1f).pow(config.loudnessPower)
    }
}
