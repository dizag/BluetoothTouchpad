package io.github.dizag.magnifier.ui

/** Which presses of the button for sending count. It also stops, so a press can come when it has just changed. */
class OnePress(private val nowMs: () -> Long) {
    private var deafUntilMs: Long? = null

    private var shown: SendKey? = null

    /** Told each time the button is drawn. A press just after it became Send was meant for the Stop before it. */
    fun shows(key: SendKey) {
        if (key == SendKey.SEND && shown != key) beDeafFor(AFTER_CHANGE_MS)
        shown = key
    }

    /** Two quick presses are one: the second would stop what the first has just sent. */
    fun press(act: () -> Unit) {
        if (deafUntilMs?.let { nowMs() < it } == true) return
        beDeafFor(BETWEEN_PRESSES_MS)
        act()
    }

    private fun beDeafFor(timeMs: Long) {
        deafUntilMs = nowMs() + timeMs
    }

    private companion object {
        const val BETWEEN_PRESSES_MS = 500L

        /** Longer: the person has to see the change, and a text typed twice cannot be taken back. */
        const val AFTER_CHANGE_MS = 1_000L
    }
}
