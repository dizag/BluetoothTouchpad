package io.github.dizag.trackpad.skin

import kotlin.math.PI

private const val FULL_TURN = (2 * PI).toFloat()

/**
 * How far the two rings have turned, in radians clockwise, always less than a full turn from 0.
 * A new word, known by its loudness only, sends both back the other way.
 */
class VoiceTurn(private val config: SkinConfig) {
    /** Of the ring of the second. */
    var turned = 0f
        private set

    /** Of the trace. It has its own angle: a full turn less of the other would not be a full one here. */
    var traceTurned = 0f
        private set

    private var speed = 0f
    private var direction = 1f

    /** The loudness that a new word has to stand out from. */
    private var usual = 0f

    /** The first word need not wait. */
    private var sinceChange = config.turnPause

    /** [level] is the loudness, 0..1. While not [turning] the rings come to a stop and keep their direction. */
    fun step(level: Float, turning: Boolean, seconds: Float) {
        usual = ease(usual, level, config.usualRate, seconds)
        sinceChange += seconds
        if (turning && sinceChange >= config.turnPause && level - usual > config.wordJump) {
            direction = -direction
            sinceChange = 0f
        }
        val target = if (turning) direction * config.turnSpeed else 0f
        speed = ease(speed, target, config.turnRate, seconds)
        val way = speed * seconds
        turned = (turned + way) % FULL_TURN
        traceTurned = (traceTurned + way * config.traceTurn) % FULL_TURN
    }
}
