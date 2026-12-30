package io.github.dizag.trackpad.core.session

import io.github.dizag.trackpad.core.Buzz
import io.github.dizag.trackpad.core.CaretListener
import io.github.dizag.trackpad.core.FakeScheduler
import io.github.dizag.trackpad.core.Haptics
import io.github.dizag.trackpad.core.gesture.Direction
import io.github.dizag.trackpad.core.gesture.GestureConfig
import io.github.dizag.trackpad.core.gesture.GestureRecognizer
import io.github.dizag.trackpad.core.gesture.Intent
import io.github.dizag.trackpad.core.gesture.frames
import io.github.dizag.trackpad.core.hid.FakeLink
import io.github.dizag.trackpad.core.hid.HidReport.Keyboard
import io.github.dizag.trackpad.core.hid.HidReport.Mouse
import io.github.dizag.trackpad.core.hid.HostId
import io.github.dizag.trackpad.core.hid.KeyStroke
import io.github.dizag.trackpad.core.hid.Keys
import io.github.dizag.trackpad.core.hid.LinkState
import io.github.dizag.trackpad.core.hid.Mods
import io.github.dizag.trackpad.core.hid.MouseButton
import io.github.dizag.trackpad.core.hid.MouseButton.LEFT
import io.github.dizag.trackpad.core.motion.Acceleration
import io.github.dizag.trackpad.core.motion.HostWheel
import io.github.dizag.trackpad.core.motion.MotionConfig
import io.github.dizag.trackpad.core.motion.ScrollConfig
import io.github.dizag.trackpad.core.motion.ScrollMotion
import io.github.dizag.trackpad.core.motion.ScrollSettings
import io.github.dizag.trackpad.core.output.KeyStep
import io.github.dizag.trackpad.core.output.Output
import io.github.dizag.trackpad.core.panel.PanelInput
import io.github.dizag.trackpad.core.panel.PanelKey
import io.github.dizag.trackpad.core.panel.PanelKeys
import io.github.dizag.trackpad.core.panel.PanelMod
import io.github.dizag.trackpad.core.panel.StickyMods
import io.github.dizag.trackpad.core.profile.ComputerProfile
import io.github.dizag.trackpad.core.profile.HostOs
import io.github.dizag.trackpad.core.profile.LanguageSwitch
import io.github.dizag.trackpad.core.typing.KeysOfProfile
import io.github.dizag.trackpad.core.typing.PageTyping
import io.github.dizag.trackpad.core.typing.PageTypingState
import io.github.dizag.trackpad.core.typing.Typist
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class SessionTest {
    private val link = FakeLink()
    private val sched = FakeScheduler()
    private val output = Output(link, sched)
    private val silentHaptics = object : Haptics {
        override fun play(b: Buzz) = Unit
    }
    // Numbers of its own, so that tuning the defaults does not touch these tests.
    private val curve = MotionConfig(slowDpPerMs = 0.1f, slowGain = 1f, fastDpPerMs = 1.5f, fastGain = 3.5f)
    private val steps = ScrollConfig(coarseStepDp = 12f, fineNotchDp = 40f)
    private val scroll = ScrollMotion(output, sched, { steps }, { ScrollSettings() }, { HostWheel.EVEN })
    private val noShortcuts = object : SystemGestures {
        override fun swipe(direction: Direction) = Unit

        override fun zoom(steps: Int) = Unit
    }
    private val router = PointerRouter(output, Acceleration { curve }, scroll, silentHaptics, noShortcuts, CaretListener {})
    private val session = Session(
        GestureRecognizer({ GestureConfig() }, sched, scroll, router::on),
        output,
        scroll,
        CaretListener { caretMoves++ },
        PanelInput {},
    )
    private var caretMoves = 0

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
    fun aLostLinkMovesTheCaret() {
        session.onState(connected)
        assertEquals(0, caretMoves)
        session.onState(LinkState.Waiting)
        session.onState(LinkState.Waiting)
        assertEquals(1, caretMoves)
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

    /** Two screens that change places cancel the touch and may leave a panel; only the last one gone is hiding. */
    @Test
    fun aPageGoesOnBeingTypedWhenAnotherScreenOpensAndEndsWhenAllAreHidden() {
        val profile = ComputerProfile(HostId("00:11"), "Mac", HostOs.MAC, switch = LanguageSwitch.Manual)
        val typist = Typist(output, { profile }, { _, _ -> }, { false }, { KeyStroke(Keys.ENTER) })
        var typed = 0
        val states = mutableListOf<PageTypingState>()
        val page = PageTyping(typist, KeysOfProfile { profile }, { true }, { typed++ }, { states += it })
        val recipe = "Two eggs, 200 g flour"
        fun taps() = link.sent.count { it is Keyboard && it.usages.isNotEmpty() }

        page.send(recipe)
        sched.advanceBy(30)
        session.onTouchCancelled()
        session.leavePanel()
        assertEquals(PageTypingState.Typing, states.last())
        sched.advanceBy(10_000)
        assertEquals(recipe.length, taps())
        assertEquals(1, typed)

        page.send(recipe)
        sched.advanceBy(30)
        session.onHidden()
        val whenHidden = taps()
        sched.advanceBy(10_000)
        assertEquals(whenHidden, taps())
        assertTrue(whenHidden < 2 * recipe.length)
        assertEquals(PageTypingState.Ready(), states.last())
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

    private fun wheel() = link.sent.filterIsInstance<Mouse>().sumOf { it.wheel }

    /** A flick of two fingers, as the screen reports it: the fingers are up and inertia runs. */
    private fun flick() {
        session.onState(connected)
        frames("0:1@0,0;2@50,0 8:1@0,20;2@50,20 16:1@0,30;2@50,30 16:2@50,30 16:").forEach {
            sched.advanceBy(it.timeMs - sched.nowMs())
            session.onTouch(it)
        }
        sched.advanceBy(50)
        assertTrue(scroll.isRunning())
        assertTrue(wheel() > 1)
    }

    /** Nothing more is sent about the wheel. */
    private fun assertStill() {
        assertFalse(scroll.isRunning())
        link.sent.clear()
        sched.advanceBy(3000)
        assertEquals(0, wheel())
    }

    @Test
    fun hidingStopsInertia() {
        flick()
        session.onHidden()
        assertStill()
    }

    @Test
    fun aCancelledTouchStopsInertia() {
        flick()
        session.onTouchCancelled()
        assertStill()
    }

    @Test
    fun losingTheLinkStopsInertia() {
        flick()
        session.onState(LinkState.Waiting)
        session.onState(connected)
        assertStill()
    }

    @Test
    fun aTouchStopsInertiaWithoutAClick() {
        flick()
        play("100:1@10,10 110:")
        assertStill()
        assertTrue(link.sent.isEmpty())
        assertTrue(link.attempted.filterIsInstance<Mouse>().none { it.buttons != 0 })
    }

    private fun scrollOneNotch() {
        link.sent.clear()
        scroll.scroll(0f, 40f, 8)
        sched.advanceBy(10)
    }

    @Test
    fun theComputerTurnsFineScrollingOn() {
        session.onFineScroll(true)
        scrollOneNotch()
        assertEquals(120, wheel())
        session.onFineScroll(false)
        scrollOneNotch()
        assertEquals(3, wheel())
    }

    @Test
    fun aLostLinkGoesBackToCoarseScrolling() {
        session.onState(connected)
        session.onFineScroll(true)
        session.onState(LinkState.Waiting)
        session.onState(connected)
        scrollOneNotch()
        assertEquals(3, wheel())
    }

    private fun typing(results: MutableList<Boolean>) {
        output.submit(listOf(KeyStep.Tap(KeyStroke(Keys.A)), KeyStep.Tap(KeyStroke(Keys.B)))) { results.add(it) }
        sched.advanceBy(0)
    }

    @Test
    fun aCancelledTouchDoesNotCutTheTyping() {
        val results = mutableListOf<Boolean>()
        typing(results)
        session.onTouchCancelled()
        sched.advanceBy(1000)
        assertEquals(listOf(true), results)
    }

    @Test
    fun hidingCutsTheTyping() {
        val results = mutableListOf<Boolean>()
        typing(results)
        session.onHidden()
        sched.advanceBy(1000)
        assertEquals(listOf(false), results)
    }

    private var lit = emptySet<PanelMod>()

    private fun panelSession(output: Output = this.output): Pair<Session, PanelKeys> {
        val mods = StickyMods(output, { Mods.ALT }) { lit = it }
        val keys = PanelKeys(output, sched, { ComputerProfile(HostId("00:11"), "Mac", HostOs.MAC) }, {})
        val panel = PanelInput {
            mods.clear()
            keys.clear()
        }
        val session = Session(
            GestureRecognizer({ GestureConfig() }, sched, scroll, router::on),
            output,
            scroll,
            CaretListener {},
            panel,
        )
        mods.toggle(PanelMod.SHIFT)
        keys.press(PanelKey.LEFT)
        sched.advanceBy(100)
        assertEquals(listOf(Keyboard(Mods.SHIFT, Keys.LEFT_ARROW), Keyboard(Mods.SHIFT, 0)), link.sent.takeLast(2))
        return session to keys
    }

    @Test
    fun leavingAPanelReleasesEverything() {
        val (session, keys) = panelSession()
        session.leavePanel()
        keys.release(PanelKey.LEFT)
        sched.advanceBy(100)
        assertEquals(Keyboard(0, 0), link.sent.last())
        assertEquals(emptySet(), lit)
    }

    @Test
    fun leavingAPanelStopsInertiaAndTheGesture() {
        flick()
        session.leavePanel()
        assertStill()
        play("4000:1@10,10")
        session.leavePanel()
        play("4050:")
        assertTrue(link.sent.isEmpty())
    }

    @Test
    fun leavingAPanelDoesNotCutTheTyping() {
        val results = mutableListOf<Boolean>()
        typing(results)
        session.leavePanel()
        sched.advanceBy(1000)
        assertEquals(listOf(true), results)
    }

    /** After [end] a key pressed before it can be pressed anew, and no modifier is left on. */
    private fun assertPanelForgotten(end: Session.() -> Unit) {
        val (session, keys) = panelSession()
        session.onState(connected)
        session.end()
        assertEquals(emptySet(), lit)
        session.onState(connected)
        link.sent.clear()
        keys.press(PanelKey.LEFT)
        sched.advanceBy(100)
        assertEquals(listOf<Any>(Keyboard(0, Keys.LEFT_ARROW), Keyboard(0, 0)), link.sent.toList<Any>())
    }

    @Test
    fun leavingForgetsThePanel() = assertPanelForgotten { leavePanel() }

    @Test
    fun hidingForgetsThePanel() = assertPanelForgotten { onHidden() }

    @Test
    fun losingTheLinkForgetsThePanel() = assertPanelForgotten { onState(LinkState.Waiting) }
}
