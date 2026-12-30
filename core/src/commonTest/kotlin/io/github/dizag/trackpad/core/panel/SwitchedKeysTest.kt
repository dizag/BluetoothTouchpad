package io.github.dizag.trackpad.core.panel

import io.github.dizag.trackpad.core.FakeScheduler
import io.github.dizag.trackpad.core.hid.FakeLink
import io.github.dizag.trackpad.core.hid.HidReport.Keyboard
import io.github.dizag.trackpad.core.hid.HostId
import io.github.dizag.trackpad.core.hid.Keys
import io.github.dizag.trackpad.core.hid.Mods
import io.github.dizag.trackpad.core.output.Output
import io.github.dizag.trackpad.core.profile.ComputerProfile
import io.github.dizag.trackpad.core.profile.HostOs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class SwitchedKeysTest {
    private val link = FakeLink()
    private val sched = FakeScheduler()
    private val output = Output(link, sched)
    private var lit = emptySet<PanelMod>()
    private val keys = SwitchedKeys(
        PanelKeys(output, sched, { ComputerProfile(HostId("01"), "PC", HostOs.WINDOWS) }, onText = {}),
        StickyMods(output, { Mods.CTRL }) { lit = it },
    )

    /** What is sent in [ms], without the reports that only let go or change a modifier. */
    private fun keysSentIn(ms: Long): List<Keyboard> {
        link.sent.clear()
        sched.advanceBy(ms)
        return link.sent.map { it as Keyboard }.filter { it.usages.isNotEmpty() }
    }

    /** With Shift, Windows and Linux would cut the selected text and lose what was copied. */
    @Test
    fun aSwitchTurnedOnWhileDeleteIsHeldEndsItsRepeating() {
        for ((mod, bit) in listOf(PanelMod.SHIFT to Mods.SHIFT, PanelMod.WORD to Mods.CTRL)) {
            keys.press(PanelKey.DELETE)
            assertEquals(setOf(Keyboard(0, Keys.DELETE)), keysSentIn(1_000).toSet())
            assertTrue(keys.toggle(mod))
            assertEquals(emptyList(), keysSentIn(1_000), "$mod")
            assertEquals(setOf(mod), lit)
            keys.release(PanelKey.DELETE)
            keys.press(PanelKey.LEFT)
            assertEquals(listOf(Keyboard(bit, Keys.LEFT_ARROW)), keysSentIn(100))
            keys.release(PanelKey.LEFT)
            keys.toggle(mod)
        }
    }

    @Test
    fun deleteTurnsTheSwitchesOffAndRepeatsWithoutThem() {
        keys.toggle(PanelMod.SHIFT)
        keys.toggle(PanelMod.WORD)
        assertTrue(keys.press(PanelKey.DELETE))
        assertEquals(emptySet(), lit)
        val sent = keysSentIn(1_000)
        assertTrue(sent.size > 10, "$sent")
        assertEquals(setOf(Keyboard(0, Keys.DELETE)), sent.toSet())
    }

    @Test
    fun aHeldArrowGoesOnWithTheSwitch() {
        keys.press(PanelKey.LEFT)
        keysSentIn(1_000)
        keys.toggle(PanelMod.SHIFT)
        assertEquals(setOf(Keyboard(Mods.SHIFT, Keys.LEFT_ARROW)), keysSentIn(1_000).toSet())
        keys.toggle(PanelMod.SHIFT)
        assertEquals(setOf(Keyboard(0, Keys.LEFT_ARROW)), keysSentIn(1_000).toSet())
    }

    @Test
    fun anArrowTouchedAfterDeleteGoesOnWithTheSwitch() {
        keys.press(PanelKey.DELETE)
        keys.press(PanelKey.LEFT)
        keysSentIn(1_000)
        keys.toggle(PanelMod.SHIFT)
        assertEquals(setOf(Keyboard(Mods.SHIFT, Keys.LEFT_ARROW)), keysSentIn(1_000).toSet())
    }

    @Test
    fun clearAndLetGoEndBoth() {
        for (end in listOf(keys::clear, keys::letGo)) {
            keys.press(PanelKey.LEFT)
            keys.toggle(PanelMod.SHIFT)
            end()
            assertEquals(emptySet(), lit)
            // What was sent before is still on its way.
            sched.advanceBy(100)
            assertEquals(emptyList(), keysSentIn(1_000))
            output.releaseAll()
        }
    }
}
