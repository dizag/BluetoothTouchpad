package io.github.dizag.trackpad.core.hid

/** Records reports; while [up] is false every send fails. */
class FakeLink(var up: Boolean = true) : HidLink {
    val sent = mutableListOf<HidReport>()
    val attempted = mutableListOf<HidReport>()

    override fun send(report: HidReport): Boolean {
        attempted.add(report)
        if (up) sent.add(report)
        return up
    }
}
