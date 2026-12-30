package io.github.dizag.trackpad.ui.panel

class RecordingLettersActions : LettersActions {
    val said = mutableListOf<String>()

    override fun keyDown(k: Int) {
        said.add("keyDown $k")
    }

    override fun keyUp(k: Int) {
        said.add("keyUp $k")
    }

    override fun modDown(mod: Int) {
        said.add("modDown $mod")
    }

    override fun modUp(mod: Int) {
        said.add("modUp $mod")
    }

    override fun modCancelled(mod: Int) {
        said.add("modCancelled $mod")
    }
}
