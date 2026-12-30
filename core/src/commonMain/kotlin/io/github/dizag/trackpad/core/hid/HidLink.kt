package io.github.dizag.trackpad.core.hid

import kotlinx.serialization.Serializable

/** The connection to the computer. */
interface HidLink {
    /** Returns false if the report could not be sent. Must not call back into the sender. */
    fun send(report: HidReport): Boolean
}

/** A computer, named by its Bluetooth address. */
@Serializable
data class HostId(val address: String)

sealed interface LinkState {
    /** The phone cannot act as a Bluetooth mouse at all. */
    data object Unsupported : LinkState
    data object BluetoothOff : LinkState
    data object NoPermission : LinkState

    /** Another app holds the HID profile. */
    data object Busy : LinkState

    /** Registered and not connected to any computer. */
    data object Waiting : LinkState
    data class Connecting(val host: HostId) : LinkState
    data class Connected(val host: HostId, val name: String) : LinkState
}

/**
 * What the link reports. Never called from inside [HidLink.send]. A listener
 * takes only what it needs: what it does not override, it ignores.
 */
interface LinkListener {
    fun onState(s: LinkState)

    /** The computer switched fine scrolling (the Resolution Multiplier) on or off. */
    fun onFineScroll(enabled: Boolean) = Unit

    /** The computer switched its Caps Lock light on or off. */
    fun onCapsLock(on: Boolean) = Unit
}

interface LinkControl {
    /**
     * Makes the computers able to reach this device and connects to [lastHost], if any.
     * Calling it again while running retries whatever blocked the link and otherwise does nothing.
     */
    fun start(lastHost: HostId?)

    fun connect(host: HostId)

    fun stop()
}
