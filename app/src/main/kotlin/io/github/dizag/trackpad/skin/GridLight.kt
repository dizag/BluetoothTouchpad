package io.github.dizag.trackpad.skin

import kotlin.math.abs

/** How bright the grid is: barely visible until touched, and slow to go quiet again. */
class GridLight(private val config: SkinConfig) {
    /** 0 is quiet, 1 is fully lit. */
    private var lit = 0f

    /** Of the grid's full opacity. */
    val opacity: Float get() = between(config.gridAtRest, 1f, lit)

    /** True while it still changes. */
    fun step(touched: Boolean, seconds: Float): Boolean {
        val target = if (touched) 1f else 0f
        lit = ease(lit, target, if (touched) config.litRate else config.quietRate, seconds)
        if (abs(lit - target) <= config.restLight) lit = target
        return lit != target
    }
}
