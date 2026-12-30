package io.github.dizag.trackpad.ui

import java.util.concurrent.Executor
import kotlin.test.Test
import kotlin.test.assertEquals

class WatchingTest {
    private val number = ScreenValue(Executor { it.run() }, 1)
    private val word = ScreenValue(Executor { it.run() }, "a")
    private val seen = mutableListOf<Any>()
    private val watching = Watching().apply {
        add(number) { seen.add(it) }
        add(word) { seen.add(it) }
    }

    @Test
    fun nothingIsHeardBeforeTheStart() {
        number.set(2)
        assertEquals(emptyList(), seen)
    }

    @Test
    fun theStartTellsTheLastValuesInOrderAndThenTheChanges() {
        watching.start()
        word.set("b")
        assertEquals(listOf<Any>(1, "a", "b"), seen)
    }

    @Test
    fun afterTheStopNothingIsHeardUntilTheNextStart() {
        watching.start()
        watching.stop()
        number.set(2)
        word.set("b")
        assertEquals(listOf<Any>(1, "a"), seen)
        watching.start()
        assertEquals(listOf<Any>(1, "a", 2, "b"), seen)
    }
}
