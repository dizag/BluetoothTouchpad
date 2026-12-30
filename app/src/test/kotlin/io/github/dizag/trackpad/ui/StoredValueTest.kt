package io.github.dizag.trackpad.ui

import io.github.dizag.trackpad.ManualQueue
import java.util.concurrent.Executor
import kotlin.test.Test
import kotlin.test.assertEquals

class StoredValueTest {
    private val queue = ManualQueue()
    private var stored = "old"
    private val value = StoredValue(queue, Executor { it.run() }, "unread") { stored }
    private val seen = mutableListOf<String>()
    private val observer: (String) -> Unit = { seen.add(it) }

    @Test
    fun itIsReadOnTheQueueWhenAScreenStarts() {
        value.observe(observer)
        assertEquals(listOf("unread"), seen)
        queue.runAll()
        assertEquals(listOf("unread", "old"), seen)
    }

    @Test
    fun aRefreshShowsWhatChangedSince() {
        value.observe(observer)
        queue.runAll()
        stored = "new"
        value.refresh()
        queue.runAll()
        assertEquals("new", seen.last())
    }

    @Test
    fun aScreenThatStoppedHearsNoMore() {
        value.observe(observer)
        value.stopObserving(observer)
        queue.runAll()
        assertEquals(1, seen.size)
    }
}
