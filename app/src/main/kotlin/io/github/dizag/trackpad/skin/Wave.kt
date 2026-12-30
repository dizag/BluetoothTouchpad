package io.github.dizag.trackpad.skin

import io.github.dizag.trackpad.core.gesture.Finger
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.min

/**
 * The wave around the fingers: the cells under them keep their size, the ring around them grows
 * and lights up. Fingers far apart have a ring each, close ones share it. The light goes with the
 * finger, but the cells take their size back slowly, so a moving finger leaves a trail of shape
 * alone. Only the shared corners move, so nothing tears.
 * [step] allocates nothing, as it runs for every frame.
 */
class Wave(private val mesh: Mesh, private val config: SkinConfig) {
    val x: FloatArray = mesh.x.copyOf()
    val y: FloatArray = mesh.y.copyOf()

    /** 0..1 for each corner. */
    val glow = FloatArray(mesh.x.size)

    private val presses = Presses(config)
    private val outline = Outline(presses, config.melt)

    /** Every finger that is down now. The wave fades where a lifted one last was. */
    fun touch(fingers: List<Finger>) = presses.touch(fingers)

    /** False once nothing moves any more. */
    fun step(seconds: Float): Boolean {
        var moving = presses.step(seconds)
        val width = config.waveWidth * config.radius
        val followLeft = wayLeft(config.followRate, seconds)
        val trailLeft = wayLeft(config.trailRate, seconds)
        for (i in x.indices) {
            outline.seenFrom(mesh.x[i], mesh.y[i])
            val z = (outline.distance - config.radius) / width
            val force = config.strength * outline.force
            val pushed = config.push * force * width * exp(-z * z)
            val targetX = mesh.x[i] + outline.awayX * pushed
            val targetY = mesh.y[i] + outline.awayY * pushed
            val lit = z + config.glowInset
            val targetGlow = min(1f, config.glowGain * force * exp(-config.glowFocus * lit * lit))
            val shrinks = squared(targetX - mesh.x[i], targetY - mesh.y[i]) < squared(x[i] - mesh.x[i], y[i] - mesh.y[i])
            val left = if (shrinks) trailLeft else followLeft
            x[i] = ease(x[i], targetX, left)
            y[i] = ease(y[i], targetY, left)
            glow[i] = ease(glow[i], targetGlow, followLeft)
            if (squared(targetX - x[i], targetY - y[i]) > config.restDistance * config.restDistance) moving = true
            if (abs(targetGlow - glow[i]) > config.restGlow) moving = true
        }
        return moving
    }

    /** The length of a way, squared: enough to compare two of them. */
    private fun squared(x: Float, y: Float): Float = x * x + y * y
}
