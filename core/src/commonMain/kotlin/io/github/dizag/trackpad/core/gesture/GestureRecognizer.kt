package io.github.dizag.trackpad.core.gesture

import io.github.dizag.trackpad.core.Scheduler
import io.github.dizag.trackpad.core.hid.MouseButton
import kotlin.math.hypot
import kotlin.math.roundToLong

/**
 * Reads one finger: movement moves, a tap clicks. A second finger ends the touch without a click,
 * unless it lands after the landing grace on a finger that is already moving. [scheduler] and
 * [inertia] are for holding and scrolling.
 */
class GestureRecognizer(
    private val config: () -> GestureConfig,
    scheduler: Scheduler,
    inertia: InertiaQuery,
    private val emit: (Intent) -> Unit,
) : Gestures {
    private sealed interface Touch {
        data object None : Touch

        /** One finger that has not left the slop: still possibly a tap. */
        class Resting(val start: Finger, val downMs: Long) : Touch {
            /** The latest sample inside the slop. */
            var last = start
            var lastMs = downMs
        }

        class Moving(val downMs: Long, var last: Finger, var lastMs: Long) : Touch

        /** Nothing more comes of this touch. */
        data object Ignored : Touch
    }

    private var touch: Touch = Touch.None

    override fun onFrame(f: TouchFrame) {
        if (f.fingers.isEmpty()) return lift(f.timeMs)
        touch = when (val current = touch) {
            Touch.None -> begin(f)
            is Touch.Resting -> rest(current, f)
            is Touch.Moving -> move(current, f)
            Touch.Ignored -> current
        }
    }

    override fun cancel() {
        if (touch != Touch.None) touch = Touch.Ignored
    }

    private fun begin(f: TouchFrame): Touch =
        f.fingers.singleOrNull()?.let { Touch.Resting(it, f.timeMs) } ?: Touch.Ignored

    private fun rest(resting: Touch.Resting, f: TouchFrame): Touch {
        val finger = f.fingers.singleOrNull()?.takeIf { it.id == resting.start.id } ?: return Touch.Ignored
        val distance = distance(resting.start, finger)
        if (distance <= config().moveSlopDp) {
            resting.last = finger
            resting.lastMs = f.timeMs
            return resting
        }
        // The whole way from where the finger landed, so the slop costs no distance, at the speed
        // of the step that left it: a rest before it does not count, nor does a slow start jump.
        val step = distance(resting.last, finger)
        val dtMs = (sampleMs(resting.lastMs, f.timeMs) * distance / step).roundToLong()
        emit(Intent.Move(finger.x - resting.start.x, finger.y - resting.start.y, dtMs))
        return Touch.Moving(resting.downMs, finger, f.timeMs)
    }

    private fun move(moving: Touch.Moving, f: TouchFrame): Touch {
        if (f.fingers.size > 1 && f.timeMs - moving.downMs <= config().landingGraceMs) return Touch.Ignored
        val finger = f.fingers.firstOrNull { it.id == moving.last.id } ?: return Touch.Ignored
        val dx = finger.x - moving.last.x
        val dy = finger.y - moving.last.y
        if (dx != 0f || dy != 0f) emit(Intent.Move(dx, dy, sampleMs(moving.lastMs, f.timeMs)))
        moving.last = finger
        moving.lastMs = f.timeMs
        return moving
    }

    private fun distance(from: Finger, to: Finger) = hypot(to.x - from.x, to.y - from.y)

    /** The time between two samples of a moving finger. */
    private fun sampleMs(fromMs: Long, toMs: Long) = (toMs - fromMs).coerceAtMost(config().maxSampleGapMs)

    private fun lift(timeMs: Long) {
        val resting = touch as? Touch.Resting
        touch = Touch.None
        if (resting != null && timeMs - resting.downMs <= config().tapMaxMs) emit(Intent.Click(MouseButton.LEFT))
    }
}
