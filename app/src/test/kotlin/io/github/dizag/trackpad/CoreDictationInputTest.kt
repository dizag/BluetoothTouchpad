package io.github.dizag.trackpad

import io.github.dizag.trackpad.core.dictation.DictationActions
import kotlin.test.Test
import kotlin.test.assertEquals

class CoreDictationInputTest {
    private val calls = mutableListOf<String>()
    private val queue = ManualQueue()
    private var asked = 0
    private val target = object : DictationActions {
        override fun press() {
            calls.add("press")
        }

        override fun release() {
            calls.add("release")
        }

        override fun undo() {
            calls.add("undo")
        }

        override fun retype() {
            calls.add("retype")
        }
    }
    private val input = CoreDictationInput(queue) {
        asked++
        target
    }

    @Test
    fun everythingIsDoneOnTheQueueInOrder() {
        input.press()
        input.release()
        input.undo()
        input.retype()
        assertEquals(emptyList(), calls)
        assertEquals(0, asked) // the target belongs to the queue's thread
        queue.runAll()
        assertEquals(listOf("press", "release", "undo", "retype"), calls)
    }
}
