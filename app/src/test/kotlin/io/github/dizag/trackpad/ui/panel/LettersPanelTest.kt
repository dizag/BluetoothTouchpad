package io.github.dizag.trackpad.ui.panel

import io.github.dizag.trackpad.R
import io.github.dizag.trackpad.core.hid.Keys
import io.github.dizag.trackpad.core.hid.Mods
import io.github.dizag.trackpad.core.profile.HostOs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull

class LettersPanelTest {
    private val said = mutableListOf<String>()
    private val actions = object : KeyActions<Int, Int> {
        override fun keyDown(k: Int) {
            said.add("keyDown $k")
        }

        override fun keyUp(k: Int) {
            said.add("keyUp $k")
        }

        override fun modDown(m: Int) {
            said.add("modDown $m")
        }

        override fun modUp(m: Int) {
            said.add("modUp $m")
        }
    }
    private val grid = FakeKeyGrid()

    /** A text is named by its resource, so no Android is needed. */
    private val names = mapOf(
        R.string.key_backspace to "⌫",
        R.string.key_delete to "Del",
        R.string.key_shift to "Shift",
        R.string.key_ctrl to "Ctrl",
        R.string.key_option to "⌥",
        R.string.key_alt to "Alt",
        R.string.key_command to "⌘",
        R.string.key_win to "Win",
        R.string.key_super to "Super",
    )
    private val panel = LettersPanel(grid, { names[it] ?: "text $it" }, actions)

    @Test
    fun theKeysStandAsOnAKeyboard() {
        assertEquals(
            listOf(
                listOf("Esc", "1", "2", "3", "4", "5", "6", "7", "8", "9", "0", "-", "=", "⌫"),
                listOf("Tab", "Q", "W", "E", "R", "T", "Y", "U", "I", "O", "P", "[", "]"),
                listOf("Caps Lock", "A", "S", "D", "F", "G", "H", "J", "K", "L", ";", "'", "Enter"),
                listOf("Shift", "Z", "X", "C", "V", "B", "N", "M", ",", ".", "/", "↑", "Del"),
                listOf("Ctrl", "⌥", "⌘", "`", "Space", "\\", "←", "↓", "→"),
            ),
            grid.labels(),
        )
    }

    @Test
    fun aKeySaysItsUsageAndAModifierItsBit() {
        for (label in listOf("Q", "Space", "Shift", "⌘")) {
            grid.press(label)
            grid.lift(label)
        }
        assertEquals(
            listOf(
                "keyDown ${Keys.Q}", "keyUp ${Keys.Q}",
                "keyDown ${Keys.SPACE}", "keyUp ${Keys.SPACE}",
                "modDown ${Mods.SHIFT}", "modUp ${Mods.SHIFT}",
                "modDown ${Mods.GUI}", "modUp ${Mods.GUI}",
            ),
            said,
        )
    }

    @Test
    fun theModifiersAreNamedAsOnTheComputer() {
        val expected = mapOf(
            HostOs.WINDOWS to listOf("Ctrl", "Alt", "Win"),
            HostOs.LINUX_GNOME to listOf("Ctrl", "Alt", "Super"),
            HostOs.LINUX_KDE to listOf("Ctrl", "Alt", "Super"),
            HostOs.MAC to listOf("Ctrl", "⌥", "⌘"),
        )
        for ((os, labels) in expected) {
            panel.showOs(os)
            assertEquals(labels, grid.labels().last().take(3), "$os")
        }
    }

    @Test
    fun theLitModifiersAreLit() {
        panel.showLit(Mods.SHIFT or Mods.GUI)
        assertEquals(setOf("Shift", "⌘"), grid.lit)
        panel.showLit(0)
        assertEquals(emptySet(), grid.lit)
    }

    @Test
    fun everySymbolKeyHasADescription() {
        val words = setOf("Esc", "Tab", "Caps Lock", "Enter", "Space", "Shift", "Ctrl", "⌥", "⌘")
        grid.rows.flatMap { it.keys }
            .filter { it.label !in words && !it.label.first().isLetterOrDigit() }
            .forEach { assertNotNull(it.description, it.label) }
    }
}
