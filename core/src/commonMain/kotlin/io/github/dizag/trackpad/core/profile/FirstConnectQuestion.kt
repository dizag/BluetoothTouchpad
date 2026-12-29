package io.github.dizag.trackpad.core.profile

import io.github.dizag.trackpad.core.hid.HostId
import io.github.dizag.trackpad.core.hid.LinkListener
import io.github.dizag.trackpad.core.hid.LinkState

/**
 * Decides when to ask about a computer: it is connected, has no profile and has not been
 * dismissed since it connected. Tells [ask] the computer, or null once there is nothing to ask.
 * Must hear of a state after whatever [computers] learns it from. Lives on the core thread.
 */
class FirstConnectQuestion(
    private val computers: ProfileKeeper,
    private val ask: (LinkState.Connected?) -> Unit,
) : LinkListener, FirstConnectAnswers {
    private var connection: LinkState.Connected? = null
    private var dismissed = false
    private var asked: LinkState.Connected? = null

    override fun onState(s: LinkState) {
        val next = s as? LinkState.Connected
        if (next?.host == connection?.host) return
        connection = next
        dismissed = false
        update()
    }

    override fun save(profile: ComputerProfile) {
        computers.save(profile)
        update()
    }

    override fun dismiss(host: HostId) {
        if (host != connection?.host) return
        dismissed = true
        update()
    }

    override fun onFineScroll(enabled: Boolean) = Unit

    override fun onCapsLock(on: Boolean) = Unit

    private fun update() {
        val next = connection?.takeIf { !dismissed && !computers.isKnown(it.host) }
        if (next == asked) return
        asked = next
        ask(next)
    }
}
