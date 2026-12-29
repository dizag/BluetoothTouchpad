package io.github.dizag.trackpad.ui

import io.github.dizag.trackpad.core.Cancellable
import io.github.dizag.trackpad.core.Scheduler
import kotlin.math.abs
import kotlin.math.hypot

/** What a finger on the field asks for. */
interface FieldActions {
    fun swipedLeft()

    fun swipedRight()

    fun held()

    fun tapped()
}

/**
 * Tells what one finger on the field means: a tap, a swipe to a side or a hold, at most one
 * per touch.
 * Positions and [slop] are in dp.
 */
class FieldGesture(
    private val scheduler: Scheduler,
    private val slop: Float,
    private val actions: FieldActions,
) {
    private var startX = 0f
    private var startY = 0f

    /** The touch can still mean something. */
    private var undecided = false

    /** The finger has not left the place it landed on. */
    private var inPlace = false
    private var hold: Cancellable? = null

    fun down(x: Float, y: Float) {
        cancel()
        startX = x
        startY = y
        undecided = true
        inPlace = true
        hold = scheduler.at(scheduler.nowMs() + HOLD_MS) { act(actions::held) }
    }

    fun move(x: Float, y: Float) {
        if (!undecided) return
        val dx = x - startX
        val dy = y - startY
        if (hypot(dx, dy) > slop) {
            inPlace = false
            hold?.cancel()
        }
        if (abs(dx) >= SWIPE_DP && abs(dx) > abs(dy)) {
            act(if (dx < 0) actions::swipedLeft else actions::swipedRight)
        }
    }

    fun up(x: Float, y: Float) {
        move(x, y)
        if (undecided && inPlace) act(actions::tapped)
        cancel()
    }

    fun cancel() {
        undecided = false
        hold?.cancel()
    }

    private fun act(action: () -> Unit) {
        cancel()
        action()
    }

    private companion object {
        const val SWIPE_DP = 48f
        const val HOLD_MS = 500L
    }
}
