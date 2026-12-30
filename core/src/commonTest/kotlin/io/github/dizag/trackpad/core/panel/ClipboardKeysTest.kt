package io.github.dizag.trackpad.core.panel

import io.github.dizag.trackpad.core.FakeScheduler
import io.github.dizag.trackpad.core.hid.FakeLink
import io.github.dizag.trackpad.core.hid.HidReport.Keyboard
import io.github.dizag.trackpad.core.hid.HostId
import io.github.dizag.trackpad.core.hid.Keys
import io.github.dizag.trackpad.core.hid.Mods
import io.github.dizag.trackpad.core.output.KeyStep
import io.github.dizag.trackpad.core.output.Output
import io.github.dizag.trackpad.core.profile.ComputerProfile
import io.github.dizag.trackpad.core.profile.HostOs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class ClipboardKeysTest {
    private val link = FakeLink()
    private val sched = FakeScheduler()
    private val output = Output(link, sched)
    private var os = HostOs.MAC
    private var lit = emptySet<PanelMod>()
    private var caretMoves = 0

    /** The word button sends what no system uses for copying, as a user may choose. */
    private val mods = StickyMods(output, { Mods.ALT }) { lit = it }
    private val keys = PanelKeys(output, { ComputerProfile(HostId("01"), "PC", os) }, onCaretMoved = {}, onTyped = {})
    private val hold = PanelHold {
        keys.letGo()
        mods.letGo()
    }
    private val clipboard = ClipboardKeys(output, hold, { os }, onCaretMoved = { caretMoves++ })

    private fun sentBy(c: ClipboardCommand): List<Keyboard> {
        link.sent.clear()
        assertTrue(clipboard.press(c))
        // Long enough for a computer to repeat a key that is still down.
        sched.advanceBy(5000)
        return link.sent.map { it as Keyboard }
    }

    @Test
    fun eachSystemGetsItsOwnShortcutOnceAndLetGo() {
        for (system in HostOs.entries) {
            os = system
            val mod = if (system == HostOs.MAC) Mods.GUI else Mods.CTRL
            assertEquals(listOf(Keyboard(mod, Keys.C), Keyboard(0, 0)), sentBy(ClipboardCommand.COPY), "$system")
            assertEquals(listOf(Keyboard(mod, Keys.V), Keyboard(0, 0)), sentBy(ClipboardCommand.PASTE), "$system")
        }
    }

    @Test
    fun modifiersThatAreOnAreLetGoBeforeTheShortcut() {
        for ((command, key) in listOf(ClipboardCommand.COPY to Keys.C, ClipboardCommand.PASTE to Keys.V)) {
            mods.toggle(PanelMod.SHIFT)
            mods.toggle(PanelMod.WORD)
            sched.advanceBy(100)
            assertEquals(
                // Each modifier goes up in a report of its own.
                listOf(Keyboard(Mods.ALT, 0), Keyboard(0, 0), Keyboard(Mods.GUI, key), Keyboard(0, 0)),
                sentBy(command),
                "$command",
            )
            assertEquals(emptySet(), lit)
        }
    }

    @Test
    fun anArrowUnderAnotherFingerGoesUpFirstThenShiftThenTheShortcut() {
        mods.toggle(PanelMod.SHIFT)
        keys.press(PanelKey.LEFT)
        sched.advanceBy(100)
        assertEquals(
            listOf(Keyboard(Mods.SHIFT, 0), Keyboard(0, 0), Keyboard(Mods.GUI, Keys.C), Keyboard(0, 0)),
            sentBy(ClipboardCommand.COPY),
        )
        link.sent.clear()
        keys.release(PanelKey.LEFT)
        sched.advanceBy(100)
        assertTrue(link.sent.isEmpty())
    }

    @Test
    fun onlyPastingMovesTheCaret() {
        clipboard.press(ClipboardCommand.COPY)
        assertEquals(0, caretMoves)
        clipboard.press(ClipboardCommand.PASTE)
        assertEquals(1, caretMoves)
    }

    @Test
    fun aPressWhileATextIsTypedIsRefused() {
        output.submit(listOf(KeyStep.Pause(50)))
        link.sent.clear()
        ClipboardCommand.entries.forEach { assertFalse(clipboard.press(it)) }
        sched.advanceBy(1000)
        assertTrue(link.sent.none { it is Keyboard && it.usages.isNotEmpty() })
        assertEquals(0, caretMoves)
    }
}
