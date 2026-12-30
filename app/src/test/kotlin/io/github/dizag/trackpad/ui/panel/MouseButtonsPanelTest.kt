package io.github.dizag.trackpad.ui.panel

import io.github.dizag.trackpad.R
import io.github.dizag.trackpad.core.hid.MouseButton
import io.github.dizag.trackpad.core.output.ButtonOut
import kotlin.test.Test
import kotlin.test.assertEquals

class MouseButtonsPanelTest {
    private val said = mutableListOf<String>()
    private val grid = FakeKeyGrid()
    private val names = mapOf(
        R.string.left_button_label to "L",
        R.string.right_button_label to "R",
        R.string.left_button to "Left button",
        R.string.right_button to "Right button",
    )

    init {
        MouseButtonsPanel(
            grid,
            names::getValue,
            object : ButtonOut {
                override fun button(b: MouseButton, down: Boolean) {
                    said.add("${if (down) "down" else "up"} $b")
                }
            },
        )
    }

    @Test
    fun leftAndRightStandSideBySideWithTheirNames() {
        assertEquals(listOf(listOf("L", "R")), grid.labels())
        assertEquals(listOf("Left button", "Right button"), grid.rows.single().keys.map { it.description })
    }

    @Test
    fun aKeyHoldsItsMouseButton() {
        grid.press("L")
        grid.press("R")
        grid.lift("L")
        grid.lift("R")
        assertEquals(listOf("down LEFT", "down RIGHT", "up LEFT", "up RIGHT"), said)
    }
}
