package io.github.dizag.trackpad.core.output

import io.github.dizag.trackpad.core.FakeScheduler
import io.github.dizag.trackpad.core.hid.FakeLink
import io.github.dizag.trackpad.core.hid.HidReport
import io.github.dizag.trackpad.core.hid.HidReport.Mouse
import io.github.dizag.trackpad.core.hid.MouseButton.LEFT
import io.github.dizag.trackpad.core.hid.MouseButton.RIGHT
import kotlin.test.Test
import kotlin.test.assertEquals

class SharedButtonsTest {
    private val link = FakeLink()
    private val sched = FakeScheduler()
    private val out = Output(link, sched)
    private val shared = SharedButtons(out, out)
    private val gestures = shared.holder()
    private val bar = shared.holder()

    /** The buttons of the mouse reports sent since the last call. */
    private fun sent(): List<Int> {
        sched.advanceBy(100)
        return link.sent.map { (it as Mouse).buttons }.also { link.sent.clear() }
    }

    private fun tap() {
        gestures.button(LEFT, true)
        gestures.button(LEFT, false)
    }

    @Test
    fun oneHolderAlonePressesAndReleases() {
        tap()
        assertEquals(listOf(1, 0), sent())
    }

    @Test
    fun aTapDoesNotLetGoOfAButtonTheOtherHolds() {
        bar.button(LEFT, true)
        tap()
        assertEquals(listOf(1), sent())
        bar.button(LEFT, false)
        assertEquals(listOf(0), sent())
    }

    @Test
    fun theButtonGoesUpWithItsLastHolderWhicheverThatIs() {
        gestures.button(LEFT, true)
        bar.button(LEFT, true)
        bar.button(LEFT, false)
        assertEquals(listOf(1), sent())
        gestures.button(LEFT, false)
        assertEquals(listOf(0), sent())
    }

    @Test
    fun theButtonsAreCountedApart() {
        bar.button(LEFT, true)
        gestures.button(RIGHT, true)
        gestures.button(RIGHT, false)
        assertEquals(listOf(1, 3, 1), sent())
    }

    @Test
    fun aReleaseByOneWhoHoldsNothingDoesNothing() {
        bar.button(LEFT, true)
        gestures.button(LEFT, false)
        assertEquals(listOf(1), sent())
    }

    @Test
    fun aSecondPressByTheSameHolderIsStillOneHold() {
        bar.button(LEFT, true)
        bar.button(LEFT, true)
        bar.button(LEFT, false)
        assertEquals(listOf(1, 0), sent())
    }

    private fun afterLettingGo(letGo: () -> Unit) {
        bar.button(LEFT, true)
        gestures.button(LEFT, true)
        sent()
        letGo()
        sent()
        // Late releases of what is no longer held.
        bar.button(LEFT, false)
        gestures.button(LEFT, false)
        assertEquals(emptyList(), sent())
        // Nothing is still counted as held: the next press and release reach the computer.
        tap()
        assertEquals(listOf(1, 0), sent())
    }

    @Test
    fun afterACancelledTouchOrAPanelLeftNothingCountsAsHeld() = afterLettingGo(shared::letGo)

    @Test
    fun afterTheScreenIsHiddenNothingCountsAsHeld() = afterLettingGo(shared::releaseAll)

    @Test
    fun afterTheLinkIsLostNothingCountsAsHeld() = afterLettingGo(shared::linkLost)

    @Test
    fun lettingGoReachesTheOutput() {
        bar.button(LEFT, true)
        sent()
        shared.releaseAll()
        assertEquals(listOf(0), sent())
    }

    @Test
    fun movementAndScrollingPassThrough() {
        gestures.move(3, 4)
        gestures.wheel(1, 0)
        sched.advanceBy(100)
        assertEquals(listOf<HidReport>(Mouse(0, 3, 4, 1, 0)), link.sent)
    }
}
