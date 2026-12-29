package io.github.dizag.trackpad.core.gesture

import kotlin.math.abs

/** Fingers going one way together: told once. */
internal class Swipe(
    start: TouchFrame,
    private val config: () -> GestureConfig,
    private val emit: (Intent) -> Unit,
) : Travel {
    private val fromX = start.centreX()
    private val fromY = start.centreY()

    override var isRecognised = false
        private set

    override fun on(f: TouchFrame) {
        if (isRecognised) return
        val dx = f.centreX() - fromX
        val dy = f.centreY() - fromY
        if (maxOf(abs(dx), abs(dy)) < config().swipeDp) return
        isRecognised = true
        val direction = if (abs(dx) >= abs(dy)) {
            if (dx < 0) Direction.LEFT else Direction.RIGHT
        } else {
            if (dy < 0) Direction.UP else Direction.DOWN
        }
        emit(Intent.Swipe(direction))
    }

    private fun TouchFrame.centreX() = fingers.sumOf { it.x.toDouble() }.toFloat() / fingers.size

    private fun TouchFrame.centreY() = fingers.sumOf { it.y.toDouble() }.toFloat() / fingers.size
}
