package io.github.dizag.trackpad.bluetooth

import io.github.dizag.trackpad.core.Cancellable
import io.github.dizag.trackpad.core.Scheduler
import io.github.dizag.trackpad.core.hid.HidLink
import io.github.dizag.trackpad.core.hid.HidReport
import io.github.dizag.trackpad.core.hid.HostId
import io.github.dizag.trackpad.core.hid.LinkControl
import io.github.dizag.trackpad.core.hid.LinkListener
import io.github.dizag.trackpad.core.hid.LinkState

/** The life of the link: registration and the one connected computer. Single-threaded. */
class LinkController(
    private val radio: HidRadio,
    private val scheduler: Scheduler,
    private val listener: LinkListener,
    private val reports: HostReports,
) : HidLink, LinkControl {
    /** Present from [start] to [stop]. */
    private var power: Cancellable? = null

    /** The current use of the profile; null while stopped or blocked. */
    private var attempt: Attempt? = null
    private var state: LinkState? = null

    /** The computer to connect to after registration. */
    private var wanted: HostId? = null

    override fun start(lastHost: HostId?) {
        if (power == null) power = radio.watchPower(::onPower)
        if (attempt != null) return
        wanted = lastHost ?: wanted
        open()
    }

    override fun connect(host: HostId) {
        wanted = host
        attempt?.connect(host)
    }

    override fun stop() {
        power?.cancel()
        power = null
        drop()
        forgetConnection()
    }

    override fun send(report: HidReport): Boolean = attempt?.send(report) ?: false

    private fun open() {
        when (radio.availability()) {
            Availability.NO_ADAPTER -> emit(LinkState.Unsupported)
            Availability.NO_PERMISSION -> emit(LinkState.NoPermission)
            Availability.OFF -> emit(LinkState.BluetoothOff)
            Availability.READY -> Attempt().also { attempt = it }.open()
        }
    }

    private fun drop() {
        val dropped = attempt ?: return
        attempt = null
        dropped.close()
        reports.reset()
    }

    /** The states about the phone stay true without a profile; these two do not. */
    private fun forgetConnection() {
        if (state is LinkState.Connecting || state is LinkState.Connected) emit(LinkState.Waiting)
    }

    private fun fail(blocked: LinkState) {
        drop()
        emit(blocked)
    }

    private fun onPower(on: Boolean) {
        if (power == null) return
        if (!on) fail(LinkState.BluetoothOff) else if (attempt == null) open()
    }

    private fun emit(next: LinkState) {
        if (next == state) return
        state = next
        listener.onState(next)
    }

    /**
     * One use of the HID profile. Its callbacks count only while it is the current one,
     * so nothing from an earlier start can touch a later one.
     */
    private inner class Attempt : HidEvents {
        private var profile: HidProfile? = null
        private var timer: Cancellable? = null
        private var retriesLeft = REGISTER_RETRIES
        private var registered = false

        /** The computer connecting or connected. */
        private var host: HostId? = null
        private var connected = false

        /** The computer to connect to once [host] is gone. */
        private var next: HostId? = null

        private val current get() = attempt === this

        fun open() {
            profile = radio.open(this) ?: return fail(LinkState.Unsupported)
            timer = after(PROFILE_TIMEOUT_MS) { fail(LinkState.Unsupported) }
        }

        fun close() {
            timer?.cancel()
            host?.let { profile?.disconnect(it) }
            profile?.close()
        }

        fun connect(target: HostId) {
            if (!registered) return
            val busyWith = host
            when (busyWith) {
                null -> connectNow(target)
                target -> next = null
                else -> {
                    next = target
                    profile?.disconnect(busyWith)
                }
            }
        }

        fun send(report: HidReport): Boolean {
            val target = host?.takeIf { connected } ?: return false
            val encoded = report.encode()
            val sent = profile?.send(target, encoded) ?: false
            if (sent) reports.sent(encoded)
            return sent
        }

        override fun onReady() {
            if (!current) return
            timer?.cancel()
            register()
        }

        override fun onLost() {
            if (!current) return
            drop()
            forgetConnection()
            this@LinkController.open()
        }

        override fun onRegistration(registered: Boolean) {
            if (!current) return
            if (!registered) {
                val off = radio.availability() == Availability.OFF
                return fail(if (off) LinkState.BluetoothOff else LinkState.Busy)
            }
            this.registered = true
            emit(LinkState.Waiting)
            wanted?.let(::connect)
        }

        override fun onConnection(host: HostId, name: String, phase: ConnectionPhase) {
            if (!current) return
            when (phase) {
                ConnectionPhase.CONNECTING -> {
                    this.host = host
                    connected = false
                    emit(LinkState.Connecting(host))
                }
                ConnectionPhase.CONNECTED -> {
                    this.host = host
                    connected = true
                    if (next == null) wanted = host
                    emit(LinkState.Connected(host, name))
                }
                ConnectionPhase.DISCONNECTED -> if (host == this.host) disconnected()
            }
        }

        private fun disconnected() {
            host = null
            connected = false
            reports.reset()
            emit(LinkState.Waiting)
            next?.let {
                next = null
                connectNow(it)
            }
        }

        private fun connectNow(target: HostId) {
            if (profile?.connect(target) != true) return emit(LinkState.Waiting)
            host = target
            emit(LinkState.Connecting(target))
        }

        /** A refusal right after our own unregistration passes in a moment; one that stays is not ours. */
        private fun register() {
            if (profile?.register() == true) return
            if (retriesLeft-- == 0) return fail(LinkState.Busy)
            timer = after(REGISTER_RETRY_MS) { register() }
        }

        private fun after(ms: Long, block: () -> Unit) =
            scheduler.at(scheduler.nowMs() + ms) { if (current) block() }
    }

    private companion object {
        const val PROFILE_TIMEOUT_MS = 3_000L
        const val REGISTER_RETRY_MS = 250L
        const val REGISTER_RETRIES = 4
    }
}
