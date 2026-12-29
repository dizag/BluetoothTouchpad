package io.github.dizag.trackpad.core.session

import io.github.dizag.trackpad.core.CaretListener
import io.github.dizag.trackpad.core.gesture.Gestures
import io.github.dizag.trackpad.core.gesture.TouchFrame
import io.github.dizag.trackpad.core.hid.LinkListener
import io.github.dizag.trackpad.core.hid.LinkState
import io.github.dizag.trackpad.core.motion.ScrollControl
import io.github.dizag.trackpad.core.output.Releasable
import io.github.dizag.trackpad.core.panel.PanelInput

/** Connects the touches, the link and the screen's life to the gestures, the panels and the output. */
class Session(
    private val gestures: Gestures,
    private val output: Releasable,
    private val scrolling: ScrollControl,
    private val caret: CaretListener,
    private val panel: PanelInput = PanelInput {},
) : LinkListener, TouchReceiver {
    private var connected = false

    override fun onTouch(f: TouchFrame) = gestures.onFrame(f)

    /** The touch is gone, the screen is not: what is being typed goes on. */
    override fun onTouchCancelled() {
        abandon()
        output.letGo()
    }

    /** Another panel takes the place of the one shown; what is being typed goes on. */
    fun leavePanel() {
        abandon()
        output.letGo()
        panel.clear()
    }

    /** No screen is left, while the link can still carry the release. */
    fun onHidden() {
        abandon()
        output.releaseAll()
        panel.clear()
    }

    override fun onState(s: LinkState) {
        val lost = connected && s !is LinkState.Connected
        connected = s is LinkState.Connected
        if (lost) {
            // First, so that a text cut off by the loss is not taken for one at the caret.
            caret.caretMoved()
            gestures.cancel()
            scrolling.stop()
            // The next computer may not take the fine steps.
            scrolling.fine = false
            output.linkLost()
            panel.clear()
        }
    }

    override fun onFineScroll(enabled: Boolean) {
        scrolling.fine = enabled
    }

    override fun onCapsLock(on: Boolean) = Unit

    /** The touches and the scrolling mean nothing any more. */
    private fun abandon() {
        gestures.cancel()
        scrolling.stop()
    }
}
