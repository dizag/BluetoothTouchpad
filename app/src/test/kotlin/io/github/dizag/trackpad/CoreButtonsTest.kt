package io.github.dizag.trackpad

import io.github.dizag.shared.ManualQueue
import io.github.dizag.trackpad.core.hid.MouseButton
import io.github.dizag.trackpad.core.output.ButtonOut
import kotlin.test.Test
import kotlin.test.assertEquals

class CoreButtonsTest {
    private val queue = ManualQueue()
    private val said = mutableListOf<String>()
    private var asked = 0
    private val buttons = CoreButtons(queue) {
        asked++
        object : ButtonOut {
            override fun button(b: MouseButton, down: Boolean) {
                said.add("$b $down")
            }
        }
    }

    @Test
    fun whatTheBarSaysArrivesOnTheQueueInOrder() {
        buttons.button(MouseButton.LEFT, true)
        buttons.button(MouseButton.RIGHT, true)
        buttons.button(MouseButton.LEFT, false)
        assertEquals(emptyList<String>(), said)
        assertEquals(0, asked)

        queue.runAll()

        assertEquals(listOf("LEFT true", "RIGHT true", "LEFT false"), said)
    }
}
