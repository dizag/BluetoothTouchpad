package io.github.dizag.trackpad.ui.panel

import io.github.dizag.trackpad.R
import io.github.dizag.trackpad.core.hid.Mods
import io.github.dizag.trackpad.core.panel.PanelKey
import io.github.dizag.trackpad.core.panel.PanelMod

/** The arrows with the two modifiers beside them. */
class ArrowsPanel(
    private val grid: KeyGrid,
    private val text: (Int) -> String,
    private val actions: PanelActions,
) : KeyListener {
    init {
        grid.show(
            listOf(
                KeyRow(
                    listOf(
                        modifier(SHIFT, R.string.key_shift, null),
                        arrow(PanelKey.UP, R.string.key_up, R.string.key_up_description, 3f),
                    ),
                ),
                KeyRow(
                    listOf(
                        modifier(WORD, wordLabel(Mods.ALT), R.string.key_word_description),
                        arrow(PanelKey.LEFT, R.string.key_left, R.string.key_left_description),
                        arrow(PanelKey.DOWN, R.string.key_down, R.string.key_down_description),
                        arrow(PanelKey.RIGHT, R.string.key_right, R.string.key_right_description),
                    ),
                ),
            ),
            this,
        )
    }

    fun showLit(lit: Set<PanelMod>) {
        grid.setLit(SHIFT, PanelMod.SHIFT in lit)
        grid.setLit(WORD, PanelMod.WORD in lit)
    }

    /** Names the word button after the modifier it sends. */
    fun showWordMod(mod: Int) = grid.setLabel(WORD, text(wordLabel(mod)))

    override fun keyDown(id: Int) = when (id) {
        SHIFT -> actions.modDown(PanelMod.SHIFT)
        WORD -> actions.modDown(PanelMod.WORD)
        else -> actions.keyDown(PanelKey.entries[id])
    }

    override fun keyUp(id: Int) = when (id) {
        SHIFT -> actions.modUp(PanelMod.SHIFT)
        WORD -> actions.modUp(PanelMod.WORD)
        else -> actions.keyUp(PanelKey.entries[id])
    }

    private fun modifier(id: Int, label: Int, description: Int?) =
        KeySpec(id, text(label), description = description?.let(text), textSp = 20f)

    private fun arrow(key: PanelKey, label: Int, description: Int, weight: Float = 1f) =
        KeySpec(key.ordinal, text(label), weight, text(description), textSp = 36f)

    private fun wordLabel(mod: Int): Int = when (mod) {
        Mods.ALT -> R.string.key_option
        Mods.GUI -> R.string.key_command
        else -> R.string.key_ctrl
    }

    private companion object {
        // Apart from the ids of the arrows, which are the ordinals of their keys.
        const val SHIFT = -1
        const val WORD = -2
    }
}
