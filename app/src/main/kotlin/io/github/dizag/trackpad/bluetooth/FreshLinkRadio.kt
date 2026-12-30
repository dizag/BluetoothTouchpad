package io.github.dizag.trackpad.bluetooth

import io.github.dizag.trackpad.core.Cancellable
import io.github.dizag.trackpad.core.Scheduler
import io.github.dizag.trackpad.core.hid.HostId

/**
 * A [HidRadio] that does not work over a radio link from before the app was registered.
 *
 * When the computer opens the link while no app is registered, the phone takes it for a keyboard
 * of its own and lets the link sleep up to 0.75 s at a time. That stays for as long as the link
 * lives, so the pointer stalls and the computer repeats the key that was down. A link made while
 * the app is registered sleeps 0.23 s at most. No public call changes this on a living link, so an
 * inherited one is dropped and made anew; until then the computer counts as still connecting.
 */
class FreshLinkRadio(
    private val radio: HidRadio,
    private val links: RadioLinks,
    private val scheduler: Scheduler,
    private val log: (String) -> Unit,
) : HidRadio by radio {
    override fun open(events: HidEvents): HidProfile? {
        val fresh = FreshLinks(events)
        return radio.open(fresh)?.let { fresh.Profile(it) }
    }

    private inner class FreshLinks(private val events: HidEvents) : HidEvents by events {
        private lateinit var profile: HidProfile
        private var watch: Cancellable? = null

        /** The computers whose link is taken as it is: made since the registration, or tried once already. */
        private val accepted = mutableSetOf<HostId>()
        private var renewal: Renewal? = null
        private var closed = false

        /** The computer asked to go: it may still report a connection that was on its way. */
        private var leaving: HostId? = null

        inner class Profile(private val inner: HidProfile) : HidProfile by inner {
            init {
                profile = inner
            }

            override fun connect(host: HostId): Boolean {
                if (renewal?.host == host) return true
                endRenewal()
                if (leaving == host) leaving = null
                return inner.connect(host)
            }

            override fun disconnect(host: HostId): Boolean {
                val current = renewal?.takeIf { it.host == host } ?: return leave(host)
                endRenewal()
                return !current.profileDown
            }

            private fun leave(host: HostId): Boolean {
                val asked = inner.disconnect(host)
                if (asked) leaving = host
                return asked
            }

            override fun close() {
                closed = true
                forget()
                inner.close()
            }
        }

        override fun onLost() {
            forget()
            events.onLost()
        }

        override fun onRegistration(registered: Boolean) {
            forget()
            if (registered && !closed) watch = links.watch(::linkChanged)
            events.onRegistration(registered)
        }

        override fun onConnection(host: HostId, name: String, phase: ConnectionPhase) {
            val current = renewal?.takeIf { it.host == host }
            if (current != null) return renewing(current, name, phase)
            // Another computer is here now; the one being renewed must not be called over it.
            if (phase != ConnectionPhase.DISCONNECTED) endRenewal() else if (leaving == host) leaving = null
            val renews = phase == ConnectionPhase.CONNECTED && renew(host, name)
            events.onConnection(host, name, if (renews) ConnectionPhase.CONNECTING else phase)
        }

        /** False if the link of [host] stays as it is. Each link is tried once, whatever comes of it. */
        private fun renew(host: HostId, name: String): Boolean {
            if (host == leaving || !accepted.add(host) || !profile.disconnect(host)) return false
            log("link from before: made anew")
            renewal = Renewal(host, name)
            return true
        }

        private fun renewing(current: Renewal, name: String, phase: ConnectionPhase) {
            if (phase == ConnectionPhase.DISCONNECTED) {
                if (current.profileDown) return
                current.profileDown = true
                if (current.linkDown) return connectAgain(current)
                current.timer = scheduler.at(scheduler.nowMs() + LINK_DOWN_MS) {
                    log("link from before: stays up")
                    connectAgain(current)
                }
            } else if (current.profileDown) {
                // The computer was faster and calls by itself.
                endRenewal()
                accepted += current.host
                events.onConnection(current.host, name, phase)
            }
        }

        private fun linkChanged(host: HostId, up: Boolean) {
            if (up) {
                accepted += host
                return
            }
            accepted -= host
            val current = renewal?.takeIf { it.host == host } ?: return
            current.linkDown = true
            if (current.profileDown) connectAgain(current)
        }

        private fun connectAgain(current: Renewal) {
            endRenewal()
            // Also when the news of the new link comes after the connection.
            accepted += current.host
            if (!profile.connect(current.host)) {
                events.onConnection(current.host, current.name, ConnectionPhase.DISCONNECTED)
            }
        }

        private fun endRenewal() {
            renewal?.timer?.cancel()
            renewal = null
        }

        private fun forget() {
            endRenewal()
            accepted.clear()
            leaving = null
            watch?.cancel()
            watch = null
        }
    }

    /** One inherited link on its way out: the profile and the link go down in either order. */
    private class Renewal(val host: HostId, val name: String) {
        var profileDown = false
        var linkDown = false
        var timer: Cancellable? = null
    }

    private companion object {
        const val LINK_DOWN_MS = 2_000L
    }
}
