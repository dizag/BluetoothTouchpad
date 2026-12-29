package io.github.dizag.trackpad.core.hid

/** Passes what the link says on to several listeners, which are asked for only then. */
class LinkListeners(private val listeners: () -> List<LinkListener>) : LinkListener {
    override fun onState(s: LinkState) = listeners().forEach { it.onState(s) }

    override fun onFineScroll(enabled: Boolean) = listeners().forEach { it.onFineScroll(enabled) }

    override fun onCapsLock(on: Boolean) = listeners().forEach { it.onCapsLock(on) }
}
