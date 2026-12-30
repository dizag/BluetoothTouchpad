package io.github.dizag.magnifier.ui

import io.github.dizag.magnifier.core.text.OutletState
import io.github.dizag.magnifier.core.text.TextOutlet

/**
 * Sends the text of the page that is shown. The outlet outlives the pages, so what it says of the last text is kept
 * from a page that the text was not of. Lives as long as the magnifier, also when the phone is turned.
 */
class PageSending(private val outlet: TextOutlet) {
    private var last: OutletState = OutletState.Closed

    /** What the outlet said when this page was given to it, until it says something else: it may refuse the text. */
    private var askedIn: OutletState? = null
    private var isOfThisPage = false
    private var isClosed = false

    /** The outlet as the page that is shown is to hear of it. */
    val state: OutletState
        get() = if (last is OutletState.Open && !isOfThisPage) OutletState.Open() else last

    fun changed(state: OutletState) {
        last = state
        if (askedIn == null || state == askedIn) return
        askedIn = null
        isOfThisPage = isOfThisPage || state != OutletState.Closed
    }

    fun send(text: String) {
        askedIn = last
        outlet.send(text)
    }

    fun stop() = outlet.stop()

    fun newPage() {
        askedIn = null
        isOfThisPage = false
    }

    /**
     * The magnifier is closed for good: nobody is left to see what is typed. Only the first call stops, because by the
     * next one another magnifier may be sending.
     */
    fun close() {
        if (isClosed) return
        isClosed = true
        stop()
    }
}
