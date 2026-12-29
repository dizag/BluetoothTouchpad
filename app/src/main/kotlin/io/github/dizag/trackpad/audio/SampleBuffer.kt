package io.github.dizag.trackpad.audio

/** The sound of one recording, in memory. One thread fills it while another takes it. */
class SampleBuffer {
    private var samples = FloatArray(INITIAL_SIZE)
    private var size = 0

    /** Adds the first [count] of [pcm], turned into -1..1. */
    @Synchronized
    fun append(pcm: ShortArray, count: Int) {
        if (size + count > samples.size) samples = samples.copyOf(maxOf(samples.size * 2, size + count))
        for (i in 0 until count) samples[size + i] = pcm[i] / FULL_SCALE
        size += count
    }

    @Synchronized
    fun toFloatArray(): FloatArray = samples.copyOf(size)

    private companion object {
        const val INITIAL_SIZE = 16_000
        const val FULL_SCALE = 32768f
    }
}
