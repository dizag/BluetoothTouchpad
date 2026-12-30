package io.github.dizag.trackpad.ui

import io.github.dizag.trackpad.core.hid.LinkListener
import io.github.dizag.trackpad.core.hid.LinkState
import java.util.concurrent.Executor

/** The last state of the link, for the screens. Null until the link has said anything. */
class LinkStatus(screens: Executor) : LinkListener {
    private val shown = ScreenValue<LinkState?>(screens, null)

    val state: LinkState? get() = shown.value

    fun observe(observer: (LinkState?) -> Unit) = shown.observe(observer)

    fun stopObserving(observer: (LinkState?) -> Unit) = shown.stopObserving(observer)

    override fun onState(s: LinkState) = shown.set(s)
}
