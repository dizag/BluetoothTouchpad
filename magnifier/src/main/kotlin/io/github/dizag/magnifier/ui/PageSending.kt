package io.github.dizag.magnifier.ui

import io.github.dizag.magnifier.core.text.OutletState
import io.github.dizag.magnifier.core.text.TextOutlet

/**
 * Sends the text of the page that is shown. The outlet outlives the pages, so what it says of the last text is kept
 * from a page that the text was not of. Lives as long as the magnifier, also when the phone is turned.
 */
class PageSending(private val outlet: TextOutlet) {
    private var isOfThisPage = false

    fun send(text: String) {
        isOfThisPage = true
        outlet.send(text)
    }

    fun stop() = outlet.stop()

    fun newPage() {
        isOfThisPage = false
    }

    /** [state] as the page that is shown is to hear it. */
    fun forThisPage(state: OutletState): OutletState =
        if (state is OutletState.Open && !isOfThisPage) OutletState.Open() else state
}
