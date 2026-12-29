package io.github.dizag.trackpad.core.gesture

import kotlin.math.abs

/** Fingers going one way together: told once. */
internal class Swipe(
    start: TouchFrame,
    private val config: () -> GestureConfig,
    private val emit: (Intent) -> Unit,
) : Travel {
    private val from = start.centre()

    override var isRecognised = false
        private set

    override fun on(f: TouchFrame) {
        if (isRecognised) return
        val to = f.centre()
        val dx = to.x - from.x
        val dy = to.y - from.y
        if (maxOf(abs(dx), abs(dy)) < config().swipeDp) return
        isRecognised = true
        val direction = if (abs(dx) >= abs(dy)) {
            if (dx < 0) Direction.LEFT else Direction.RIGHT
        } else {
            if (dy < 0) Direction.UP else Direction.DOWN
        }
        emit(Intent.Swipe(direction))
    }
}
