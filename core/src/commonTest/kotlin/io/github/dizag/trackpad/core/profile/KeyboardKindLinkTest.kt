package io.github.dizag.trackpad.core.profile

import io.github.dizag.trackpad.core.hid.FakeLink
import io.github.dizag.trackpad.core.hid.HidReport
import io.github.dizag.trackpad.core.hid.HostId
import io.github.dizag.trackpad.core.hid.Keys
import io.github.dizag.trackpad.core.hid.Mods
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse

class KeyboardKindLinkTest {
    private val computer = FakeLink()
    private var profile = ComputerProfile(HostId("01"), "Mac", HostOs.MAC, europeanKeyboard = true)
    private val link = KeyboardKindLink(computer) { profile }

    private fun afterSending(vararg keys: Int): List<Int> {
        link.send(HidReport.Keyboard(Mods.SHIFT, keys.toList()))
        val report = computer.attempted.last() as HidReport.Keyboard
        assertEquals(Mods.SHIFT, report.mods)
        return report.usages
    }

    @Test
    fun aMacThatSeesAEuropeanKeyboardGetsTheTwoKeysExchanged() {
        assertEquals(listOf(Keys.EUROPEAN), afterSending(Keys.GRAVE))
        assertEquals(listOf(Keys.GRAVE), afterSending(Keys.EUROPEAN))
        assertEquals(listOf(Keys.A, Keys.EUROPEAN), afterSending(Keys.A, Keys.GRAVE))
    }

    @Test
    fun anotherMacGetsTheKeysAsTheyAre() {
        profile = profile.copy(europeanKeyboard = false)
        assertEquals(listOf(Keys.GRAVE, Keys.EUROPEAN), afterSending(Keys.GRAVE, Keys.EUROPEAN))
    }

    @Test
    fun onlyAMacExchangesThem() {
        for (os in HostOs.entries - HostOs.MAC) {
            profile = profile.copy(os = os)
            assertEquals(listOf(Keys.GRAVE), afterSending(Keys.GRAVE))
        }
    }

    @Test
    fun theMouseAndTheAnswerPassUnchanged() {
        val mouse = HidReport.Mouse(1, 2, 3, 4, 5)
        computer.up = false
        assertFalse(link.send(mouse))
        assertEquals(listOf<HidReport>(mouse), computer.attempted)
    }
}
