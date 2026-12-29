package io.github.dizag.trackpad.speech

import kotlin.math.sqrt

/** Tells a recording with nothing in it, which a model could still make words of. */
class QuietCheck {
    /** Looks for one loud piece, so a long silence around a short word does not hide it. */
    fun isTooQuiet(samples: FloatArray): Boolean =
        (0..samples.size - WINDOW step WINDOW).none { rms(samples, it) >= QUIETEST_SPEECH }

    private fun rms(samples: FloatArray, from: Int): Float {
        var sum = 0f
        for (i in from until from + WINDOW) sum += samples[i] * samples[i]
        return sqrt(sum / WINDOW)
    }

    private companion object {
        /** 100 ms. */
        const val WINDOW = 1600

        /** -46 dBFS: above the noise of a quiet room, well below speech near the phone. */
        const val QUIETEST_SPEECH = 0.005f
    }
}
