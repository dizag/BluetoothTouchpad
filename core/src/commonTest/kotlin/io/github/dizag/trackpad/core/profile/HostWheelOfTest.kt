package io.github.dizag.trackpad.core.profile

import io.github.dizag.trackpad.core.hid.HostId
import io.github.dizag.trackpad.core.motion.HostWheel
import kotlin.test.Test
import kotlin.test.assertEquals

class HostWheelOfTest {
    private fun wheel(os: HostOs, finer: Boolean) =
        ComputerProfile(HostId("01"), "PC", os, finerWheel = finer).hostWheel

    @Test
    fun onlyAMacHasTwoKindsOfWheel() {
        assertEquals(HostWheel.MAC, wheel(HostOs.MAC, finer = false))
        assertEquals(HostWheel.FINER_MAC, wheel(HostOs.MAC, finer = true))
        for (os in HostOs.entries - HostOs.MAC) {
            assertEquals(HostWheel.EVEN, wheel(os, finer = false))
            assertEquals(HostWheel.EVEN, wheel(os, finer = true))
        }
    }
}
