package io.github.dizag.trackpad.core.panel

import io.github.dizag.trackpad.core.output.KeyOut
import io.github.dizag.trackpad.core.output.KeyStep

/** Typing that no panel modifier stays on through. */
class UnlatchingKeyOut(
    private val out: KeyOut,
    private val modifiers: PanelInput,
) : KeyOut {
    override fun submit(
        batch: List<KeyStep>,
        onSent: (steps: Int) -> Unit,
        onDone: (completed: Boolean) -> Unit,
    ) {
        modifiers.clear()
        out.submit(batch, onSent) { completed ->
            // A button touched during the typing is lit but never reached the computer.
            modifiers.clear()
            onDone(completed)
        }
    }
}
