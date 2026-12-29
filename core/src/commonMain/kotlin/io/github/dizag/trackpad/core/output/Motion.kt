package io.github.dizag.trackpad.core.output

import io.github.dizag.trackpad.core.hid.HidReport.Mouse

/** Movement and scrolling not sent yet, added up. */
internal class Motion {
    private var dx = 0
    private var dy = 0
    private var wheel = 0
    private var pan = 0

    val isEmpty get() = dx == 0 && dy == 0 && wheel == 0 && pan == 0

    fun move(x: Int, y: Int) {
        dx += x
        dy += y
    }

    fun scroll(v: Int, h: Int) {
        wheel = (wheel + v).coerceIn(-MOST_SCROLL, MOST_SCROLL)
        pan = (pan + h).coerceIn(-MOST_SCROLL, MOST_SCROLL)
    }

    /** Takes as much as fits in one report, or null when nothing is left. */
    fun take(buttons: Int): Mouse? {
        if (isEmpty) return null
        val report = Mouse(
            buttons,
            dx.coerceIn(-Mouse.MAX_MOVE, Mouse.MAX_MOVE),
            dy.coerceIn(-Mouse.MAX_MOVE, Mouse.MAX_MOVE),
            wheel.coerceIn(-Mouse.MAX_SCROLL, Mouse.MAX_SCROLL),
            pan.coerceIn(-Mouse.MAX_SCROLL, Mouse.MAX_SCROLL),
        )
        dx -= report.dx
        dy -= report.dy
        wheel -= report.wheel
        pan -= report.pan
        return report
    }

    private companion object {
        /**
         * Two reports' worth. Scrolling faster than the link takes would otherwise go on after the
         * fingers, and hold the cursor and the keys back.
         */
        const val MOST_SCROLL = 2 * Mouse.MAX_SCROLL
    }
}
