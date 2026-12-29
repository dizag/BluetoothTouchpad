package io.github.dizag.trackpad.core.gesture

/**
 * Two fingers going one way together: their midpoint is followed, and its speed told when they let
 * go. They are together as far as the one that went less along the midpoint's way.
 */
internal class Scroll(
    start: TouchFrame,
    private val config: () -> GestureConfig,
    private val emit: (Intent) -> Unit,
) : Contender {
    private val landed = start.fingers.associateBy { it.id }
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
        return together(f) / config().scrollStartDp
    }

    override fun on(f: TouchFrame) {
        see(f)
        val to = f.centre()
        if (!isRecognised) {
            isRecognised = true
            // Only what both went past the threshold is scrolled, so nothing jumps.
            told = to.towards(from, together(f) - config().scrollStartDp)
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

    /** How far both fingers have gone the way of the midpoint; zero or less if one has not. */
    private fun together(f: TouchFrame): Float {
        val to = f.centre()
        val length = from.distanceTo(to)
        if (length == 0f) return 0f
        val alongX = (to.x - from.x) / length
        val alongY = (to.y - from.y) / length
        return f.fingers.minOf {
            val origin = landed.getValue(it.id)
            (it.x - origin.x) * alongX + (it.y - origin.y) * alongY
        }
    }

    private fun see(f: TouchFrame) {
        if (f.timeMs != seenMs) {
            previousMs = seenMs
            seenMs = f.timeMs
        }
        recent.add(f.timeMs, f.centre())
    }
}
