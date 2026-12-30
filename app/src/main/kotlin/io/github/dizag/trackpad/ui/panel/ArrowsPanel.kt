package io.github.dizag.trackpad.ui.panel

import io.github.dizag.trackpad.R
import io.github.dizag.trackpad.core.command.KeyCap
import io.github.dizag.trackpad.core.command.StrokeNames
import io.github.dizag.trackpad.core.hid.Mods
import io.github.dizag.trackpad.core.panel.ClipboardCommand
import io.github.dizag.trackpad.core.panel.PanelKey
import io.github.dizag.trackpad.core.panel.PanelMod
import io.github.dizag.trackpad.core.profile.HostOs
import io.github.dizag.trackpad.core.profile.wordMod

/**
 * The arrows with the two modifiers beside them, and copying and pasting below. Deleting is above
 * Shift, or beside pasting on a phone on its side, where there is no height for one more row.
 */
class ArrowsPanel(
    private val grid: KeyGrid,
    private val text: (Int) -> String,
    private val actions: PanelActions,
    /** Whether the phone is on its side. */
    landscape: Boolean,
) : KeyListener {
    init {
        grid.show(if (landscape) landscapeRows() else portraitRows(), this)
    }

    private fun landscapeRows() = listOf(
        KeyRow(listOf(shift(), up())),
        lowerArrows(),
        clipboard(delete()),
    )

    private fun portraitRows(): List<KeyRow> {
        val up = up().copy(rows = 2)
        val first = KeyRow(listOf(delete(), up), height = 0.75f)
        return listOf(
            first,
            KeyRow(listOf(shift()), height = 0.75f, width = first.width),
            lowerArrows(),
            clipboard(),
        )
    }

    private fun lowerArrows() = KeyRow(
        listOf(
            modifier(WORD, HostOs.ASSUMED.wordMod, text(R.string.key_word_description)),
            arrow(PanelKey.LEFT, R.string.key_left, R.string.key_left_description),
            arrow(PanelKey.DOWN, R.string.key_down, R.string.key_down_description),
            arrow(PanelKey.RIGHT, R.string.key_right, R.string.key_right_description),
        ),
    )

    private fun clipboard(vararg more: KeySpec) =
        KeyRow(listOf(command(COPY, R.string.key_copy), command(PASTE, R.string.key_paste), *more), height = 0.7f)

    private fun shift() = modifier(SHIFT, Mods.SHIFT, null)

    private fun up() = arrow(PanelKey.UP, R.string.key_up, R.string.key_up_description, 3f)

    private fun delete() = KeySpec(
        PanelKey.DELETE.ordinal,
        text(R.string.key_delete),
        description = text(R.string.key_delete_description),
        textSp = 20f,
    )

    fun showLit(lit: Set<PanelMod>) {
        grid.setLit(SHIFT, PanelMod.SHIFT in lit)
        grid.setLit(WORD, PanelMod.WORD in lit)
    }

    /** Names the word button after the modifier it sends. */
    fun showWordMod(cap: KeyCap) = grid.setLabel(WORD, cap.label, text(R.string.key_word_description))

    override fun keyDown(id: Int) = when (id) {
        SHIFT -> actions.toggle(PanelMod.SHIFT)
        WORD -> actions.toggle(PanelMod.WORD)
        COPY -> actions.clipboard(ClipboardCommand.COPY)
        PASTE -> actions.clipboard(ClipboardCommand.PASTE)
        else -> actions.keyDown(PanelKey.entries[id])
    }

    override fun keyUp(id: Int) = when (id) {
        // These have done their work when pressed.
        SHIFT, WORD, COPY, PASTE -> Unit
        else -> actions.keyUp(PanelKey.entries[id])
    }

    private fun modifier(id: Int, mod: Int, description: String?) =
        KeySpec(id, StrokeNames.cap(mod, HostOs.ASSUMED).label, description = description, textSp = 20f, toggle = true)

    private fun command(id: Int, label: Int) = KeySpec(id, text(label), textSp = 20f)

    private fun arrow(key: PanelKey, label: Int, description: Int, weight: Float = 1f) =
        KeySpec(key.ordinal, text(label), weight, text(description), textSp = 36f)

    private companion object {
        // Apart from the ids of the arrows and Delete, which are the ordinals of their keys.
        const val SHIFT = -1
        const val WORD = -2
        const val COPY = -3
        const val PASTE = -4
    }
}
