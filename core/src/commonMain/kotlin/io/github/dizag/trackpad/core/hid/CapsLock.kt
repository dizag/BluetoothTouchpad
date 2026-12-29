package io.github.dizag.trackpad.core.hid

/** Remembers the Caps Lock light of the connected computer. */
class CapsLock : LinkListener {
    var isOn = false
        private set

    override fun onState(s: LinkState) {
        if (s !is LinkState.Connected) isOn = false
    }

    override fun onFineScroll(enabled: Boolean) = Unit

    override fun onCapsLock(on: Boolean) {
        isOn = on
    }
}
