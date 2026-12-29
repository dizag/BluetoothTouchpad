package io.github.dizag.trackpad.ui

import java.util.concurrent.Executor
import kotlin.test.Test
import kotlin.test.assertEquals

class ScreenValueTest {
    private val waiting = mutableListOf<Runnable>()
    private val screens = Executor { waiting.add(it) }
    private val value = ScreenValue(screens, "a")
    private val seen = mutableListOf<String>()
    private val observer: (String) -> Unit = { seen.add(it) }

    private fun run() {
        waiting.toList().also { waiting.clear() }.forEach { it.run() }
    }

    @Test
    fun aNewObserverHearsTheLastValueAtOnce() {
        value.set("b")
        value.observe(observer)
        assertEquals(listOf("b"), seen)
    }

    @Test
    fun aChangeIsHeardOnTheScreensThread() {
        value.observe(observer)
        value.set("b")
        assertEquals(listOf("a"), seen)
        run()
        assertEquals(listOf("a", "b"), seen)
    }

    @Test
    fun aStoppedObserverHearsNothing() {
        value.observe(observer)
        value.stopObserving(observer)
        value.set("b")
        run()
        assertEquals(listOf("a"), seen)
    }
}
