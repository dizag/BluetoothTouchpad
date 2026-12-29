package io.github.dizag.trackpad.ui.panel

import io.github.dizag.trackpad.R
import io.github.dizag.trackpad.core.hid.Mods
import io.github.dizag.trackpad.core.panel.PanelMod
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull

class ArrowsPanelTest {
    private val grid = FakeKeyGrid()
    private val actions = RecordingPanelActions()

    /** A text is named by its resource, so no Android is needed. */
    private val names = mapOf(
        R.string.key_shift to "Shift",
        R.string.key_ctrl to "Ctrl",
        R.string.key_option to "⌥",
        R.string.key_command to "⌘",
        R.string.key_up to "↑",
        R.string.key_down to "↓",
        R.string.key_left to "←",
        R.string.key_right to "→",
    )
    private val panel = ArrowsPanel(grid, { names[it] ?: "text $it" }, actions)

    @Test
    fun theKeysStandAsDesigned() {
        assertEquals(listOf(listOf("Shift", "↑"), listOf("⌥", "←", "↓", "→")), grid.labels())
        assertEquals(listOf(listOf(1f, 3f), listOf(1f, 1f, 1f, 1f)), grid.weights())
    }

    @Test
    fun everySymbolKeyHasADescription() {
        grid.rows.flatMap { it.keys }.filter { it.label != "Shift" }.forEach { assertNotNull(it.description, it.label) }
    }

    @Test
    fun eachKeySaysWhatItIs() {
        for (label in listOf("↑", "←", "↓", "→", "Shift", "⌥")) {
            grid.press(label)
            grid.lift(label)
        }
        assertEquals(
            listOf("UP", "LEFT", "DOWN", "RIGHT").flatMap { listOf("keyDown $it", "keyUp $it") } +
                listOf("modDown SHIFT", "modUp SHIFT", "modDown WORD", "modUp WORD"),
            actions.said,
        )
    }

    @Test
    fun theLitModifiersAreLit() {
        panel.showLit(setOf(PanelMod.SHIFT, PanelMod.WORD))
        assertEquals(setOf("Shift", "⌥"), grid.lit)
        panel.showLit(setOf(PanelMod.WORD))
        assertEquals(setOf("⌥"), grid.lit)
    }

    @Test
    fun theWordButtonIsNamedAfterItsModifier() {
        for ((mod, label) in listOf(Mods.CTRL to "Ctrl", Mods.GUI to "⌘", Mods.ALT to "⌥")) {
            panel.showWordMod(mod)
            assertEquals(label, grid.labels()[1][0])
        }
    }
}
