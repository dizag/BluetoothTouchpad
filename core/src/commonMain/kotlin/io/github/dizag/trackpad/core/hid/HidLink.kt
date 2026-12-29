package io.github.dizag.trackpad.core.hid

/** The connection to the computer. */
interface HidLink {
    /** Returns false if the report could not be sent. Must not call back into the sender. */
    fun send(report: HidReport): Boolean
}
