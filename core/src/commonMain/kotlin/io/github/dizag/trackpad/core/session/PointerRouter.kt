package io.github.dizag.trackpad.core.session

import io.github.dizag.trackpad.core.gesture.Intent
import io.github.dizag.trackpad.core.motion.Acceleration
import io.github.dizag.trackpad.core.output.PointerOut

/** Carries what the gestures mean to the pointer. */
class PointerRouter(private val out: PointerOut, private val acceleration: Acceleration) {
    fun on(i: Intent) {
        when (i) {
            is Intent.Move -> move(i)
            is Intent.Click -> {
                out.button(i.button, true)
                out.button(i.button, false)
            }
            is Intent.Press -> out.button(i.button, true)
            is Intent.Release -> out.button(i.button, false)
        }
    }

    private fun move(i: Intent.Move) {
        val (dx, dy) = acceleration.apply(i.dx, i.dy, i.dtMs)
        if (dx != 0 || dy != 0) out.move(dx, dy)
    }
}
