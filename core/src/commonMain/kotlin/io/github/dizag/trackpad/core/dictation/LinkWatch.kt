package io.github.dizag.trackpad.core.dictation

import io.github.dizag.trackpad.core.hid.LinkListener
import io.github.dizag.trackpad.core.hid.LinkState

/**
 * Says whether a computer is connected, and [onLost] when it stops being. It hears the link
 * before the session does, so that no text waiting is typed while the output drops its batches.
 */
class LinkWatch(private val onLost: () -> Unit) : LinkListener {
    var isConnected = false
        private set

    override fun onState(s: LinkState) {
        val lost = isConnected && s !is LinkState.Connected
        isConnected = s is LinkState.Connected
        if (lost) onLost()
    }

    override fun onFineScroll(enabled: Boolean) = Unit

    override fun onCapsLock(on: Boolean) = Unit
}
