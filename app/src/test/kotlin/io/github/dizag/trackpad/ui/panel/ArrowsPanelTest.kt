package io.github.dizag.trackpad.ui.panel

import io.github.dizag.trackpad.R
import io.github.dizag.trackpad.core.command.KeyCap
import io.github.dizag.trackpad.core.panel.PanelMod
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

class ArrowsPanelTest {
    private val grid = FakeKeyGrid()
    private val actions = RecordingPanelActions()

    /** A text is named by its resource, so no Android is needed. */
    private val names = mapOf(
        R.string.key_up to "↑",
        R.string.key_down to "↓",
        R.string.key_left to "←",
        R.string.key_right to "→",
        R.string.key_copy to "Copy",
        R.string.key_paste to "Paste",
        R.string.key_delete to "Del",
    )
    private val panel = panel(landscape = true)

    private fun panel(landscape: Boolean) = ArrowsPanel(grid, { names[it] ?: "text $it" }, actions, landscape)

    @Test
    fun onItsSideThePhoneHasDeleteBesidePaste() {
        assertEquals(
            listOf(listOf("Shift", "↑"), listOf("⌥", "←", "↓", "→"), listOf("Copy", "Paste", "Del")),
            grid.labels(),
        )
        assertEquals(listOf(listOf(1f, 3f), listOf(1f, 1f, 1f, 1f), listOf(1f, 1f, 1f)), grid.weights())
    }

    @Test
    fun uprightThePhoneHasDeleteAboveShift() {
        panel(landscape = false)
        assertEquals(
            listOf(listOf("Del", "↑"), listOf("Shift"), listOf("⌥", "←", "↓", "→"), listOf("Copy", "Paste")),
            grid.labels(),
        )
        val rects = keyRects(grid.rows, width = 360f, height = 280f, gap = 4f)
        fun rect(label: String): KeyRect {
            val id = grid.rows.flatMap { it.keys }.single { it.label == label }.id
            return rects.single { it.id == id }
        }
        assertEquals(rect("Shift").left to rect("Shift").right, rect("Del").left to rect("Del").right)
        // The up arrow stands beside both, over the other arrows.
        assertEquals(rect("Del").top to rect("Shift").bottom, rect("↑").top to rect("↑").bottom)
        assertEquals(rect("←").left to rect("→").right, rect("↑").left to rect("↑").right)
        assertTrue(rects.all { it.bottom - it.top >= 48f && it.right - it.left >= 48f })
    }

    @Test
    fun copyPasteAndDeleteStandInALowerRowThatIsStillEasyToHitOnAPhoneOnItsSide() {
        val (up, down, clipboard) = grid.rows.map { it.height }
        assertEquals(up, down)
        assertTrue(clipboard < up)
        val rects = keyRects(grid.rows, width = 360f, height = 280f, gap = 4f)
        assertTrue(rects.all { it.bottom - it.top >= 48f && it.right - it.left >= 48f })
    }

    @Test
    fun onlyTheModifiersAreToggles() {
        assertEquals(listOf("Shift", "⌥"), grid.rows.flatMap { it.keys }.filter { it.toggle }.map { it.label })
    }

    @Test
    fun everySymbolKeyHasADescription() {
        grid.rows.flatMap { it.keys }.filter { it.label !in listOf("Shift", "Copy", "Paste") }
            .forEach { assertNotNull(it.description, it.label) }
    }

    @Test
    fun eachKeySaysWhatItIs() {
        for (label in listOf("↑", "←", "↓", "→", "Shift", "⌥", "Copy", "Paste", "Del")) {
            grid.press(label)
            grid.lift(label)
        }
        assertEquals(
            listOf("UP", "LEFT", "DOWN", "RIGHT").flatMap { listOf("keyDown $it", "keyUp $it") } +
                listOf("toggle SHIFT", "toggle WORD", "clipboard COPY", "clipboard PASTE") +
                listOf("keyDown DELETE", "keyUp DELETE"),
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
        val before = grid.rows[1].keys[0]
        for (cap in listOf(KeyCap("Ctrl"), KeyCap("⌘", "Command"))) {
            panel.showWordMod(cap)
            // Read out by what it does here, not by its name.
            assertEquals(before.copy(label = cap.label), grid.rows[1].keys[0])
        }
    }
}
