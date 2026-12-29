package io.github.dizag.trackpad.ui.panel

import io.github.dizag.trackpad.core.panel.PanelKey
import io.github.dizag.trackpad.core.panel.PanelMod

class RecordingPanelActions : PanelActions {
    val said = mutableListOf<String>()

    override fun keyDown(k: PanelKey) {
        said.add("keyDown $k")
    }

    override fun keyUp(k: PanelKey) {
        said.add("keyUp $k")
    }

    override fun modDown(m: PanelMod) {
        said.add("modDown $m")
    }

    override fun modUp(m: PanelMod) {
        said.add("modUp $m")
    }

    override fun left() {
        said.add("left")
    }
}
