package io.github.dizag.trackpad.ui

import io.github.dizag.trackpad.bluetooth.Pairing

/** What the screen needs from the application. */
interface ScreenHost {
    val status: LinkStatus
    val pairing: Pairing

    /** A screen came to the front; whatever blocked the link may be gone. */
    fun retryLink()

    /** Temporary check of the link: moves the computer's cursor to the right. */
    fun moveCursorRight()
}
