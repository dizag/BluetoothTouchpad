package io.github.dizag.trackpad.ui

import io.github.dizag.trackpad.bluetooth.Pairing

/** What a screen that can pair a computer needs from the application. */
interface PairingHost {
    val pairing: Pairing

    /** A screen came to the front or got its answer; whatever blocked the link may be gone. */
    fun retryLink()
}
