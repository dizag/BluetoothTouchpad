package io.github.dizag.trackpad.skin

import kotlin.math.exp
import kotlin.math.min
import kotlin.math.sqrt

/**
 * All presses seen as one shape from a place on the pad: how far it is, which way leads away from
 * it and how strongly it presses there. The nearest finger decides; where two are about as near,
 * they melt together over [melt], so that the grid does not fold between them.
 * [seenFrom] allocates nothing, as it runs for every corner.
 */
class Outline(private val presses: Presses, private val melt: Float) {
    var distance = 0f
        private set

    /** The way away, 1 long or shorter: between two fingers they push against each other. */
    var awayX = 0f
        private set
    var awayY = 0f
        private set

    /** 0..1; 0 when nothing presses. */
    var force = 0f
        private set

    fun seenFrom(x: Float, y: Float) {
        distance = 0f
        awayX = 0f
        awayY = 0f
        force = 0f
        var nearest = Float.MAX_VALUE
        for (i in 0 until presses.size) nearest = min(nearest, length(x - presses.x(i), y - presses.y(i)))
        var weights = 0f
        for (i in 0 until presses.size) {
            val wayX = x - presses.x(i)
            val wayY = y - presses.y(i)
            val way = length(wayX, wayY)
            val weight = presses.force(i) * exp((nearest - way) / melt)
            weights += weight
            distance += weight * way
            force += weight * presses.force(i)
            // Right under a finger there is no way to go.
            if (way > 0f) {
                awayX += weight * wayX / way
                awayY += weight * wayY / way
            }
        }
        if (weights == 0f) return
        distance /= weights
        awayX /= weights
        awayY /= weights
        force /= weights
    }

    private fun length(x: Float, y: Float): Float = sqrt(x * x + y * y)
}
