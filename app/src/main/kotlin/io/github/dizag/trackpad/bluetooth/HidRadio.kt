package io.github.dizag.trackpad.bluetooth

import io.github.dizag.trackpad.core.Cancellable
import io.github.dizag.trackpad.core.hid.EncodedReport
import io.github.dizag.trackpad.core.hid.HostId

/*
 * The phone's Bluetooth as the link needs it. Everything is called, and calls back, on the core thread.
 */

enum class Availability { NO_ADAPTER, NO_PERMISSION, OFF, READY }

enum class ConnectionPhase { CONNECTING, CONNECTED, DISCONNECTED }

interface HidRadio {
    fun availability(): Availability

    /** [onPower] gets false when Bluetooth goes off and true when it is on again. */
    fun watchPower(onPower: (on: Boolean) -> Unit): Cancellable

    /** Asks the system for the HID device profile; null if the phone refuses at once. */
    fun open(events: HidEvents): HidProfile?
}

/** Putting this app on the HID device profile and taking it off. */
interface Registrar {
    /** True only means the request was taken; the answer is [HidEvents.onRegistration]. */
    fun register(): Boolean

    /** Also forgets a request that was not answered or was refused. */
    fun unregister()
}

/** One use of the HID device profile, from the request until [close]. */
interface HidProfile : Registrar {
    fun connect(host: HostId): Boolean

    /** False if there is nothing to disconnect; no callback follows then. */
    fun disconnect(host: HostId): Boolean

    fun send(host: HostId, report: EncodedReport): Boolean

    /** Unregisters and releases the profile. */
    fun close()
}

/** May still arrive after [HidProfile.close]; the receiver ignores what it no longer waits for. */
interface HidEvents {
    fun onReady()

    fun onLost()

    fun onRegistration(registered: Boolean)

    fun onConnection(host: HostId, name: String, phase: ConnectionPhase)
}
