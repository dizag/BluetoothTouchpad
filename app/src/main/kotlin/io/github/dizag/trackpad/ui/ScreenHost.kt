package io.github.dizag.trackpad.ui

import io.github.dizag.trackpad.bluetooth.Pairing

/** What the screen needs from the application. */
interface ScreenHost {
    val status: LinkStatus
    val pairing: Pairing

    /** A screen came to the front; whatever blocked the link may be gone. */
    fun retryLink()

    /** Where the touches on the trackpad go. */
    val touch: TouchInput
}
