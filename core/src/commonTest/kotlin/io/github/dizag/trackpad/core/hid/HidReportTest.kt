package io.github.dizag.trackpad.core.hid

import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class HidReportTest {
    @Test
    fun mouseIsLittleEndianWithoutId() {
        val r = HidReport.Mouse(buttons = 1, dx = 300, dy = -2, wheel = -1, pan = 5).encode()

        assertEquals(1, r.id)
        assertContentEquals(byteArrayOf(1, 0x2C, 0x01, 0xFE.toByte(), 0xFF.toByte(), 0xFF.toByte(), 5), r.data)
    }

    @Test
    fun mouseClampsInsteadOfWrapping() {
        val d = HidReport.Mouse(0, 40000, 0, 200, -200).encode().data

        assertContentEquals(byteArrayOf(0, 0xFF.toByte(), 0x7F, 0, 0, 127, -127), d)
    }

    @Test
    fun mouseClampsNegativeMovementSymmetrically() {
        val d = HidReport.Mouse(0, -40000, -40000, 0, 0).encode().data

        assertContentEquals(byteArrayOf(0, 0x01, 0x80.toByte(), 0x01, 0x80.toByte(), 0, 0), d)
    }

    @Test
    fun mouseButtonsShareOneByte() {
        val buttons = MouseButton.LEFT.bit or MouseButton.RIGHT.bit or MouseButton.MIDDLE.bit

        assertEquals(7, HidReport.Mouse(buttons, 0, 0, 0, 0).encode().data[0])
    }

    @Test
    fun keyboardIsEightBytes() {
        val r = HidReport.Keyboard(Mods.SHIFT, Keys.A).encode()

        assertEquals(2, r.id)
        assertContentEquals(byteArrayOf(2, 0, 4, 0, 0, 0, 0, 0), r.data)
    }

    @Test
    fun keyboardCarriesSixKeys() {
        val usages = listOf(Keys.A, Keys.B, Keys.C, Keys.D, Keys.E, Keys.F)

        val d = HidReport.Keyboard(Mods.CTRL or Mods.GUI, usages).encode().data

        assertContentEquals(byteArrayOf(9, 0, 4, 5, 6, 7, 8, 9), d)
    }

    @Test
    fun usageZeroMeansNoKey() {
        assertEquals(HidReport.Keyboard(Mods.ALT, emptyList()), HidReport.Keyboard(Mods.ALT, 0))
    }

    @Test
    fun keyboardRejectsSevenKeys() {
        assertFailsWith<IllegalArgumentException> { HidReport.Keyboard(0, List(7) { Keys.A + it }) }
    }
}
