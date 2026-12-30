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

class TouchedKeysTest {
    private val link = FakeLink()
    private val sched = FakeScheduler()
    private val output = Output(link, sched)
    private val keys = TouchedKeys<String>(output, sched)
    private val a = KeyStroke(Keys.A)
    private val b = KeyStroke(Keys.B)

    private fun taps(stroke: KeyStroke, times: Int): List<Keyboard> =
        List(times) { listOf(Keyboard(stroke.mods, stroke.usage), Keyboard(0, 0)) }.flatten()

    private fun sentIn(ms: Long): List<Keyboard> {
        link.sent.clear()
        sched.advanceBy(ms)
        return link.sent.map { it as Keyboard }
    }

    @Test
    fun aTouchIsOneTapHoweverLateTheFingerIsLifted() {
        assertTrue(keys.press("a", a))
        assertEquals(taps(a, 1), sentIn(499))
        keys.release("a")
        assertEquals(emptyList(), sentIn(2_000))
    }

    @Test
    fun aFingerThatStaysRepeatsTheKeyUntilItIsLifted() {
        keys.press("a", a)
        assertEquals(taps(a, 1), sentIn(499))
        // At 500 ms, and then every 30 ms.
        assertEquals(taps(a, 7), sentIn(202))
        keys.release("a")
        assertEquals(emptyList(), sentIn(2_000))
    }

    /** A thumb often rests on a letter for that long, and a letter too many is worse than a late one. */
    @Test
    fun onlyTheKeysThatMoveOrDeleteRepeatSooner() {
        val soon = listOf(
            Keys.UP_ARROW, Keys.DOWN_ARROW, Keys.LEFT_ARROW, Keys.RIGHT_ARROW, Keys.BACKSPACE, Keys.DELETE,
        )
        for (usage in soon + listOf(Keys.A, Keys.D0, Keys.SPACE, Keys.ENTER)) {
            val stroke = KeyStroke(usage)
            keys.press("k", stroke)
            assertEquals(taps(stroke, 1), sentIn(299), "$usage")
            assertEquals(taps(stroke, if (usage in soon) 1 else 0), sentIn(20), "$usage")
            keys.release("k")
            sentIn(100)
        }
    }

    /** Each time it is sent turns it over, so repeating would leave it on or off by chance. */
    @Test
    fun aHeldCapsLockIsSentOnce() {
        val capsLock = KeyStroke(Keys.CAPS_LOCK)
        keys.press("caps", capsLock)
        assertEquals(taps(capsLock, 1), sentIn(5_000))
        keys.release("caps")
        keys.press("caps", capsLock)
        assertEquals(taps(capsLock, 1), sentIn(5_000))
    }

    @Test
    fun aCapsLockEndsTheRepeatingOfTheKeyBeforeIt() {
        keys.press("a", a)
        sentIn(1_000)
        keys.press("caps", KeyStroke(Keys.CAPS_LOCK))
        assertEquals(taps(KeyStroke(Keys.CAPS_LOCK), 1), sentIn(2_000))
    }

    @Test
    fun onlyTheLatestKeyRepeats() {
        keys.press("a", a)
        sentIn(1_000)
        keys.press("b", b)
        assertEquals(taps(b, 1), sentIn(499))
        keys.release("a")
        assertEquals(taps(b, 1), sentIn(20))
        keys.release("b")
        assertEquals(emptyList(), sentIn(2_000))
    }

    @Test
    fun aRepeatKeepsTheModifiersOfItsStroke() {
        val shifted = KeyStroke(Keys.A, Mods.SHIFT)
        keys.press("a", shifted)
        assertEquals(taps(shifted, 2), sentIn(520))
    }

    @Test
    fun aSecondPressAndAStrayReleaseDoNothing() {
        keys.release("a")
        keys.press("a", a)
        assertFalse(keys.takes("a"))
        assertFalse(keys.press("a", b))
        assertEquals(taps(a, 1), sentIn(100))
    }

    @Test
    fun aRefusedKeyIsNotDownAndDoesNotRepeat() {
        output.submit(listOf(KeyStep.Pause(50)))
        assertFalse(keys.takes("a"))
        assertFalse(keys.press("a", a))
        assertTrue(sentIn(2_000).none { it.usages.isNotEmpty() })
        assertTrue(keys.takes("a"))
        assertTrue(keys.press("a", a))
    }

    @Test
    fun aTextThatStartsEndsTheRepeating() {
        keys.press("a", a)
        sentIn(480)
        output.submit(listOf(KeyStep.Pause(50)))
        assertTrue(sentIn(2_000).none { it.usages.isNotEmpty() })
    }

    @Test
    fun clearAndLetGoEndTheRepeating() {
        for (end in listOf(keys::clear, keys::letGo)) {
            keys.press("a", a)
            sentIn(600)
            end()
            assertEquals(emptyList(), sentIn(2_000))
            assertTrue(keys.takes("a"))
        }
    }
}
