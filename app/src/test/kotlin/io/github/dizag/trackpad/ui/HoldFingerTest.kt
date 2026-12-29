package io.github.dizag.trackpad.ui

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class HoldFingerTest {
    private val said = mutableListOf<String>()
    private val hold = HoldFinger(object : TalkActions {
        override fun talkDown() {
            said.add("down")
        }

        override fun talkUp() {
            said.add("up")
        }
    })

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
    fun cancelLetsGoOnce() {
        hold.down(0)
        hold.cancel()
        hold.cancel()
        hold.up(0)
        assertEquals(listOf("down", "up"), said)
    }
}
