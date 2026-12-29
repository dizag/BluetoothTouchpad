package io.github.dizag.trackpad.ui

import io.github.dizag.trackpad.core.hid.MouseButton
import io.github.dizag.trackpad.core.hid.MouseButton.LEFT
import io.github.dizag.trackpad.core.hid.MouseButton.RIGHT
import io.github.dizag.trackpad.core.output.ButtonOut
import kotlin.test.Test
import kotlin.test.assertEquals

class BarFingersTest {
    private val said = mutableListOf<String>()
    private val fingers = BarFingers(
        object : ButtonOut {
            override fun button(b: MouseButton, down: Boolean) {
                said.add("${if (down) "down" else "up"} $b")
            }
        },
    )

    @Test
    fun aFingerHoldsTheButtonItLandedOnUntilItLifts() {
        fingers.down(0, RIGHT)
        assertEquals(listOf("down RIGHT"), said)
        fingers.up(0)
        assertEquals(listOf("down RIGHT", "up RIGHT"), said)
    }

    @Test
    fun aButtonIsDownFromItsFirstFingerToItsLast() {
        fingers.down(0, LEFT)
        fingers.down(1, LEFT)
        fingers.down(2, RIGHT)
        fingers.up(0)
        fingers.up(2)
        fingers.up(1)
        assertEquals(listOf("down LEFT", "down RIGHT", "up RIGHT", "up LEFT"), said)
    }

    @Test
    fun cancelLetsGoOnce() {
        fingers.down(0, LEFT)
        fingers.cancel()
        fingers.cancel()
        fingers.up(0)
        assertEquals(listOf("down LEFT", "up LEFT"), said)
    }

    @Test
    fun aClickIsAPressAndARelease() {
        fingers.click(LEFT)
        assertEquals(listOf("down LEFT", "up LEFT"), said)
    }

    @Test
    fun aClickWhileAFingerHoldsTheButtonDoesNotLetGoOfIt() {
        fingers.down(0, LEFT)
        fingers.click(LEFT)
        assertEquals(listOf("down LEFT"), said)
    }
}
