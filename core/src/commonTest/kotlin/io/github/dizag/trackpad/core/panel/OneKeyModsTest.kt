package io.github.dizag.trackpad.core.panel

import io.github.dizag.trackpad.core.FakeScheduler
import io.github.dizag.trackpad.core.hid.FakeLink
import io.github.dizag.trackpad.core.hid.HidReport.Keyboard
import io.github.dizag.trackpad.core.hid.KeyStroke
import io.github.dizag.trackpad.core.hid.Keys
import io.github.dizag.trackpad.core.hid.Mods
import io.github.dizag.trackpad.core.output.KeyStep
import io.github.dizag.trackpad.core.output.Output
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class OneKeyModsTest {
    private val link = FakeLink()
    private val sched = FakeScheduler()
    private val output = Output(link, sched)
    private val changes = mutableListOf<Int>()
    private val mods = OneKeyMods(output, changes::add)

    private fun last(): Keyboard {
        sched.advanceBy(100)
        return link.sent.last() as Keyboard
    }

    private fun tap(mod: Int) {
        mods.press(mod)
        mods.release(mod)
    }

    @Test
    fun aTapTurnsItOnHoweverLongItWas() {
        mods.press(Mods.SHIFT)
        sched.advanceBy(5_000)
        mods.release(Mods.SHIFT)
        assertEquals(listOf(Mods.SHIFT), changes)
        assertEquals(Mods.SHIFT, mods.waiting)
        assertEquals(Keyboard(Mods.SHIFT, 0), last())
    }

    @Test
    fun aKeyTurnsOffEveryOneThatWaits() {
        tap(Mods.GUI)
        tap(Mods.SHIFT)
        assertEquals(Mods.GUI or Mods.SHIFT, mods.waiting)
        mods.keyUsed()
        assertEquals(listOf(Mods.GUI, Mods.GUI or Mods.SHIFT, 0), changes)
        assertEquals(0, mods.lit)
        assertEquals(Keyboard(0, 0), last())
    }

    @Test
    fun aSecondTapTurnsItOff() {
        tap(Mods.ALT)
        assertTrue(mods.press(Mods.ALT))
        mods.release(Mods.ALT)
        assertEquals(listOf(Mods.ALT, 0), changes)
        assertEquals(Keyboard(0, 0), last())
    }

    @Test
    fun underAFingerItStaysOnForAnyNumberOfKeys() {
        mods.press(Mods.CTRL)
        assertEquals(0, mods.waiting)
        mods.keyUsed()
        mods.keyUsed()
        assertEquals(Mods.CTRL, mods.lit)
        assertEquals(Keyboard(Mods.CTRL, 0), last())
        mods.release(Mods.CTRL)
        assertEquals(listOf(Mods.CTRL, 0), changes)
        assertEquals(Keyboard(0, 0), last())
    }

    @Test
    fun oneHeldAndOneWaitingAreApart() {
        tap(Mods.GUI)
        mods.press(Mods.SHIFT)
        mods.keyUsed()
        assertEquals(Mods.SHIFT, mods.lit)
        mods.release(Mods.SHIFT)
        assertEquals(0, mods.lit)
    }

    @Test
    fun aSecondFingerAndAStrayReleaseDoNothing() {
        mods.release(Mods.SHIFT)
        mods.press(Mods.SHIFT)
        assertFalse(mods.press(Mods.SHIFT))
        assertEquals(listOf(Mods.SHIFT), changes)
    }

    @Test
    fun whileATextIsTypedItDoesNotLight() {
        output.submit(listOf(KeyStep.Tap(KeyStroke(Keys.A))))
        assertFalse(mods.press(Mods.SHIFT))
        mods.release(Mods.SHIFT)
        assertEquals(emptyList(), changes)
        assertEquals(0, mods.lit)
    }

    @Test
    fun clearLetsGoAlsoUnderAFinger() {
        tap(Mods.GUI)
        mods.press(Mods.SHIFT)
        mods.clear()
        assertEquals(0, changes.last())
        assertEquals(Keyboard(0, 0), last())
        mods.release(Mods.SHIFT)
        mods.clear()
        assertEquals(3, changes.size)
    }
}
