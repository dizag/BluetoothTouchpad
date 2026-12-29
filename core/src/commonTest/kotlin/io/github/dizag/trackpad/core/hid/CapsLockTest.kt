package io.github.dizag.trackpad.core.hid

import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class CapsLockTest {
    private val caps = CapsLock()

    @Test
    fun rememberedUntilTheLinkIsLost() {
        assertFalse(caps.isOn)
        caps.onState(LinkState.Connected(HostId("01"), "PC"))
        caps.onCapsLock(true)
        assertTrue(caps.isOn)
        caps.onState(LinkState.Connected(HostId("01"), "PC"))
        assertTrue(caps.isOn)
        caps.onState(LinkState.Waiting)
        assertFalse(caps.isOn)
    }
}
