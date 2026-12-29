package io.github.dizag.trackpad.speech

/** The silence a model needs to hear a recording whole: [before] and [after] it, and [shortest] in all. */
data class SilenceAround(val before: Int = 0, val after: Int = 0, val shortest: Int = 0) {
    fun addTo(samples: FloatArray): FloatArray {
        val size = maxOf(before + samples.size + after, shortest)
        if (size == samples.size) return samples
        return FloatArray(size).also { samples.copyInto(it, before) }
    }
}
