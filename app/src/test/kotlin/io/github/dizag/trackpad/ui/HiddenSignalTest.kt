package io.github.dizag.trackpad.ui

import kotlin.test.Test
import kotlin.test.assertEquals

class HiddenSignalTest {
    private val signal = HiddenSignal()
    private var heard = 0
    private val listener: () -> Unit = { heard++ }

    @Test
    fun saysNothingUntilTheAppIsHidden() {
        signal.observe(listener)
        assertEquals(0, heard)
        signal.hidden()
        assertEquals(1, heard)
    }

    @Test
    fun aScreenThatIsGoneHearsNoMore() {
        signal.observe(listener)
        signal.stopObserving(listener)
        signal.hidden()
        assertEquals(0, heard)
    }

    @Test
    fun aListenerMayLeaveWhileItIsTold() {
        lateinit var once: () -> Unit
        once = {
            heard++
            signal.stopObserving(once)
        }
        signal.observe(once)
        signal.observe(listener)
        signal.hidden()
        signal.hidden()
        assertEquals(3, heard)
    }
}
