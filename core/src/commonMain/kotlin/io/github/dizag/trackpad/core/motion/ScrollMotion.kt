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
    private val config: () -> ScrollConfig,
    private val settings: () -> ScrollSettings,
    private val hostWheel: () -> HostWheel,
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

    override fun scroll(dx: Float, dy: Float, dtMs: Long) {
        // Both axes share what the whole movement gives, so a little drift stays little.
        val length = hypot(dx, dy)
        if (length == 0f) return
        val s = settings()
        val perDp = curve().units(length * s.speed, dtMs) / length
        val direction = if (hostWheel().reversed != s.invert) -1f else 1f
        val v = wheel.take(dy * perDp * direction)
        val h = pan.take(-dx * perDp * direction)
        if (v != 0 || h != 0) out.wheel(v, h)
    }

    override fun fling(vx: Float, vy: Float) {
        val c = config()
        if (settings().inertia && hypot(vx, vy) >= c.startDpPerMs) {
            coast(vx, vy, scheduler.nowMs(), c.stepMs)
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
            val c = config()
            val decay = exp(-afterMs / c.decayMs)
            if (hypot(vx, vy) * decay < c.stopDpPerMs) {
                stop()
            } else {
                scroll(vx * decay * c.stepMs, vy * decay * c.stepMs, c.stepMs)
                coast(vx, vy, startMs, afterMs + c.stepMs)
            }
        }
    }

    private fun curve(): WheelCurve {
        val c = config()
        if (fine) return EvenWheel(HidDescriptor.WHEEL_UNITS / c.fineNotchDp)
        return when (hostWheel()) {
            HostWheel.EVEN -> EvenWheel(1f / c.coarseStepDp)
            HostWheel.MAC -> AcceleratedWheel(c.mac)
            HostWheel.FINER_MAC -> AcceleratedWheel(c.finerMac)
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
}
