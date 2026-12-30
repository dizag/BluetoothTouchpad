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

class LettersKeysTest {
    private val link = FakeLink()
    private val sched = FakeScheduler()
    private val output = Output(link, sched)
    private var lit = 0
    private val mods = OneKeyMods(output) { lit = it }
    private val heard = mutableListOf<TextChange>()
    private val keys = LettersKeys(output, mods, heard::add)

    private fun sent(): List<Keyboard> {
        sched.advanceBy(200)
        return link.sent.map { it as Keyboard }
    }

    private fun tapMod(mod: Int) {
        mods.press(mod)
        mods.release(mod)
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
        assertEquals(Keyboard(Mods.GUI, Keys.Z), sent().last())
        keys.release(Keys.Z)
        assertEquals(Keyboard(0, 0), sent().last())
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
        assertEquals(Keyboard(Mods.SHIFT, Keys.B), sent().last())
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
    fun plainKeysOverlapAsTheyAreTouched() {
        keys.press(Keys.A)
        keys.press(Keys.B)
        keys.release(Keys.B)
        keys.release(Keys.A)
        assertEquals(
            listOf(Keyboard(0, Keys.A), Keyboard(0, listOf(Keys.A, Keys.B)), Keyboard(0, Keys.A), Keyboard(0, 0)),
            sent(),
        )
    }

    @Test
    fun afterAShiftTheFirstKeyMayBeLiftedLast() {
        tapMod(Mods.SHIFT)
        keys.press(Keys.A)
        keys.press(Keys.B)
        keys.release(Keys.B)
        keys.release(Keys.A)
        assertEquals(
            listOf(Keyboard(Mods.SHIFT, Keys.A), Keyboard(0, 0), Keyboard(0, Keys.B), Keyboard(0, 0)),
            sent(),
        )
    }

    @Test
    fun aPlainKeyThatIsHeldStaysDownUnderAShiftedOne() {
        keys.press(Keys.A)
        tapMod(Mods.SHIFT)
        keys.press(Keys.B)
        keys.release(Keys.B)
        keys.release(Keys.A)
        assertEquals(
            listOf(
                Keyboard(0, Keys.A),
                Keyboard(Mods.SHIFT, listOf(Keys.A, Keys.B)),
                Keyboard(0, Keys.A),
                Keyboard(0, 0),
            ),
            sent(),
        )
    }

    @Test
    fun aHeldModifierLiftedBeforeItsKeyGoesUpWithTheKey() {
        mods.press(Mods.SHIFT)
        keys.press(Keys.A)
        mods.release(Mods.SHIFT)
        assertEquals(0, lit)
        keys.release(Keys.A)
        assertEquals(listOf(Keyboard(Mods.SHIFT, Keys.A), Keyboard(0, 0)), sent())
    }

    @Test
    fun keysOverlapUnderAHeldModifier() {
        mods.press(Mods.SHIFT)
        keys.press(Keys.A)
        keys.press(Keys.B)
        keys.release(Keys.A)
        keys.release(Keys.B)
        mods.release(Mods.SHIFT)
        assertEquals(
            listOf(
                Keyboard(Mods.SHIFT, Keys.A),
                Keyboard(Mods.SHIFT, listOf(Keys.A, Keys.B)),
                Keyboard(Mods.SHIFT, Keys.B),
                Keyboard(Mods.SHIFT, 0),
                Keyboard(0, 0),
            ),
            sent(),
        )
    }

    @Test
    fun aRefusedKeyDoesNotSendAHeldModifier() {
        repeat(6) { keys.press(Keys.A + it) }
        val before = sent().size
        mods.press(Mods.ALT)
        assertFalse(keys.press(Keys.Z))
        mods.release(Mods.ALT)
        assertEquals(before, sent().size)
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
        mods.release(Mods.GUI)
        assertEquals(after, sent())
    }

    @Test
    fun aHeldModifierGoesWithEveryKey() {
        mods.press(Mods.GUI)
        tap(Keys.TAB)
        tap(Keys.TAB)
        assertEquals(Keyboard(Mods.GUI, 0), sent().last())
        mods.release(Mods.GUI)
        assertEquals(
            listOf(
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
        repeat(6) { keys.press(Keys.A + it) }
        tapMod(Mods.SHIFT)
        heard.clear()
        assertFalse(keys.press(Keys.Z))
        assertEquals(Mods.SHIFT, lit)
        assertEquals(emptyList(), heard)
    }

    @Test
    fun whileATextIsTypedAKeyIsNotTaken() {
        output.submit(listOf(KeyStep.Tap(KeyStroke(Keys.C))))
        assertFalse(keys.press(Keys.A))
        assertEquals(emptyList(), heard)
    }

    @Test
    fun lettingGoReleasesTheKeysDownOnce() {
        keys.press(Keys.A)
        keys.letGo()
        val released = listOf(Keyboard(0, Keys.A), Keyboard(0, 0))
        assertEquals(released, sent())
        keys.release(Keys.A)
        assertEquals(released, sent())
    }

    @Test
    fun clearForgetsTheKeysDown() {
        keys.press(Keys.A)
        keys.clear()
        keys.release(Keys.A)
        assertEquals(listOf(Keyboard(0, Keys.A)), sent())
    }
}
