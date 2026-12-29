package io.github.dizag.trackpad.core.gesture

import io.github.dizag.trackpad.core.hid.MouseButton

/**
 * Two or three fingers: a tap clicks, two pinch, three swipe. More fingers mean nothing.
 *
 * @param first where the first finger landed.
 * @param still false if the first finger has already moved, so this is no tap.
 */
internal class SeveralFingers(
    first: Finger,
    private val downMs: Long,
    private var still: Boolean,
    private val config: () -> GestureConfig,
    private val emit: (Intent) -> Unit,
) : Gesture {
    private val landed = mutableMapOf(first.id to first)

    /** The most fingers that were down at once. */
    private var most = 1

    private var travel: Travel? = null
    private var travelling = emptySet<Int>()

    override fun onFrame(f: TouchFrame): Gesture {
        for (finger in f.fingers) {
            val origin = landed.getOrPut(finger.id) { finger }
            if (origin.distanceTo(finger) > config().moveSlopDp) still = false
        }
        most = maxOf(most, f.fingers.size)
        // With a finger missing nothing is measured: lifting one by one is not another gesture.
        if (f.fingers.size == most) travelled(f)
        return this
    }

    override fun onLift(timeMs: Long) {
        if (!still || timeMs - downMs > config().multiTapMaxMs) return
        when (most) {
            2 -> emit(Intent.Click(MouseButton.RIGHT))
            3 -> emit(Intent.Click(MouseButton.MIDDLE))
        }
    }

    override fun cancel() = Unit

    private fun travelled(f: TouchFrame) {
        val ids = f.fingers.mapTo(mutableSetOf()) { it.id }
        if (ids == travelling) {
            travel?.on(f)
        } else if (travel?.isRecognised != true) {
            travelling = ids
            travel = when (ids.size) {
                2 -> Pinch(f, config, emit)
                3 -> Swipe(f, config, emit)
                else -> null
            }
        }
    }
}
