package io.github.dizag.trackpad.core.panel

import io.github.dizag.trackpad.core.output.KeyOut
import io.github.dizag.trackpad.core.output.KeyStep

/** Typing that nothing of [hold] is down during: it is let go of before each batch. */
class LetGoFirstKeyOut(
    private val out: KeyOut,
    private val hold: PanelHold,
) : KeyOut {
    override fun submit(
        batch: List<KeyStep>,
        onSent: (steps: Int) -> Unit,
        onDone: (completed: Boolean) -> Unit,
    ) {
        hold.letGo()
        out.submit(batch, onSent, onDone)
    }
}
