package io.github.dizag.trackpad.core.output

import io.github.dizag.trackpad.core.hid.MouseButton
import io.github.dizag.trackpad.core.hid.MouseButton.LEFT
import kotlin.test.Test
import kotlin.test.assertEquals

class CaretButtonsTest {
    private val said = mutableListOf<String>()
    private val buttons = CaretButtons(
        object : ButtonOut {
            override fun button(b: MouseButton, down: Boolean) {
                said.add("$b $down")
            }
        },
    ) { said.add("caret") }

    @Test
    fun aPressMayMoveTheCaretAndAReleaseDoesNot() {
        buttons.button(LEFT, true)
        buttons.button(LEFT, false)
        assertEquals(listOf("caret", "LEFT true", "LEFT false"), said)
    }
}
