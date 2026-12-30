package io.github.dizag.trackpad.skin

import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.min
import kotlin.math.sqrt

/**
 * The wave around the finger: the cells under it keep their size, the ring around it grows
 * and lights up. The light goes with the finger, but the cells take their size back slowly, so a
 * moving finger leaves a trail of shape alone. Only the shared corners move, so nothing tears.
 * [step] allocates nothing, as it runs for every frame.
 */
class Wave(private val mesh: Mesh, private val config: SkinConfig) {
    val x: FloatArray = mesh.x.copyOf()
    val y: FloatArray = mesh.y.copyOf()

    /** 0..1 for each corner. */
    val glow = FloatArray(mesh.x.size)

    private var fingerX = 0f
    private var fingerY = 0f
    private var press = 0f
    private var pressTarget = 0f

    fun press(x: Float, y: Float) {
        fingerX = x
        fingerY = y
        pressTarget = 1f
    }

    /** The wave fades where the finger last was. */
    fun lift() {
        pressTarget = 0f
    }

    /** False once nothing moves any more. */
    fun step(seconds: Float): Boolean {
        press = settle(press, pressTarget, config.pressRate, seconds, config.restPress)
        var moving = press != pressTarget
        val width = config.waveWidth * config.radius
        val force = config.strength * press
        val followLeft = wayLeft(config.followRate, seconds)
        val trailLeft = wayLeft(config.trailRate, seconds)
        for (i in x.indices) {
            val awayX = mesh.x[i] - fingerX
            val awayY = mesh.y[i] - fingerY
            val distance = sqrt(awayX * awayX + awayY * awayY)
            val z = (distance - config.radius) / width
            // A corner right under the finger has no direction to go.
            val scale = if (distance > 0f) config.push * force * width * exp(-z * z) / distance else 0f
            val targetX = mesh.x[i] + awayX * scale
            val targetY = mesh.y[i] + awayY * scale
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
