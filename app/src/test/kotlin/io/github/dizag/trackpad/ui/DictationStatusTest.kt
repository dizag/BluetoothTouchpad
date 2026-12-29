package io.github.dizag.trackpad.ui

import io.github.dizag.trackpad.ManualQueue
import java.util.concurrent.Executor
import kotlin.test.Test
import kotlin.test.assertEquals

class DictationStatusTest {
    private val screens = ManualQueue()
    private val status = DictationStatus(Executor { screens.post(it::run) })
    private val seen = mutableListOf<String>()
    private val observer: (String) -> Unit = { seen.add(it) }

    @Test
    fun aScreenSeesTheLastTextAndEachNewOne() {
        status.show("едно")
        screens.runAll()
        status.observe(observer)
        status.show("две")
        assertEquals(listOf("едно"), seen)
        screens.runAll()
        assertEquals(listOf("едно", "две"), seen)
    }

    @Test
    fun aScreenThatStoppedHearsNothing() {
        status.observe(observer)
        status.stopObserving(observer)
        status.show("едно")
        screens.runAll()
        assertEquals(listOf(""), seen)
    }
}
