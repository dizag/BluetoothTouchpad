package io.github.dizag.trackpad.core.hid

/** The connection to the computer. */
interface HidLink {
    /** Returns false if the report could not be sent. */
    fun send(report: HidReport): Boolean
}
