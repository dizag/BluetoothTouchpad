package io.github.dizag.trackpad.skin

import io.github.dizag.trackpad.core.gesture.Finger
import kotlin.math.max
import kotlin.math.sqrt

/**
 * Where the grid is seen: around the fingers and, fading slowly, where they have been. The rest is
 * not there. [step] allocates nothing, as it runs for every frame.
 */
class GridLight(private val mesh: Mesh, private val config: SkinConfig) {
    /** For each corner: 0 is unseen, 1 is seen in full. */
    val lit = FloatArray(mesh.x.size)

    private var fingers: List<Finger> = emptyList()

    /** Every finger that is down now. */
    fun touch(fingers: List<Finger>) {
        this.fingers = fingers
    }

    /** True while it still changes. */
    fun step(seconds: Float): Boolean {
        val riseLeft = wayLeft(config.litRate, seconds)
        val trailLeft = wayLeft(config.trailRate, seconds)
        var changing = false
        for (i in lit.indices) {
            val target = target(mesh.x[i], mesh.y[i])
            lit[i] = settle(lit[i], target, if (target > lit[i]) riseLeft else trailLeft, config.restLight)
            if (lit[i] != target) changing = true
        }
        return changing
    }

    /** As the finger that lights it most. */
    private fun target(x: Float, y: Float): Float {
        var most = 0f
        for (i in fingers.indices) most = max(most, around(x - fingers[i].x, y - fingers[i].y))
        return most
    }

    /** In full near the finger, then less and less, without an edge. */
    private fun around(awayX: Float, awayY: Float): Float {
        val beyond = sqrt(awayX * awayX + awayY * awayY) - config.sightRadius
        val share = (beyond / config.sightFade).coerceIn(0f, 1f)
        return 1 - share * share * (3 - 2 * share)
    }
}
