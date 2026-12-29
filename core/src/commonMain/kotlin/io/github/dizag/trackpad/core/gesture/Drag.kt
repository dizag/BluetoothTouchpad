package io.github.dizag.trackpad.core.gesture

import io.github.dizag.trackpad.core.Cancellable
import io.github.dizag.trackpad.core.Scheduler
import io.github.dizag.trackpad.core.hid.MouseButton

/**
 * Movement with the left button down. It outlives the touch: the button is let go only after the
 * pad has been empty for the lift grace, and until then the next touch carries on.
 */
internal class Drag(
    private val config: () -> GestureConfig,
    private val scheduler: Scheduler,
    private val emit: (Intent) -> Unit,
) : Gesture {
    var isHeld = false
        private set

    /** The finger that moves; null while the drag waits for one. */
    private var follower: FingerFollower? = null

    /** Fingers that stayed when the moving one lifted: none of them takes the drag over. */
    private var resting = emptySet<Int>()
    private var release: Cancellable? = null

    fun begin(first: Intent.Move, follower: FingerFollower): Gesture {
        isHeld = true
        this.follower = follower
        resting = emptySet()
        emit(Intent.Press(MouseButton.LEFT))
        emit(first)
        return this
    }

    override fun onFrame(f: TouchFrame): Gesture {
        // Let go while fingers were resting: they have nothing more to say.
        if (!isHeld) return Silent
        val ids = f.fingers.mapTo(mutableSetOf()) { it.id }
        val moving = follower
        if (moving == null) {
            resting = resting intersect ids
            f.fingers.firstOrNull { it.id !in resting }?.let { takeOver(it, f.timeMs) }
        } else if (!moving.follow(f)) {
            // A new finger may be given the id of this one, so its last position is forgotten now.
            follower = null
            resting = ids
            releaseLater(f.timeMs)
        }
        return this
    }

    override fun onLift(timeMs: Long) {
        resting = emptySet()
        if (follower == null) return
        follower = null
        releaseLater(timeMs)
    }

    private fun takeOver(finger: Finger, timeMs: Long) {
        release?.cancel()
        follower = FingerFollower(finger, timeMs, config, emit)
    }

    private fun releaseLater(liftedMs: Long) {
        release = scheduler.at(liftedMs + config().dragLiftGraceMs, ::letGo)
    }

    override fun cancel() {
        release?.cancel()
        letGo()
    }

    private fun letGo() {
        if (!isHeld) return
        isHeld = false
        follower = null
        emit(Intent.Release(MouseButton.LEFT))
    }
}
