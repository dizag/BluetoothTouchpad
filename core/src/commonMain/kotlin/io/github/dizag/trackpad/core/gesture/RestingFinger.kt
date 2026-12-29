package io.github.dizag.trackpad.core.gesture

import io.github.dizag.trackpad.core.Scheduler
import io.github.dizag.trackpad.core.hid.MouseButton
import kotlin.math.roundToLong

/**
 * One finger that has not left the slop: a tap, or after holding a right click. What it becomes
 * once it moves or gets company is [onMoved]'s and [onJoined]'s to say.
 */
internal class RestingFinger(
    private val start: Finger,
    private val downMs: Long,
    private val config: () -> GestureConfig,
    scheduler: Scheduler,
    private val tapClick: TapClick,
    private val emit: (Intent) -> Unit,
    private val onMoved: (armed: Boolean, first: Intent.Move, follower: FingerFollower) -> Gesture,
    private val onJoined: (start: Finger, downMs: Long) -> Gesture,
) : Gesture {
    /** The latest sample inside the slop. */
    private var last = start
    private var lastMs = downMs
    private var armed = false
    private val hold = scheduler.at(downMs + config().holdMs) {
        armed = true
        tapClick.flush()
        emit(Intent.HoldArmed)
    }

    override fun onFrame(f: TouchFrame): Gesture {
        // A hold that armed is recognised: more fingers do not change it.
        if (!armed && f.fingers.size > 1) {
            hold.cancel()
            return onJoined(start, downMs).onFrame(f)
        }
        val finger = f.fingers.firstOrNull { it.id == start.id }
            ?: return if (armed) rightClicked() else dropped()
        val distance = start.distanceTo(finger)
        if (distance <= config().moveSlopDp) {
            last = finger
            lastMs = f.timeMs
            return this
        }
        hold.cancel()
        // The whole way from where the finger landed, so the slop costs no distance, at the speed
        // of the step that left it: a rest before it does not count, nor does a slow start jump.
        val step = last.distanceTo(finger)
        val dtMs = (config().sampleMs(lastMs, f.timeMs) * distance / step).roundToLong()
        val first = Intent.Move(finger.x - start.x, finger.y - start.y, dtMs)
        return onMoved(armed, first, FingerFollower(finger, f.timeMs, config, emit))
    }

    override fun onLift(timeMs: Long) {
        hold.cancel()
        when {
            armed -> rightClicked()
            timeMs - downMs <= config().tapMaxMs -> tapClick.tap(timeMs)
            else -> tapClick.flush()
        }
    }

    override fun cancel() = hold.cancel()

    /** The end of a hold that never moved. */
    private fun rightClicked(): Gesture {
        emit(Intent.Click(MouseButton.RIGHT))
        return Silent
    }

    private fun dropped(): Gesture {
        hold.cancel()
        tapClick.flush()
        return Silent
    }
}
