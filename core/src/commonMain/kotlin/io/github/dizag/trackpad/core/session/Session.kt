package io.github.dizag.trackpad.core.session

import io.github.dizag.trackpad.core.gesture.Gestures
import io.github.dizag.trackpad.core.gesture.TouchFrame
import io.github.dizag.trackpad.core.hid.LinkListener
import io.github.dizag.trackpad.core.hid.LinkState
import io.github.dizag.trackpad.core.output.Releasable

/** Connects the touches, the link and the screen's life to the gestures and the output. */
class Session(
    private val gestures: Gestures,
    private val output: Releasable,
) : LinkListener, TouchReceiver {
    private var connected = false

    override fun onTouch(f: TouchFrame) = gestures.onFrame(f)

    override fun onTouchCancelled() {
        gestures.cancel()
        output.releaseAll()
    }

    /** No screen is left, while the link can still carry the release. */
    fun onHidden() {
        gestures.cancel()
        output.releaseAll()
    }

    override fun onState(s: LinkState) {
        val lost = connected && s !is LinkState.Connected
        connected = s is LinkState.Connected
        if (lost) {
            gestures.cancel()
            output.linkLost()
        }
    }

    override fun onFineScroll(enabled: Boolean) = Unit

    override fun onCapsLock(on: Boolean) = Unit
}
