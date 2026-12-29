package io.github.dizag.trackpad.core.session

import io.github.dizag.trackpad.core.Buzz
import io.github.dizag.trackpad.core.FakeScheduler
import io.github.dizag.trackpad.core.Haptics
import io.github.dizag.trackpad.core.gesture.GestureConfig
import io.github.dizag.trackpad.core.gesture.GestureRecognizer
import io.github.dizag.trackpad.core.gesture.Intent
import io.github.dizag.trackpad.core.gesture.frames
import io.github.dizag.trackpad.core.hid.FakeLink
import io.github.dizag.trackpad.core.hid.HidReport.Mouse
import io.github.dizag.trackpad.core.hid.HostId
import io.github.dizag.trackpad.core.hid.LinkState
import io.github.dizag.trackpad.core.hid.MouseButton
import io.github.dizag.trackpad.core.hid.MouseButton.LEFT
import io.github.dizag.trackpad.core.motion.Acceleration
import io.github.dizag.trackpad.core.motion.MotionConfig
import io.github.dizag.trackpad.core.output.Output
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class SessionTest {
    private val link = FakeLink()
    private val sched = FakeScheduler()
    private val output = Output(link, sched)
    private val silentHaptics = object : Haptics {
        override fun play(b: Buzz) = Unit
    }
    private val router = PointerRouter(output, Acceleration { MotionConfig() }, silentHaptics)
    private val session = Session(
        GestureRecognizer({ GestureConfig() }, sched, { false }, router::on),
        output,
    )

    private val connected = LinkState.Connected(HostId("00:11"), "Mac")

    private fun play(record: String) {
        frames(record).forEach(session::onTouch)
        sched.advanceBy(10)
    }

    private fun Session.pressForTest(button: MouseButton) {
        router.on(Intent.Press(button))
        sched.advanceBy(10)
    }

    @Test
    fun aTapReachesTheComputerAsAClick() {
        play("0:1@10,10 50:")
        assertEquals(listOf(Mouse(1, 0, 0, 0, 0), Mouse(0, 0, 0, 0, 0)), link.sent.toList<Any>())
    }

    @Test
    fun aMoveReachesTheComputer() {
        play("0:1@0,0 16:1@1.5,0 32:1@3,0 48:1@4.5,0 56:")
        assertEquals(listOf<Any>(Mouse(0, 4, 0, 0, 0)), link.sent.toList<Any>())
    }

    @Test
    fun hidingReleasesTheButton() {
        session.pressForTest(LEFT)
        session.onHidden()
        sched.advanceBy(10)
        assertEquals(Mouse(0, 0, 0, 0, 0), link.sent.last())
    }

    @Test
    fun hidingCancelsTheTouch() {
        play("0:1@10,10")
        session.onHidden()
        play("50:")
        assertTrue(link.sent.isEmpty())
    }

    @Test
    fun aCancelledTouchReleasesAndDoesNotClick() {
        session.pressForTest(LEFT)
        play("0:1@10,10")
        session.onTouchCancelled()
        play("50:")
        assertEquals(listOf<Any>(Mouse(1, 0, 0, 0, 0), Mouse(0, 0, 0, 0, 0)), link.sent.toList<Any>())
    }

    @Test
    fun losingTheLinkForgetsWhatWasDownAndCancelsTheTouch() {
        session.onState(connected)
        session.pressForTest(LEFT)
        play("0:1@10,10")
        session.onState(LinkState.Waiting)
        session.onState(connected)
        link.sent.clear()
        play("50:")
        session.onHidden()
        assertTrue(link.sent.isEmpty())
    }

    @Test
    fun aStateChangeWithoutALostConnectionKeepsTheTouch() {
        session.onState(LinkState.Waiting)
        play("0:1@10,10")
        session.onState(LinkState.Connecting(HostId("00:11")))
        session.onState(connected)
        play("50:")
        assertEquals(2, link.sent.size)
    }

    /** A hold, then a move: the left button is down and the finger still on the pad. */
    private fun startDrag() {
        session.onState(connected)
        play("0:1@10,10")
        sched.advanceBy(300)
        play("310:1@30,10")
        assertEquals(1, (link.sent.last() as Mouse).buttons)
    }

    @Test
    fun hidingDuringADragReleases() {
        startDrag()
        session.onHidden()
        sched.advanceBy(500)
        assertEquals(Mouse(0, 0, 0, 0, 0), link.sent.last())
    }

    @Test
    fun aCancelledTouchReleasesADragBetweenTouches() {
        startDrag()
        play("320:")
        session.onTouchCancelled()
        sched.advanceBy(500)
        assertEquals(Mouse(0, 0, 0, 0, 0), link.sent.last())
    }

    @Test
    fun losingTheLinkDuringADragLeavesNothingPressed() {
        startDrag()
        session.onState(LinkState.Waiting)
        session.onState(connected)
        link.sent.clear()
        play("320:1@60,10 330:")
        sched.advanceBy(500)
        play("900:1@10,10 930:")
        // Only the new tap: nothing of the drag is left to send.
        assertEquals(listOf<Any>(Mouse(1, 0, 0, 0, 0), Mouse(0, 0, 0, 0, 0)), link.sent.toList<Any>())
    }
}
