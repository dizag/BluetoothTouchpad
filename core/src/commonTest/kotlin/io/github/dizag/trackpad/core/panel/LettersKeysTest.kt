package io.github.dizag.trackpad.core.panel

import io.github.dizag.trackpad.core.FakeScheduler
import io.github.dizag.trackpad.core.hid.FakeLink
import io.github.dizag.trackpad.core.hid.HidReport.Keyboard
import io.github.dizag.trackpad.core.hid.KeyStroke
import io.github.dizag.trackpad.core.hid.Keys
import io.github.dizag.trackpad.core.hid.Mods
import io.github.dizag.trackpad.core.output.KeyStep
import io.github.dizag.trackpad.core.output.Output
import io.github.dizag.trackpad.core.panel.TextChange.CARET_MOVED
import io.github.dizag.trackpad.core.panel.TextChange.TYPED
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class LettersKeysTest {
    private val link = FakeLink()
    private val sched = FakeScheduler()
    private val output = Output(link, sched)
    private var lit = 0
    private val mods = OneKeyMods(output) { lit = it }
    private val heard = mutableListOf<TextChange>()
    private val keys = LettersKeys(output, sched, mods, heard::add)

    private fun sent(): List<Keyboard> {
        sched.advanceBy(200)
        return link.sent.map { it as Keyboard }
    }

    private fun tapMod(mod: Int) {
        mods.press(mod)
        keys.releaseMod(mod)
    }

    private fun tap(usage: Int) {
        keys.press(usage)
        keys.release(usage)
    }

    @Test
    fun aWaitingModifierGoesWithOneKeyOnly() {
        tapMod(Mods.SHIFT)
        tap(Keys.A)
        assertEquals(0, lit)
        tap(Keys.B)
        assertEquals(
            listOf(
                Keyboard(Mods.SHIFT, Keys.A),
                Keyboard(0, 0),
                Keyboard(0, Keys.B),
                Keyboard(0, 0),
            ),
            sent(),
        )
    }

    @Test
    fun aKeyThatRepeatsKeepsItsModifier() {
        tapMod(Mods.GUI)
        keys.press(Keys.Z)
        assertEquals(0, lit)
        sched.advanceBy(1_000)
        keys.release(Keys.Z)
        val sent = sent()
        assertTrue(sent.size > 4, "$sent")
        assertEquals(setOf(Keyboard(Mods.GUI, Keys.Z), Keyboard(0, 0)), sent.toSet())
        assertEquals(Keyboard(0, 0), sent.last())
    }

    @Test
    fun fastTypingAfterAShiftMakesOneCapital() {
        tapMod(Mods.SHIFT)
        keys.press(Keys.A)
        keys.press(Keys.B)
        keys.release(Keys.A)
        keys.release(Keys.B)
        assertEquals(
            listOf(
                Keyboard(Mods.SHIFT, Keys.A),
                Keyboard(0, 0),
                Keyboard(0, Keys.B),
                Keyboard(0, 0),
            ),
            sent(),
        )
    }

    @Test
    fun aShiftTappedBeforeTheKeyIsLiftedIsForTheNext() {
        tapMod(Mods.SHIFT)
        keys.press(Keys.A)
        tapMod(Mods.SHIFT)
        keys.release(Keys.A)
        keys.press(Keys.B)
        assertEquals(listOf(Keyboard(Mods.SHIFT, Keys.B), Keyboard(0, 0)), sent().takeLast(2))
        assertEquals(0, lit)
    }

    @Test
    fun severalModifiersCombine() {
        tapMod(Mods.GUI)
        tapMod(Mods.SHIFT)
        tap(Keys.D4)
        assertEquals(listOf(Keyboard(Mods.GUI or Mods.SHIFT, Keys.D4), Keyboard(0, 0)), sent())
        assertEquals(0, lit)
    }

    @Test
    fun keysThatOverlapGoInTheOrderOfTheirTouch() {
        keys.press(Keys.A)
        keys.press(Keys.B)
        keys.release(Keys.B)
        keys.release(Keys.A)
        assertEquals(
            listOf(Keyboard(0, Keys.A), Keyboard(0, 0), Keyboard(0, Keys.B), Keyboard(0, 0)),
            sent(),
        )
    }

    @Test
    fun aHeldModifierMayBeLiftedBeforeItsKey() {
        mods.press(Mods.SHIFT)
        keys.press(Keys.A)
        keys.releaseMod(Mods.SHIFT)
        assertEquals(0, lit)
        keys.release(Keys.A)
        assertEquals(
            listOf(
                Keyboard(Mods.SHIFT, 0),
                Keyboard(Mods.SHIFT, Keys.A),
                Keyboard(Mods.SHIFT, 0),
                Keyboard(0, 0),
            ),
            sent(),
        )
    }

    /** Without its modifier the key would mean something else, and with it nobody holds it any more. */
    @Test
    fun aKeyEndsRepeatingWhenAModifierUnderAFingerLeavesIt() {
        for (leave in listOf(keys::releaseMod, keys::cancelMod)) {
            mods.press(Mods.SHIFT)
            keys.press(Keys.A)
            sched.advanceBy(1_000)
            leave(Mods.SHIFT)
            val before = sent()
            assertEquals(Keyboard(0, 0), before.last())
            sched.advanceBy(2_000)
            assertEquals(before, sent())
            keys.release(Keys.A)
        }
    }

    @Test
    fun aKeyGoesOnWhenAModifierItWentWithoutIsTapped() {
        keys.press(Keys.A)
        sched.advanceBy(1_000)
        tapMod(Mods.SHIFT)
        link.sent.clear()
        sched.advanceBy(1_000)
        assertEquals(setOf(Keyboard(0, Keys.A), Keyboard(0, 0)), sent().toSet())
        assertEquals(Mods.SHIFT, lit)
    }

    @Test
    fun keysOverlapUnderAHeldModifier() {
        mods.press(Mods.SHIFT)
        keys.press(Keys.A)
        keys.press(Keys.B)
        keys.release(Keys.A)
        keys.release(Keys.B)
        keys.releaseMod(Mods.SHIFT)
        assertEquals(
            listOf(
                Keyboard(Mods.SHIFT, 0),
                Keyboard(Mods.SHIFT, Keys.A),
                Keyboard(Mods.SHIFT, 0),
                Keyboard(Mods.SHIFT, Keys.B),
                Keyboard(Mods.SHIFT, 0),
                Keyboard(0, 0),
            ),
            sent(),
        )
    }

    /** Alt by itself opens a menu on the computer. */
    @Test
    fun aRefusedKeyDoesNotSendAHeldModifier() {
        keys.press(Keys.A)
        val before = sent().size
        mods.press(Mods.ALT)
        assertFalse(keys.press(Keys.A))
        assertEquals(before, sent().size)
        output.submit(listOf(KeyStep.Pause(50)))
        assertFalse(keys.press(Keys.Z))
        keys.releaseMod(Mods.ALT)
        assertTrue(sent().none { it.mods != 0 })
    }

    @Test
    fun afterTheOutputLetsGoNothingIsLeftToSend() {
        tapMod(Mods.SHIFT)
        keys.press(Keys.A)
        mods.press(Mods.GUI)
        keys.press(Keys.B)
        sent()
        output.letGo()
        keys.clear()
        mods.clear()
        val after = sent()
        assertEquals(Keyboard(0, 0), after.last())
        assertEquals(0, lit)
        keys.release(Keys.A)
        keys.release(Keys.B)
        keys.releaseMod(Mods.GUI)
        assertEquals(after, sent())
    }

    @Test
    fun aHeldModifierGoesWithEveryKey() {
        mods.press(Mods.GUI)
        tap(Keys.TAB)
        tap(Keys.TAB)
        assertEquals(Keyboard(Mods.GUI, 0), sent().last())
        keys.releaseMod(Mods.GUI)
        assertEquals(
            listOf(
                Keyboard(Mods.GUI, 0),
                Keyboard(Mods.GUI, Keys.TAB),
                Keyboard(Mods.GUI, 0),
                Keyboard(Mods.GUI, Keys.TAB),
                Keyboard(Mods.GUI, 0),
                Keyboard(0, 0),
            ),
            sent(),
        )
    }

    @Test
    fun aPressSaysWhatItDoesToTheTextWithItsModifiers() {
        tap(Keys.V)
        tapMod(Mods.SHIFT)
        tap(Keys.V)
        tapMod(Mods.CTRL)
        tap(Keys.V)
        mods.press(Mods.CTRL)
        tap(Keys.V)
        assertEquals(listOf(TYPED, TYPED, CARET_MOVED, CARET_MOVED), heard)
    }

    @Test
    fun aRefusedKeyLeavesEverythingAsItWas() {
        tapMod(Mods.SHIFT)
        output.submit(listOf(KeyStep.Pause(50)))
        assertFalse(keys.press(Keys.Z))
        assertEquals(Mods.SHIFT, lit)
        assertEquals(emptyList(), heard)
    }

    @Test
    fun lettingGoAndClearingEndTheRepeating() {
        for (end in listOf(keys::letGo, keys::clear)) {
            keys.press(Keys.A)
            end()
            val before = sent()
            sched.advanceBy(2_000)
            keys.release(Keys.A)
            assertEquals(before, sent())
        }
    }
}
