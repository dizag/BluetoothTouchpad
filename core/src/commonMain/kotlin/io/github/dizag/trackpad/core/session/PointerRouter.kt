package io.github.dizag.trackpad.core.session

import io.github.dizag.trackpad.core.Buzz
import io.github.dizag.trackpad.core.CaretListener
import io.github.dizag.trackpad.core.Haptics
import io.github.dizag.trackpad.core.gesture.Intent
import io.github.dizag.trackpad.core.motion.Acceleration
import io.github.dizag.trackpad.core.motion.Scroller
import io.github.dizag.trackpad.core.output.PointerOut

/** Carries what the gestures mean to the pointer, the scrolling, the system and the hand. */
class PointerRouter(
    private val out: PointerOut,
    private val acceleration: Acceleration,
    private val scroller: Scroller,
    private val haptics: Haptics,
    private val system: SystemGestures,
    private val caret: CaretListener,
) {
    fun on(i: Intent) {
        when (i) {
            is Intent.Move -> move(i)
            is Intent.Click -> {
                caret.caretMoved()
                out.button(i.button, true)
                out.button(i.button, false)
            }
            is Intent.Press -> {
                caret.caretMoved()
                out.button(i.button, true)
            }
            is Intent.Release -> out.button(i.button, false)
            Intent.HoldArmed -> haptics.play(Buzz.HOLD)
            is Intent.Scroll -> scroller.scroll(i.dx, i.dy, i.dtMs)
            is Intent.ScrollEnd -> scroller.fling(i.vx, i.vy)
            Intent.StopInertia -> scroller.stop()
            is Intent.Swipe -> {
                caret.caretMoved()
                system.swipe(i.direction)
            }
            is Intent.Zoom -> {
                caret.caretMoved()
                system.zoom(i.steps)
            }
        }
    }

    private fun move(i: Intent.Move) {
        val (dx, dy) = acceleration.apply(i.dx, i.dy, i.dtMs)
        if (dx != 0 || dy != 0) out.move(dx, dy)
    }
}
