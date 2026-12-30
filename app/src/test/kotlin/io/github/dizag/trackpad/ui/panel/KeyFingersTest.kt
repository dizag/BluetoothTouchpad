package io.github.dizag.trackpad.ui.panel

import kotlin.test.Test
import kotlin.test.assertEquals

class KeyFingersTest {
    private val said = mutableListOf<String>()
    private val fingers = KeyFingers(object : KeyListener {
        override fun keyDown(id: Int) {
            said.add("down $id")
        }

        override fun keyUp(id: Int) {
            said.add("up $id")
        }

        override fun keyCancelled(id: Int) {
            said.add("cancelled $id")
        }
    })

    @Test
    fun aFingerPressesTheKeyItLandedOnUntilItLifts() {
        fingers.down(0, 5)
        fingers.up(0)
        assertEquals(listOf("down 5", "up 5"), said)
    }

    @Test
    fun severalFingersWorkAtOnce() {
        fingers.down(0, 5)
        fingers.down(1, 6)
        fingers.up(0)
        fingers.up(1)
        assertEquals(listOf("down 5", "down 6", "up 5", "up 6"), said)
    }

    @Test
    fun twoFingersOnOneKeyAreOnePress() {
        fingers.down(0, 5)
        fingers.down(1, 5)
        fingers.up(0)
        assertEquals(listOf("down 5"), said)
        fingers.up(1)
        assertEquals(listOf("down 5", "up 5"), said)
    }

    @Test
    fun aFingerBetweenKeysDoesNothing() {
        fingers.down(0, null)
        fingers.up(0)
        fingers.up(7)
        assertEquals(emptyList<String>(), said)
    }

    @Test
    fun cancelLetsGoOfEveryKeyOnce() {
        fingers.down(0, 5)
        fingers.down(1, 5)
        fingers.down(2, 6)
        fingers.cancel()
        fingers.cancel()
        fingers.up(0)
        fingers.up(2)
        assertEquals(listOf("down 5", "down 6", "cancelled 5", "cancelled 6"), said)
    }

    @Test
    fun aClickIsAPressAndARelease() {
        fingers.click(5)
        assertEquals(listOf("down 5", "up 5"), said)
    }

    @Test
    fun aClickWhileAFingerHoldsTheKeyDoesNotLetGoOfIt() {
        fingers.down(0, 5)
        fingers.click(5)
        assertEquals(listOf("down 5"), said)
    }
}
