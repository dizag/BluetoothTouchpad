package io.github.dizag.trackpad.core.gesture

import io.github.dizag.trackpad.core.hid.MouseButton

/**
 * Several fingers: two or three that tap click; what they do by moving is [travelFor]'s to say.
 *
 * @param first where the first finger landed.
 * @param still false if the first finger has already moved, so this is no tap.
 */
internal class SeveralFingers(
    first: Finger,
    private val downMs: Long,
    private var still: Boolean,
    private val config: () -> GestureConfig,
    private val travelFor: (TouchFrame) -> Travel?,
    private val emit: (Intent) -> Unit,
) : Gesture {
    private val landed = mutableMapOf(first.id to first)

    /** The most fingers that were down at once. */
    private var most = 1

    private var travel: Travel? = null
    private var travelling = emptySet<Int>()

    override fun onFrame(f: TouchFrame): Gesture {
        val ids = f.fingers.mapTo(mutableSetOf()) { it.id }
        // A new finger may be given the id of one that lifted, so nothing of that one is kept.
        landed.keys.retainAll(ids)
        for (finger in f.fingers) {
            val origin = landed.getOrPut(finger.id) { finger }
            if (origin.distanceTo(finger) > config().moveSlopDp) still = false
        }
        most = maxOf(most, f.fingers.size)

        val recognised = travel?.takeIf { it.isRecognised }
        if (recognised != null) return carryOn(recognised, f)
        if (!ids.containsAll(travelling)) forgetTravel()
        // With a finger missing nothing is measured: lifting one by one is not another gesture.
        if (f.fingers.size == most) measure(f, ids)
        return this
    }

    override fun onLift(timeMs: Long) {
        travel?.takeIf { it.isRecognised }?.end(timeMs)
        if (!still || timeMs - downMs > config().multiTapMaxMs) return
        when (most) {
            2 -> emit(Intent.Click(MouseButton.RIGHT))
            3 -> emit(Intent.Click(MouseButton.MIDDLE))
        }
    }

    override fun cancel() = Unit

    /** A recognised travel lasts as long as its own fingers, whatever else touches the pad. */
    private fun carryOn(recognised: Travel, f: TouchFrame): Gesture {
        val own = f.fingers.filter { it.id in travelling }
        if (own.size < travelling.size) {
            recognised.end(f.timeMs)
            return Silent
        }
        recognised.on(f.copy(fingers = own))
        return this
    }

    private fun measure(f: TouchFrame, ids: Set<Int>) {
        if (ids != travelling) {
            travelling = ids
            travel = travelFor(f)
        }
        travel?.on(f)
    }

    private fun forgetTravel() {
        travel = null
        travelling = emptySet()
    }
}
