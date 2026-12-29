package io.github.dizag.trackpad.ui

import io.github.dizag.trackpad.core.hid.LinkState
import io.github.dizag.trackpad.core.profile.FirstConnectAnswers

/**
 * The question about a new computer, as the screens see it. Observers are added, removed and
 * called on the screens' thread; the answers may be given from there.
 */
interface FirstConnect : FirstConnectAnswers {
    /** [observer] gets the computer to ask about, or null when there is none. */
    fun observe(observer: (LinkState.Connected?) -> Unit)

    fun stopObserving(observer: (LinkState.Connected?) -> Unit)
}

/** What a screen needs from the application to ask about new computers. */
interface FirstConnectHost {
    val firstConnect: FirstConnect
}
