package io.github.dizag.trackpad.core.motion

import io.github.dizag.trackpad.core.Cancellable
import io.github.dizag.trackpad.core.Scheduler
import io.github.dizag.trackpad.core.gesture.InertiaQuery
import io.github.dizag.trackpad.core.hid.HidDescriptor
import io.github.dizag.trackpad.core.output.PointerOut
import kotlin.math.exp
import kotlin.math.hypot

/**
 * Turns finger movement into wheel steps and carries it on after a fling. The content follows the
 * fingers, unless the user inverts it; macOS turns the wheel around by itself ("natural
 * scrolling"), so a Mac gets the opposite signs.
 */
class ScrollMotion(
    private val out: PointerOut,
    private val scheduler: Scheduler,
    private val settings: () -> ScrollSettings,
    private val hostIsMac: () -> Boolean,
) : InertiaQuery, Scroller, ScrollControl {
    override var fine = false
        set(value) {
            if (field != value) forgetRests()
            field = value
        }

    private val wheel = Steps()
    private val pan = Steps()
    private var inertia: Cancellable? = null

    override fun isRunning() = inertia != null

    override fun scroll(dx: Float, dy: Float) {
        val s = settings()
        val perDp = s.speed * if (fine) FINE_PER_DP else COARSE_PER_DP
        val direction = if (hostIsMac() != s.invert) -1f else 1f
        val v = wheel.take(dy * perDp * direction)
        val h = pan.take(-dx * perDp * direction)
        if (v != 0 || h != 0) out.wheel(v, h)
    }

    override fun fling(vx: Float, vy: Float) {
        if (settings().inertia && hypot(vx, vy) >= START_DP_PER_MS) {
            coast(vx, vy, scheduler.nowMs(), STEP_MS)
        } else {
            stop()
        }
    }

    override fun stop() {
        inertia?.cancel()
        inertia = null
        forgetRests()
    }

    /** The step of the inertia that is due [afterMs] from its start. */
    private fun coast(vx: Float, vy: Float, startMs: Long, afterMs: Long) {
        inertia = scheduler.at(startMs + afterMs) {
            val decay = exp(-afterMs / DECAY_MS)
            if (hypot(vx, vy) * decay < STOP_DP_PER_MS) {
                stop()
            } else {
                scroll(vx * decay * STEP_MS, vy * decay * STEP_MS)
                coast(vx, vy, startMs, afterMs + STEP_MS)
            }
        }
    }

    private fun forgetRests() {
        wheel.forget()
        pan.forget()
    }

    /** One axis: whole steps out, the fraction kept for as long as the direction holds. */
    private class Steps {
        private var rest = 0f

        fun take(amount: Float): Int {
            if (amount * rest < 0f) rest = 0f
            val total = rest + amount
            val whole = total.toInt()
            rest = total - whole
            return whole
        }

        fun forget() {
            rest = 0f
        }
    }

    private companion object {
        const val FINE_PER_DP = HidDescriptor.WHEEL_UNITS / 40f
        const val COARSE_PER_DP = 1f / 12f
        const val STEP_MS = 8L
        const val DECAY_MS = 325f
        const val START_DP_PER_MS = 0.15f
        const val STOP_DP_PER_MS = 0.02f
    }
}
