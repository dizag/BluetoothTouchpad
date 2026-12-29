package io.github.dizag.trackpad.core.output

import io.github.dizag.trackpad.core.CaretListener
import io.github.dizag.trackpad.core.hid.MouseButton

/** Buttons pressed outside the gestures: a press may move the caret on the computer. */
class CaretButtons(
    private val out: ButtonOut,
    private val caret: CaretListener,
) : ButtonOut {
    override fun button(b: MouseButton, down: Boolean) {
        if (down) caret.caretMoved()
        out.button(b, down)
    }
}
