package io.github.dizag.trackpad

import io.github.dizag.shared.ManualQueue
import io.github.dizag.trackpad.core.panel.ClipboardCommand
import io.github.dizag.trackpad.core.panel.PanelKey
import io.github.dizag.trackpad.core.panel.PanelMod
import io.github.dizag.trackpad.ui.panel.RecordingPanelActions
import kotlin.test.Test
import kotlin.test.assertEquals

class CorePanelActionsTest {
    private val queue = ManualQueue()
    private val target = RecordingPanelActions()
    private var asked = 0
    private val input = CorePanelActions(queue) {
        asked++
        target
    }

    @Test
    fun whatTheScreenSaysArrivesOnTheQueueInOrder() {
        input.keyDown(PanelKey.UP)
        input.toggle(PanelMod.SHIFT)
        input.keyUp(PanelKey.UP)
        input.clipboard(ClipboardCommand.PASTE)
        input.keyDown(PanelKey.N1)
        assertEquals(emptyList<String>(), target.said)
        assertEquals(0, asked)

        queue.runAll()

        assertEquals(
            listOf("keyDown UP", "toggle SHIFT", "keyUp UP", "clipboard PASTE", "keyDown N1"),
            target.said,
        )
    }
}
