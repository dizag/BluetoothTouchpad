package io.github.dizag.magnifier.ui

/**
 * Takes two quick presses for one. The button that sends becomes the one that stops at once, so the second press of an
 * unsteady hand would cut the text short.
 */
class OnePress(private val nowMs: () -> Long) {
    private var lastMs: Long? = null

    fun press(act: () -> Unit) {
        val now = nowMs()
        if (lastMs?.let { now - it < PAUSE_MS } == true) return
        lastMs = now
        act()
    }

    private companion object {
        const val PAUSE_MS = 500L
    }
}
