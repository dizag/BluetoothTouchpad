package io.github.dizag.magnifier.core.reading

import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class MovedAgainTest {
    private val moved = MovedAgain()

    private fun still(timeMs: Long, isLit: Boolean = false) = moved.onFrame(look(timeMs), isLit)
    private fun shaken(timeMs: Long, isLit: Boolean = false) = moved.onFrame(look(timeMs, movement = 1f), isLit)

    @Test
    fun nothingIsWaitedForUntilAsked() {
        assertTrue(still(0))
    }

    @Test
    fun oneMoveIsEnough() {
        moved.await()
        assertFalse(still(0))
        assertFalse(still(5000))
        assertTrue(shaken(5100))
        assertTrue(still(5200))
    }

    @Test
    fun theTorchComingOnIsNotAMove() {
        moved.await()
        assertFalse(still(0))
        assertFalse(shaken(100, isLit = true))
        assertFalse(shaken(1000, isLit = true))
        assertFalse(still(1100, isLit = true))
        assertTrue(shaken(1200, isLit = true))
    }

    @Test
    fun theTorchGoingOutIsNotAMove() {
        moved.await()
        still(0, isLit = true)
        still(2000, isLit = true)
        assertFalse(shaken(2100, isLit = false))
        assertTrue(shaken(3200, isLit = false))
    }

    @Test
    fun whatMovedBeforeDoesNotCount() {
        moved.await()
        shaken(0)
        moved.await()
        assertFalse(still(100))
        moved.forget()
        assertTrue(still(200))
    }
}
