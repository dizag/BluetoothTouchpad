package io.github.dizag.trackpad.ui

import io.github.dizag.trackpad.core.hid.LinkListener
import io.github.dizag.trackpad.core.hid.LinkState
import io.github.dizag.trackpad.ports.Observed

/** The last state of the link, for the screens. Null until the link has said anything. */
class LinkStatus(private val shown: ScreenValue<LinkState?>) : LinkListener, Observed<LinkState?> by shown {
    val state: LinkState? get() = shown.value

    override fun onState(s: LinkState) = shown.set(s)
}
