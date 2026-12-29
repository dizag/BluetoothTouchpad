package io.github.dizag.trackpad.ui.panel

import io.github.dizag.trackpad.R
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull

class NumbersPanelTest {
    private val grid = FakeKeyGrid()
    private val actions = RecordingPanelActions()
    private val names = mapOf(
        R.string.key_backspace to "⌫",
        R.string.key_divide to "/",
        R.string.key_times to "*",
        R.string.key_minus to "−",
        R.string.key_plus to "+",
        R.string.key_comma to ",",
        R.string.key_point to ".",
        R.string.key_enter to "Enter",
    )

    init {
        NumbersPanel(grid, { names[it] ?: "text $it" }, actions)
    }

    @Test
    fun theKeysStandAsDesigned() {
        assertEquals(
            listOf(
                listOf("⌫", "/", "*", "−"),
                listOf("7", "8", "9", "+"),
                listOf("4", "5", "6", ","),
                listOf("1", "2", "3", "."),
                listOf("0", "Enter"),
            ),
            grid.labels(),
        )
        assertEquals(listOf(2f, 2f), grid.weights().last())
    }

    @Test
    fun everySymbolKeyHasADescription() {
        val symbols = listOf("⌫", "/", "*", "−", "+", ",", ".")
        grid.rows.flatMap { it.keys }.filter { it.label in symbols }.forEach { assertNotNull(it.description, it.label) }
    }

    @Test
    fun eachKeySaysWhatItIs() {
        for (label in grid.labels().flatten()) grid.press(label)
        assertEquals(
            listOf(
                "BACKSPACE", "DIVIDE", "TIMES", "MINUS",
                "N7", "N8", "N9", "PLUS",
                "N4", "N5", "N6", "COMMA",
                "N1", "N2", "N3", "POINT",
                "N0", "ENTER",
            ).map { "keyDown $it" },
            actions.said,
        )
        grid.lift("0")
        assertEquals("keyUp N0", actions.said.last())
    }
}
