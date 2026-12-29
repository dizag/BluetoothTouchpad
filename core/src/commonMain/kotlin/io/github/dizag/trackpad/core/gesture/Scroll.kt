package io.github.dizag.trackpad.core.gesture

/** Two fingers going one way: their midpoint is followed, and its speed told when they let go. */
internal class Scroll(
    start: TouchFrame,
    private val config: () -> GestureConfig,
    private val emit: (Intent) -> Unit,
) : Contender {
    private val from = start.centre()
    private val recent = RecentMovement { config().velocityWindowMs }

    /** Where the next movement is told from. */
    private var told = from
    private var seenMs = start.timeMs
    private var previousMs = start.timeMs

    override var isRecognised = false
        private set

    override fun reach(f: TouchFrame): Float {
        see(f)
        return from.distanceTo(f.centre()) / config().scrollStartDp
    }

    override fun on(f: TouchFrame) {
        see(f)
        val to = f.centre()
        if (!isRecognised) {
            isRecognised = true
            // The threshold itself is not scrolled, so nothing jumps.
            told = from.towards(to, config().scrollStartDp)
        }
        val dx = to.x - told.x
        val dy = to.y - told.y
        if (dx != 0f || dy != 0f) emit(Intent.Scroll(dx, dy, config().sampleMs(previousMs, f.timeMs)))
        told = to
    }

    override fun end(timeMs: Long) {
        val (vx, vy) = recent.velocity(timeMs)
        emit(Intent.ScrollEnd(vx, vy))
    }

    private fun see(f: TouchFrame) {
        if (f.timeMs != seenMs) {
            previousMs = seenMs
            seenMs = f.timeMs
        }
        recent.add(f.timeMs, f.centre())
    }
}
