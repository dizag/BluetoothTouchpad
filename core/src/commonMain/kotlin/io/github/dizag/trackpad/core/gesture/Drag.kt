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

    /** The finger that moves; null between two touches. */
    private var follower: FingerFollower? = null
    private var release: Cancellable? = null

    fun begin(first: Intent.Move, follower: FingerFollower): Gesture {
        isHeld = true
        this.follower = follower
        emit(Intent.Press(MouseButton.LEFT))
        emit(first)
        return this
    }

    override fun onFrame(f: TouchFrame): Gesture {
        release?.cancel()
        // A finger that lifted is not replaced by another one of the same touch.
        val moving = follower ?: FingerFollower(f.fingers.first(), f.timeMs, config, emit).also { follower = it }
        moving.follow(f)
        return this
    }

    override fun onLift(timeMs: Long) {
        follower = null
        release = scheduler.at(timeMs + config().dragLiftGraceMs, ::letGo)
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
