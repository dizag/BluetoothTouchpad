package io.github.dizag.trackpad

import io.github.dizag.shared.ManualQueue
import io.github.dizag.trackpad.core.dictation.DictationActions
import io.github.dizag.trackpad.core.typing.SpokenLanguage
import io.github.dizag.trackpad.core.typing.SpokenLanguage.ENGLISH
import io.github.dizag.trackpad.core.typing.SpokenLanguage.FRENCH
import kotlin.test.Test
import kotlin.test.assertEquals

class CoreDictationInputTest {
    private val calls = mutableListOf<String>()
    private val queue = ManualQueue()
    private var asked = 0
    private val target = object : DictationActions {
        override fun press(spoken: SpokenLanguage) {
            calls.add("press $spoken")
        }

        override fun release(spoken: SpokenLanguage) {
            calls.add("release $spoken")
        }

        override fun cancel(spoken: SpokenLanguage) {
            calls.add("cancel $spoken")
        }

        override fun enter() {
            calls.add("enter")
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
        input.press(ENGLISH)
        input.release(FRENCH)
        input.cancel(ENGLISH)
        input.enter()
        input.undo()
        input.retype()
        assertEquals(emptyList(), calls)
        assertEquals(0, asked) // the target belongs to the queue's thread
        queue.runAll()
        assertEquals(listOf("press ENGLISH", "release FRENCH", "cancel ENGLISH", "enter", "undo", "retype"), calls)
    }
}
