package io.github.dizag.trackpad

import io.github.dizag.shared.ManualQueue
import io.github.dizag.trackpad.core.hid.Keys
import io.github.dizag.trackpad.core.hid.Mods
import io.github.dizag.trackpad.ui.panel.RecordingLettersActions
import kotlin.test.Test
import kotlin.test.assertEquals

class CoreLettersActionsTest {
    private val queue = ManualQueue()
    private val target = RecordingLettersActions()
    private val input = CoreLettersActions(queue) { target }

    @Test
    fun whatTheScreenSaysArrivesOnTheQueueInOrder() {
        input.modDown(Mods.SHIFT)
        input.keyDown(Keys.A)
        input.modUp(Mods.SHIFT)
        input.keyUp(Keys.A)
        input.modCancelled(Mods.GUI)
        assertEquals(emptyList<String>(), target.said)

        queue.runAll()

        assertEquals(
            listOf("modDown 2", "keyDown 4", "modUp 2", "keyUp 4", "modCancelled 8"),
            target.said,
        )
    }
}
