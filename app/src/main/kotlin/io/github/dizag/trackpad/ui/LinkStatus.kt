package io.github.dizag.trackpad.ui

import io.github.dizag.trackpad.core.hid.HostId
import io.github.dizag.trackpad.core.hid.LinkListener
import io.github.dizag.trackpad.core.hid.LinkState
import java.util.concurrent.Executor

/**
 * The last state of the link, for the screens. Fed on the core thread;
 * observers are added, removed and called on the thread of [screens].
 */
class LinkStatus(private val screens: Executor) : LinkListener {
    /** Null until the link has said anything. */
    @Volatile
    var state: LinkState? = null
        private set

    /** The computer of the latest connection, kept only while the process lives. */
    @Volatile
    var lastHost: HostId? = null
        private set

    private val observers = mutableSetOf<(LinkState?) -> Unit>()

    fun observe(observer: (LinkState?) -> Unit) {
        observers += observer
        observer(state)
    }

    fun stopObserving(observer: (LinkState?) -> Unit) {
        observers -= observer
    }

    override fun onState(s: LinkState) {
        if (s is LinkState.Connected) lastHost = s.host
        state = s
        screens.execute { observers.forEach { it(state) } }
    }

    override fun onFineScroll(enabled: Boolean) = Unit

    override fun onCapsLock(on: Boolean) = Unit
}
