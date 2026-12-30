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

class StrokesDownTest {
    private val link = FakeLink()
    private val sched = FakeScheduler()
    private val output = Output(link, sched)
    private val strokes = StrokesDown<String>(output)

    private fun sent(): List<Keyboard> {
        sched.advanceBy(100)
        return link.sent.map { it as Keyboard }
    }

    @Test
    fun aKeyIsDownUntilReleased() {
        assertTrue(strokes.press("a", KeyStroke(Keys.A)))
        assertEquals(listOf(Keyboard(0, Keys.A)), sent())
        strokes.release("a")
        assertEquals(listOf(Keyboard(0, Keys.A), Keyboard(0, 0)), sent())
    }

    @Test
    fun aSecondPressAndAStrayReleaseDoNothing() {
        strokes.release("a")
        strokes.press("a", KeyStroke(Keys.A))
        assertFalse(strokes.press("a", KeyStroke(Keys.B)))
        assertEquals(listOf(Keyboard(0, Keys.A)), sent())
    }

    @Test
    fun plainKeysOverlapInOrder() {
        strokes.press("a", KeyStroke(Keys.A))
        strokes.press("b", KeyStroke(Keys.B))
        strokes.release("a")
        strokes.release("b")
        assertEquals(
            listOf(Keyboard(0, Keys.A), Keyboard(0, listOf(Keys.A, Keys.B)), Keyboard(0, Keys.B), Keyboard(0, 0)),
            sent(),
        )
    }

    @Test
    fun theModifiersOfAKeyDoNotGetIntoTheNextOne() {
        strokes.press("a", KeyStroke(Keys.A, Mods.SHIFT))
        strokes.press("b", KeyStroke(Keys.B))
        strokes.release("a")
        assertEquals(
            listOf(Keyboard(Mods.SHIFT, Keys.A), Keyboard(0, 0), Keyboard(0, Keys.B)),
            sent(),
        )
    }

    @Test
    fun keysWithTheSameModifiersOverlap() {
        strokes.press("a", KeyStroke(Keys.A, Mods.SHIFT))
        strokes.press("b", KeyStroke(Keys.B, Mods.SHIFT))
        assertEquals(
            listOf(Keyboard(Mods.SHIFT, Keys.A), Keyboard(Mods.SHIFT, listOf(Keys.A, Keys.B))),
            sent(),
        )
    }

    @Test
    fun aRefusedKeyIsNotDown() {
        output.submit(listOf(KeyStep.Tap(KeyStroke(Keys.C))))
        assertFalse(strokes.press("a", KeyStroke(Keys.A)))
        sent()
        assertTrue(strokes.press("a", KeyStroke(Keys.A)))
    }

    @Test
    fun clearForgetsWithoutSending() {
        strokes.press("a", KeyStroke(Keys.A))
        strokes.clear()
        strokes.release("a")
        assertEquals(listOf(Keyboard(0, Keys.A)), sent())
    }

    @Test
    fun letGoReleasesEveryKey() {
        strokes.press("a", KeyStroke(Keys.A))
        strokes.press("b", KeyStroke(Keys.B))
        sent()
        strokes.letGo()
        assertEquals(Keyboard(0, 0), sent().last())
        val before = sent().size
        strokes.release("a")
        assertEquals(before, sent().size)
    }
}
