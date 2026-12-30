package io.github.dizag.trackpad.skin

import kotlin.math.sqrt

/**
 * Where the grid is seen clearly: around the finger and, fading slowly, where it has been. The
 * rest stays barely visible. [step] allocates nothing, as it runs for every frame.
 */
class GridLight(private val mesh: Mesh, private val config: SkinConfig) {
    /** For each corner: 0 is quiet, 1 is seen in full. */
    val lit = FloatArray(mesh.x.size)

    private var fingerX = 0f
    private var fingerY = 0f
    private var touched = false

    fun press(x: Float, y: Float) {
        fingerX = x
        fingerY = y
        touched = true
    }

    fun lift() {
        touched = false
    }

    /** True while it still changes. */
    fun step(seconds: Float): Boolean {
        val riseLeft = wayLeft(config.litRate, seconds)
        val trailLeft = wayLeft(config.trailRate, seconds)
        var changing = false
        for (i in lit.indices) {
            val target = if (touched) around(mesh.x[i] - fingerX, mesh.y[i] - fingerY) else 0f
            lit[i] = settle(lit[i], target, if (target > lit[i]) riseLeft else trailLeft, config.restLight)
            if (lit[i] != target) changing = true
        }
        return changing
    }

    /** In full near the finger, then less and less, without an edge. */
    private fun around(awayX: Float, awayY: Float): Float {
        val beyond = sqrt(awayX * awayX + awayY * awayY) - config.sightRadius
        val share = (beyond / config.sightFade).coerceIn(0f, 1f)
        return 1 - share * share * (3 - 2 * share)
    }
}
