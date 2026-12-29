package io.github.dizag.trackpad.ui

import io.github.dizag.trackpad.core.hid.MouseButton
import io.github.dizag.trackpad.core.output.ButtonOut
import io.github.dizag.trackpad.ui.panel.KeyFingers
import io.github.dizag.trackpad.ui.panel.KeyListener

/** Which finger holds which mouse button, by the rules of [KeyFingers]. */
class BarFingers(buttons: ButtonOut) {
    private val fingers = KeyFingers(object : KeyListener {
        override fun keyDown(id: Int) = buttons.button(MouseButton.entries[id], true)

        override fun keyUp(id: Int) = buttons.button(MouseButton.entries[id], false)
    })

    fun down(finger: Int, button: MouseButton) = fingers.down(finger, button.ordinal)

    fun up(finger: Int) = fingers.up(finger)

    /** Lets go of every button. */
    fun cancel() = fingers.cancel()

    /** A press and a release of its own, as a screen reader clicks. */
    fun click(button: MouseButton) {
        down(NO_FINGER, button)
        up(NO_FINGER)
    }

    private companion object {
        /** The screen numbers its fingers from 0. */
        const val NO_FINGER = -1
    }
}
