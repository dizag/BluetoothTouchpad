package io.github.dizag.trackpad.ui

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class HoldFingerTest {
    private val said = mutableListOf<String>()
    private val hold = HoldFinger({ said.add("down") }, { said.add("up") }, { said.add("cancelled") })

    @Test
    fun heldFromTheFingersLandingToItsLifting() {
        hold.down(3)
        assertTrue(hold.isHeld)
        hold.up(3)
        assertFalse(hold.isHeld)
        assertEquals(listOf("down", "up"), said)
    }

    @Test
    fun anotherFingerDoesNotKeepItHeld() {
        hold.down(0)
        hold.down(1)
        hold.up(0)
        assertFalse(hold.isHeld)
        assertEquals(listOf("down", "up"), said)
    }

    @Test
    fun anotherFingerLiftingDoesNotEndTheHold() {
        hold.down(0)
        hold.down(1)
        hold.up(1)
        assertTrue(hold.isHeld)
        assertEquals(listOf("down"), said)
    }

    @Test
    fun afterTheOwnerLiftsAnotherPressHolds() {
        hold.down(0)
        hold.down(1)
        hold.up(0)
        hold.down(2)
        hold.up(1)
        assertTrue(hold.isHeld)
        assertEquals(listOf("down", "up", "down"), said)
    }

    @Test
    fun aHoldInterruptedByATurnOfTheScreenEndsAsIfTheFingerWereLifted() {
        hold.down(0)
        hold.interrupt(byTurn = true)
        hold.interrupt(byTurn = false)
        hold.up(0)
        assertFalse(hold.isHeld)
        assertEquals(listOf("down", "up"), said)
    }

    @Test
    fun aTurnOfTheScreenWithNoFingerOnItSaysNothing() {
        hold.interrupt(byTurn = true)
        assertEquals(emptyList<String>(), said)
    }

    @Test
    fun aHoldInterruptedOtherwiseIsCancelledOnceAndNotLetGo() {
        hold.down(0)
        hold.interrupt(byTurn = false)
        hold.interrupt(byTurn = true)
        hold.up(0)
        assertFalse(hold.isHeld)
        assertEquals(listOf("down", "cancelled"), said)
    }
}
