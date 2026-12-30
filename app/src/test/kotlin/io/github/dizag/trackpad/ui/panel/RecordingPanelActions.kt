package io.github.dizag.trackpad.ui.panel

import io.github.dizag.trackpad.core.panel.ClipboardCommand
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

    override fun toggle(m: PanelMod) {
        said.add("toggle $m")
    }

    override fun clipboard(c: ClipboardCommand) {
        said.add("clipboard $c")
    }

    override fun left() {
        said.add("left")
    }
}
