package io.github.dizag.trackpad.skin

import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.min
import kotlin.math.sqrt

/**
 * The wave around the finger: the cells under it keep their size, the ring around it grows
 * and lights up. Only the shared corners move, so nothing tears. [step] allocates nothing,
 * as it runs for every frame.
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
        press = ease(press, pressTarget, config.pressRate, seconds)
        var moving = abs(press - pressTarget) > config.restPress
        val width = config.waveWidth * config.radius
        val force = config.strength * press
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
            x[i] = ease(x[i], targetX, config.followRate, seconds)
            y[i] = ease(y[i], targetY, config.followRate, seconds)
            glow[i] = ease(glow[i], targetGlow, config.followRate, seconds)
            val leftX = targetX - x[i]
            val leftY = targetY - y[i]
            if (leftX * leftX + leftY * leftY > config.restDistance * config.restDistance) moving = true
        }
        return moving
    }
}
