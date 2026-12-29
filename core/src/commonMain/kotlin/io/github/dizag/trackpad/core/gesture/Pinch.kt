package io.github.dizag.trackpad.core.gesture

import kotlin.math.abs

/** Two fingers coming apart or together, told in steps. */
internal class Pinch(
    start: TouchFrame,
    private val config: () -> GestureConfig,
    private val emit: (Intent) -> Unit,
) : Contender {
    /** The distance the next step is counted from. */
    private var anchor = start.spread()

    override var isRecognised = false
        private set

    override fun reach(f: TouchFrame) = abs(f.spread() - anchor) / config().pinchStartDp

    override fun on(f: TouchFrame) {
        val change = f.spread() - anchor
        if (abs(change) >= config().pinchStartDp) isRecognised = true
        if (!isRecognised) return
        val steps = (change / config().zoomStepDp).toInt()
        if (steps == 0) return
        anchor += steps * config().zoomStepDp
        emit(Intent.Zoom(steps))
    }

    private fun TouchFrame.spread(): Float {
        val (a, b) = fingers.sortedBy { it.id }
        return a.distanceTo(b)
    }
}
