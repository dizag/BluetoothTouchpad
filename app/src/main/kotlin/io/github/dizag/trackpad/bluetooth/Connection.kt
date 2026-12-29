package io.github.dizag.trackpad.bluetooth

import io.github.dizag.trackpad.core.Cancellable
import io.github.dizag.trackpad.core.Scheduler
import io.github.dizag.trackpad.core.hid.HidReport
import io.github.dizag.trackpad.core.hid.HostId
import io.github.dizag.trackpad.core.hid.LinkState

/**
 * The one computer of a registered profile. Neither a connect nor a disconnect is waited for
 * longer than [TIMEOUT_MS]: the system does not always answer.
 */
class Connection(
    private val profile: HidProfile,
    private val scheduler: Scheduler,
    private val reports: HostReports,
    private val onState: (LinkState) -> Unit,
    private val onConnected: (HostId) -> Unit,
) {
    private var timer: Cancellable? = null

    /** The computer connecting or connected. */
    private var host: HostId? = null
    private var connected = false

    /** The computer to connect to once [host] is gone. */
    private var next: HostId? = null

    fun connect(target: HostId) {
        val current = host
        when (current) {
            null -> connectNow(target)
            target -> {
                next = null
                if (connected) timer?.cancel()
            }
            else -> {
                next = target
                if (profile.disconnect(current)) awaitAnswer() else gone()
            }
        }
    }

    fun send(report: HidReport): Boolean {
        val target = host?.takeIf { connected } ?: return false
        val encoded = report.encode()
        val sent = profile.send(target, encoded)
        if (sent) reports.sent(encoded)
        return sent
    }

    fun changed(from: HostId, name: String, phase: ConnectionPhase) {
        if (connected && from != host) return
        when (phase) {
            ConnectionPhase.CONNECTING -> {
                host = from
                connected = false
                awaitAnswer()
                onState(LinkState.Connecting(from))
            }
            ConnectionPhase.CONNECTED -> {
                timer?.cancel()
                host = from
                connected = true
                if (next == from) next = null
                if (next == null) onConnected(from)
                onState(LinkState.Connected(from, name))
            }
            ConnectionPhase.DISCONNECTED -> if (from == host) gone()
        }
    }

    fun close() {
        timer?.cancel()
        host?.let(profile::disconnect)
    }

    private fun connectNow(target: HostId) {
        if (!profile.connect(target)) return onState(LinkState.Waiting)
        host = target
        awaitAnswer()
        onState(LinkState.Connecting(target))
    }

    private fun gone() {
        timer?.cancel()
        host = null
        connected = false
        reports.reset()
        onState(LinkState.Waiting)
        next?.let {
            next = null
            connectNow(it)
        }
    }

    private fun awaitAnswer() {
        timer?.cancel()
        timer = scheduler.at(scheduler.nowMs() + TIMEOUT_MS) {
            host?.let(profile::disconnect)
            gone()
        }
    }

    private companion object {
        const val TIMEOUT_MS = 15_000L
    }
}
