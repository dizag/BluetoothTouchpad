package io.github.dizag.trackpad.ui.panel

import io.github.dizag.trackpad.core.Buzz
import io.github.dizag.trackpad.core.Haptics
import io.github.dizag.trackpad.core.panel.PanelKey
import io.github.dizag.trackpad.core.panel.PanelMod

/** A tick under the finger for each press, while [enabled] says so. */
class VibratingPanelActions(
    private val next: PanelActions,
    private val haptics: Haptics,
    private val enabled: () -> Boolean,
) : PanelActions by next {
    override fun keyDown(k: PanelKey) {
        tick()
        next.keyDown(k)
    }

    override fun modDown(m: PanelMod) {
        tick()
        next.modDown(m)
    }

    private fun tick() {
        if (enabled()) haptics.play(Buzz.KEY)
    }
}
