package io.github.dizag.trackpad.skin

import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sqrt

/**
 * How strong each band of the sound is. The bands are evenly spaced on a logarithmic scale
 * and each reaches the geometric middle to its neighbours, the outermost ones only their own
 * frequency on the outer side. A band is as strong as the strongest of the tones it probes:
 * its own frequency and others up to both edges, no further apart than the window can hear.
 */
internal class BandMeter(config: SkinConfig) {
    private val meter: ToneMeter

    /** The tones of band i are those from `starts[i]` up to `starts[i + 1]`. */
    private val starts = IntArray(config.bands + 1)

    init {
        val step = (config.highestFrequency / config.lowestFrequency).pow(1 / (config.bands - 1f))
        val centres = FloatArray(config.bands) { config.lowestFrequency * step.pow(it) }
        val tones = ArrayList<Float>()
        for (band in centres.indices) {
            val centre = centres[band]
            val lower = sqrt(centre * centres[max(band - 1, 0)])
            val upper = sqrt(centre * centres[min(band + 1, centres.lastIndex)])
            for (edge in floatArrayOf(lower, upper)) {
                val parts = ceil(abs(edge - centre) / config.toneSpacing).toInt()
                for (part in 1..parts) tones.add(centre + (edge - centre) * part / parts)
            }
            tones.add(centre)
            starts[band + 1] = tones.size
        }
        meter = ToneMeter(tones.toFloatArray(), config.soundRate)
    }

    /** Amplitude of the strongest tone of [band], in units of a sample. */
    fun amplitude(sound: ShortArray, band: Int): Float {
        var strongest = 0f
        for (tone in starts[band] until starts[band + 1]) strongest = max(strongest, meter.amplitude(sound, tone))
        return strongest
    }
}
