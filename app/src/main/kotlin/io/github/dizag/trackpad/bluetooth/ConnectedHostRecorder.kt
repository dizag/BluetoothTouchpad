package io.github.dizag.trackpad.bluetooth

import io.github.dizag.trackpad.core.hid.LinkListener
import io.github.dizag.trackpad.core.hid.LinkState

/** Remembers each computer that really got connected. */
class ConnectedHostRecorder(private val memory: HostMemory) : LinkListener {
    override fun onState(s: LinkState) {
        if (s is LinkState.Connected) memory.remember(s.host)
    }

    override fun onFineScroll(enabled: Boolean) = Unit

    override fun onCapsLock(on: Boolean) = Unit
}
