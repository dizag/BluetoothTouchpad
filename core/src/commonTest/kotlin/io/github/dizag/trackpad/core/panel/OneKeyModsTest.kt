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

    private fun sent(): List<Keyboard> {
        sched.advanceBy(100)
        return link.sent.map { it as Keyboard }
    }

    private fun tap(mod: Int) {
        mods.press(mod)
        mods.release(mod)
    }

    @Test
    fun aTapTurnsItOnHoweverLongItWas() {
        assertTrue(mods.press(Mods.SHIFT))
        sched.advanceBy(5_000)
        mods.release(Mods.SHIFT)
        assertEquals(listOf(Mods.SHIFT), changes)
        assertEquals(Mods.SHIFT, mods.lit)
    }

    @Test
    fun withoutAKeyNothingGoesToTheComputer() {
        tap(Mods.ALT)
        tap(Mods.ALT)
        tap(Mods.GUI)
        mods.press(Mods.CTRL)
        mods.clear()
        assertEquals(emptyList(), sent())
    }

    @Test
    fun aKeyTurnsOffEveryOneThatWaits() {
        tap(Mods.GUI)
        tap(Mods.SHIFT)
        assertEquals(Mods.GUI or Mods.SHIFT, mods.lit)
        assertEquals(Mods.GUI or Mods.SHIFT, mods.forKey())
        assertEquals(listOf(Mods.GUI, Mods.GUI or Mods.SHIFT, 0), changes)
        assertEquals(0, mods.lit)
        assertEquals(emptyList(), sent())
    }

    @Test
    fun aSecondTapTurnsItOffWhenTheFingerIsLifted() {
        tap(Mods.ALT)
        assertTrue(mods.press(Mods.ALT))
        assertEquals(Mods.ALT, mods.lit)
        mods.release(Mods.ALT)
        assertEquals(listOf(Mods.ALT, 0), changes)
    }

    @Test
    fun underAFingerItIsDownFromTheFirstKeyUntilTheFingerIsLifted() {
        mods.press(Mods.CTRL)
        assertEquals(emptyList(), sent())
        mods.forKey()
        mods.forKey()
        assertEquals(Mods.CTRL, mods.lit)
        assertEquals(listOf(Keyboard(Mods.CTRL, 0)), sent())
        mods.release(Mods.CTRL)
        assertEquals(listOf(Mods.CTRL, 0), changes)
        assertEquals(listOf(Keyboard(Mods.CTRL, 0), Keyboard(0, 0)), sent())
    }

    @Test
    fun oneHeldAndOneWaitingAreApart() {
        tap(Mods.GUI)
        mods.press(Mods.SHIFT)
        assertEquals(Mods.GUI or Mods.SHIFT, mods.forKey())
        assertEquals(Mods.SHIFT, mods.lit)
        mods.release(Mods.SHIFT)
        assertEquals(0, mods.lit)
    }

    @Test
    fun aCancelledTouchTurnsItOff() {
        mods.press(Mods.GUI)
        mods.cancel(Mods.GUI)
        assertEquals(listOf(Mods.GUI, 0), changes)
        mods.press(Mods.GUI)
        mods.forKey()
        mods.cancel(Mods.GUI)
        assertEquals(0, mods.lit)
        assertEquals(listOf(Keyboard(Mods.GUI, 0), Keyboard(0, 0)), sent())
    }

    @Test
    fun aCancelWithoutATouchDoesNothing() {
        mods.cancel(Mods.GUI)
        tap(Mods.GUI)
        mods.cancel(Mods.GUI)
        assertEquals(listOf(Mods.GUI), changes)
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
    fun clearForgetsWithoutSending() {
        mods.press(Mods.GUI)
        mods.forKey()
        mods.clear()
        assertEquals(listOf(Mods.GUI, 0), changes)
        mods.release(Mods.GUI)
        assertEquals(listOf(Keyboard(Mods.GUI, 0)), sent())
    }

    @Test
    fun letGoReleasesWhatIsDownAndTurnsOffTheRest() {
        tap(Mods.ALT)
        mods.press(Mods.GUI)
        mods.forKey()
        tap(Mods.SHIFT)
        mods.letGo()
        assertEquals(0, changes.last())
        assertEquals(0, mods.lit)
        assertEquals(listOf(Keyboard(Mods.GUI, 0), Keyboard(0, 0)), sent())
        val before = changes.size
        mods.letGo()
        assertEquals(before, changes.size)
    }

    @Test
    fun clearTurnsOffAlsoUnderAFinger() {
        tap(Mods.GUI)
        mods.press(Mods.SHIFT)
        mods.clear()
        assertEquals(0, changes.last())
        mods.release(Mods.SHIFT)
        mods.clear()
        assertEquals(3, changes.size)
    }
}
