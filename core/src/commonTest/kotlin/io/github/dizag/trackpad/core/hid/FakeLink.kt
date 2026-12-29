package io.github.dizag.trackpad.core.hid

/** Records reports; sends fail while [up] is false or as arranged with [fail]. */
class FakeLink(var up: Boolean = true) : HidLink {
    val sent = mutableListOf<HidReport>()
    val attempted = mutableListOf<HidReport>()

    private var failing: (HidReport) -> Boolean = { false }
    private var failuresLeft = 0

    /** Refuses the next [times] reports that are [matching]. */
    fun fail(times: Int = 1, matching: (HidReport) -> Boolean) {
        failing = matching
        failuresLeft = times
    }

    override fun send(report: HidReport): Boolean {
        attempted.add(report)
        val refused = failuresLeft > 0 && failing(report)
        if (refused) failuresLeft--
        val ok = up && !refused
        if (ok) sent.add(report)
        return ok
    }
}
