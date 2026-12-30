package io.github.dizag.trackpad.skin

import kotlin.math.PI

private const val FULL_TURN = (2 * PI).toFloat()

/**
 * How far the two rings have turned, in radians clockwise, always less than a full turn from 0.
 * Each [NewWord] sends both back the other way.
 */
class VoiceTurn(private val config: SkinConfig) {
    /** Of the ring of the second. */
    var turned = 0f
        private set

    /** Of the trace. It has its own angle: a full turn less of the other would not be a full one here. */
    var traceTurned = 0f
        private set

    private val newWord = NewWord(config)
    private var speed = 0f
    private var direction = 1f

    /** [level] is the loudness, 0..1. While not [turning] the rings come to a stop and keep their direction. */
    fun step(level: Float, turning: Boolean, seconds: Float) {
        // Asked at every step, because it has to hear the silence after a recording too.
        val word = newWord.step(level, seconds)
        if (word && turning) direction = -direction
        val target = if (turning) direction * config.turnSpeed else 0f
        speed = ease(speed, target, config.turnRate, seconds)
        val way = speed * seconds
        turned = (turned + way) % FULL_TURN
        traceTurned = (traceTurned + way * config.traceTurn) % FULL_TURN
    }
}
