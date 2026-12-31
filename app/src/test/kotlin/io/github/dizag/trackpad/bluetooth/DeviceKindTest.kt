package io.github.dizag.trackpad.bluetooth

import kotlin.test.Test
import kotlin.test.assertEquals

class DeviceKindTest {
    @Test
    fun `every sort of computer is a computer`() {
        listOf(0x0100, 0x0104, 0x010C).forEach { assertEquals(DeviceKind.COMPUTER, deviceKind(it)) }
    }

    @Test
    fun `a screen with or without a loudspeaker is a television`() {
        listOf(0x043C, 0x0438).forEach { assertEquals(DeviceKind.TELEVISION, deviceKind(it)) }
    }

    @Test
    fun `headphones, a loudspeaker and a phone are something else`() {
        listOf(0x0404, 0x0414, 0x020C).forEach { assertEquals(DeviceKind.OTHER, deviceKind(it)) }
    }

    @Test
    fun `a device that gives no class is something else`() {
        assertEquals(DeviceKind.OTHER, deviceKind(null))
    }
}
