package io.github.dizag.trackpad.core.gesture

import io.github.dizag.trackpad.core.Scheduler

/**
 * Chooses which gesture leads the touch. A finger starts out resting; moving makes it move the
 * pointer, or drag after a hold; company makes it a gesture of several fingers. While a drag holds
 * the button, every touch belongs to it. [inertia] is for scrolling.
 */
class GestureRecognizer(
    private val config: () -> GestureConfig,
    private val scheduler: Scheduler,
    inertia: InertiaQuery,
    private val emit: (Intent) -> Unit,
) : Gestures {
    private val tapClick = TapClick(config, scheduler, emit)
    private val drag = Drag(config, scheduler, emit)

    /** Leads the touch in progress; null while no finger is down. */
    private var leader: Gesture? = null

    override fun onFrame(f: TouchFrame) {
        if (f.fingers.isEmpty()) {
            leader?.onLift(f.timeMs)
            leader = null
        } else {
            leader = (leader ?: land(f)).onFrame(f)
        }
    }

    override fun cancel() {
        tapClick.drop()
        drag.cancel()
        leader?.let {
            it.cancel()
            leader = Silent
        }
    }

    /** Who leads a touch that begins with [f]. */
    private fun land(f: TouchFrame): Gesture {
        if (drag.isHeld) return drag
        tapClick.await()
        val first = f.fingers.first()
        if (f.fingers.size > 1) return several(first, f.timeMs, still = true)
        return resting(first, f.timeMs)
    }

    private fun resting(start: Finger, downMs: Long): Gesture = RestingFinger(
        start, downMs, config, scheduler, tapClick, emit,
        onMoved = { armed, first, follower ->
            // Movement right after a waiting tap is the fast drag.
            val dragging = tapClick.drop() || armed && config().holdDrag
            if (dragging) {
                drag.begin(first, follower)
            } else {
                MovingFinger(downMs, follower, config, emit) { several(start, downMs, still = false) }.begin(first)
            }
        },
        onJoined = { finger, ms -> several(finger, ms, still = true) },
    )

    private fun several(first: Finger, downMs: Long, still: Boolean): Gesture {
        tapClick.flush()
        return SeveralFingers(first, downMs, still, config, emit)
    }
}
