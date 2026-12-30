package io.github.dizag.trackpad.skin

import kotlin.math.max

/** The loudest moment of each second of a recording. Allocates nothing once made. */
class VoiceTrace(private val config: SkinConfig) {
    /** One for each second, 0..1. */
    val heights = FloatArray(config.traceSeconds)

    private val loudest = FloatArray(heights.size)

    fun clear() {
        heights.fill(0f)
        loudest.fill(0f)
    }

    /** A second past the last one counts as the last. */
    fun hear(second: Int, loudness: Float) {
        val line = second.coerceAtMost(loudest.lastIndex)
        loudest[line] = max(loudest[line], loudness)
    }

    fun step(seconds: Float) {
        for (i in heights.indices) {
            heights[i] = settle(heights[i], loudest[i], config.riseRate, seconds, config.restHeight)
        }
    }
}
