package io.github.dizag.trackpad.core.typing

import io.github.dizag.trackpad.core.CaretListener

/** DICTATION: refused, because a dictation is being typed. */
enum class ProbeState { IDLE, TYPING, DICTATION }

/** Types all the variants of [probe] once, when that can be done. Lives on the core thread. */
class ProbeRun(
    private val probe: LayoutProbe,
    private val connected: () -> Boolean,
    private val dictating: () -> Boolean,
    private val caret: CaretListener,
    private val onState: (ProbeState) -> Unit,
) {
    private var left = 0

    fun start() {
        if (left > 0 || !connected()) return
        if (dictating()) return onState(ProbeState.DICTATION)
        left = LayoutProbe.VARIANTS.size
        onState(ProbeState.TYPING)
        // What follows the last dictation must not be deleted as if it were that dictation.
        caret.caretMoved()
        LayoutProbe.VARIANTS.forEach { id -> probe.type(id) { over() } }
    }

    private fun over() {
        if (--left == 0) onState(ProbeState.IDLE)
    }
}
