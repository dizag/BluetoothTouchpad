package io.github.dizag.trackpad.ui

import io.github.dizag.trackpad.core.hid.LinkState
import io.github.dizag.trackpad.core.profile.FirstConnectAnswers
import io.github.dizag.trackpad.ports.Observed

/**
 * The question about a new computer, as the screens see it: the computer to ask about, or null when
 * there is none. The answers may be given from the screens' thread.
 */
interface FirstConnect : FirstConnectAnswers, Observed<LinkState.Connected?>

/** What a screen needs from the application to ask about new computers. */
interface FirstConnectHost {
    val firstConnect: FirstConnect
}
