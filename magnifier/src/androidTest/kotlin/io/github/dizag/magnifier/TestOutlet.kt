package io.github.dizag.magnifier

import io.github.dizag.magnifier.core.text.OutletState
import io.github.dizag.magnifier.core.text.TextOutlet
import io.github.dizag.shared.Observed

/** Leads nowhere and counts what the screen does with it. */
class TestOutlet : TextOutlet, Observed<OutletState> {
    var stops = 0
    var observers = 0
        private set

    override val state: Observed<OutletState> = this

    override fun observe(observer: (OutletState) -> Unit) {
        observers++
        observer(OutletState.Open())
    }

    override fun stopObserving(observer: (OutletState) -> Unit) {
        observers--
    }

    override fun send(text: String) = Unit

    override fun stop() {
        stops++
    }
}
