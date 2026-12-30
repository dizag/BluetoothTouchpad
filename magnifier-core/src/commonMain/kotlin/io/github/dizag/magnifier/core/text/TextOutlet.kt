package io.github.dizag.magnifier.core.text

import io.github.dizag.shared.Observed

/** Whether the text of a page can go out of the magnifier now. */
sealed interface OutletState {
    /** There is nowhere to send it. */
    data object Closed : OutletState

    /** [skipped] are the characters of the last text that could not be sent. */
    data class Open(val skipped: String = "") : OutletState

    data object Sending : OutletState

    /** Told to stop; the last words are still on their way. */
    data object Stopping : OutletState
}

/** Where the text of a page can be sent. What is at the other end is up to the application. */
interface TextOutlet {
    val state: Observed<OutletState>

    /** Does nothing unless the outlet is open. */
    fun send(text: String)

    fun stop()
}
