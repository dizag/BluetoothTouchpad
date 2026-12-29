package io.github.dizag.trackpad.bluetooth

import io.github.dizag.trackpad.core.Cancellable
import io.github.dizag.trackpad.core.Scheduler
import io.github.dizag.trackpad.core.hid.HidLink
import io.github.dizag.trackpad.core.hid.HidReport
import io.github.dizag.trackpad.core.hid.HostId
import io.github.dizag.trackpad.core.hid.LinkControl
import io.github.dizag.trackpad.core.hid.LinkListener
import io.github.dizag.trackpad.core.hid.LinkState

/**
 * The life of the link from start to stop: opening the profile, giving it up and saying what
 * state that leaves. Single-threaded.
 */
class LinkController(
    private val radio: HidRadio,
    private val scheduler: Scheduler,
    private val listener: LinkListener,
    private val reports: HostReports,
    private val picker: HostPicker,
    /** Hears of each computer that got connected and was meant to. */
    private val remember: (HostId) -> Unit,
    private val log: (String) -> Unit,
) : HidLink, LinkControl {
    /** Present from [start] to [stop]. */
    private var power: Cancellable? = null

    /** The current use of the profile; null while stopped or blocked. */
    private var attempt: Attempt? = null
    private var state: LinkState? = null

    /** The latest computer of this process, offered to the [picker] after registration. */
    private var wanted: HostId? = null

    private val reconnect = Reconnect(scheduler) { attempt?.connectPicked() }

    /** For whoever needs the radio left alone. Core thread only, like the rest. */
    val reconnectPause: ReconnectPause get() = reconnect

    override fun start(lastHost: HostId?) {
        if (power == null) power = radio.watchPower(::onPower)
        if (attempt != null) return reconnect.now()
        wanted = lastHost ?: wanted
        open()
    }

    override fun connect(host: HostId) {
        wanted = host
        // The person's word ends the wait and the pause: this computer is called at once.
        reconnect.drop()
        reconnect.resume()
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
        reconnect.reset()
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

    /** Whichever computer this is, there is nobody left to call. */
    private fun settled(host: HostId) {
        wanted = host
        remember(host)
        reconnect.reset()
        reconnect.resume()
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
    private inner class Attempt : HidEvents, RegistrationOutcome {
        private var profile: HidProfile? = null
        private var timer: Cancellable? = null
        private var registration: Registration? = null
        private var connection: Connection? = null

        private val current get() = attempt === this

        fun open() {
            val opened = radio.open(this) ?: return fail(LinkState.Unsupported)
            profile = opened
            registration = Registration(opened, scheduler, this)
            connection = Connection(
                opened,
                scheduler,
                reports,
                onState = ::emit,
                onConnected = ::settled,
                onAlone = reconnect::later,
                log,
            )
            timer = scheduler.at(scheduler.nowMs() + PROFILE_TIMEOUT_MS) { fail(LinkState.Unsupported) }
        }

        fun close() {
            timer?.cancel()
            registration?.cancel()
            connection?.close()
            profile?.close()
        }

        fun connect(target: HostId) {
            if (registration?.registered == true) connection?.connect(target)
        }

        /** Does nothing while a computer is connecting or connected. */
        fun connectPicked() {
            if (connection?.idle == true && registration?.registered == true) picker.pick(wanted)?.let(::connect)
        }

        fun send(report: HidReport): Boolean = connection?.send(report) ?: false

        override fun onReady() {
            if (!current) return
            timer?.cancel()
            registration?.begin()
        }

        override fun onLost() {
            if (!current) return
            drop()
            forgetConnection()
            this@LinkController.open()
        }

        override fun onRegistration(registered: Boolean) {
            if (current) registration?.answer(registered)
        }

        override fun onConnection(host: HostId, name: String, phase: ConnectionPhase) {
            if (current) connection?.changed(host, name, phase)
        }

        override fun onRegistered() {
            emit(LinkState.Waiting)
            reconnect.now()
        }

        override fun onRefused() = giveUp()

        override fun onRevoked() = giveUp()

        /** Another app has the profile, unless it is Bluetooth itself that is going. */
        private fun giveUp() {
            val off = radio.availability() == Availability.OFF
            fail(if (off) LinkState.BluetoothOff else LinkState.Busy)
        }
    }

    private companion object {
        const val PROFILE_TIMEOUT_MS = 3_000L
    }
}
