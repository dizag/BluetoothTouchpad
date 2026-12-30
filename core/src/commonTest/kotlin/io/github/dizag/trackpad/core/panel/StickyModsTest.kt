package io.github.dizag.trackpad.core.panel

import io.github.dizag.trackpad.core.FakeScheduler
import io.github.dizag.trackpad.core.hid.FakeLink
import io.github.dizag.trackpad.core.hid.HidReport.Keyboard
import io.github.dizag.trackpad.core.hid.HostId
import io.github.dizag.trackpad.core.hid.Keys
import io.github.dizag.trackpad.core.hid.Mods
import io.github.dizag.trackpad.core.layout.Layouts
import io.github.dizag.trackpad.core.output.Output
import io.github.dizag.trackpad.core.profile.ComputerProfile
import io.github.dizag.trackpad.core.profile.HostOs
import io.github.dizag.trackpad.core.profile.Language
import io.github.dizag.trackpad.core.profile.LanguageSwitch
import io.github.dizag.trackpad.core.profile.wordModInForce
import io.github.dizag.trackpad.core.typing.Typist
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class StickyModsTest {
    private val link = FakeLink()
    private val sched = FakeScheduler()
    private val output = Output(link, sched)
    private var profile = ComputerProfile(HostId("01"), "PC", HostOs.MAC, switch = LanguageSwitch.Manual)
    private val changes = mutableListOf<Set<PanelMod>>()
    private val mods = StickyMods(output, sched, { profile.wordModInForce() }, { changes.add(it) })
    private val keys = PanelKeys(output, { profile }, onCaretMoved = { mods.keyUsed() }, onTyped = { mods.keyUsed() })
    private val typist = Typist(
        UnlatchingKeyOut(output, mods),
        { profile },
        { _, _ -> },
        { false },
        { error("no new line") },
    )

    private val lit: Set<PanelMod> get() = changes.lastOrNull().orEmpty()

    private fun run() = sched.advanceBy(100)

    private fun sent() = link.sent.map { it as Keyboard }

    private fun last() = sent().last()

    private fun press(m: PanelMod) {
        mods.press(m)
        sched.advanceBy(10)
    }

    private fun release(m: PanelMod) {
        mods.release(m)
        sched.advanceBy(10)
    }

    private fun tap(m: PanelMod) {
        press(m)
        release(m)
    }

    private fun arrow() {
        keys.press(PanelKey.LEFT)
        sched.advanceBy(10)
        keys.release(PanelKey.LEFT)
        sched.advanceBy(10)
    }

    @Test
    fun holdingShiftReleasesOnLift() {
        press(PanelMod.SHIFT)
        arrow()
        release(PanelMod.SHIFT)
        run()
        assertEquals(
            listOf(
                Keyboard(Mods.SHIFT, 0),
                Keyboard(Mods.SHIFT, Keys.LEFT_ARROW),
                Keyboard(Mods.SHIFT, 0),
                Keyboard(0, 0),
            ),
            sent(),
        )
        assertEquals(emptySet(), lit)
    }

    @Test
    fun tapLatchesUntilNextTap() {
        tap(PanelMod.SHIFT)
        arrow()
        arrow()
        assertEquals(setOf(PanelMod.SHIFT), lit)
        assertEquals(Keyboard(Mods.SHIFT, 0), last())
        tap(PanelMod.SHIFT)
        run()
        assertEquals(emptySet(), lit)
        assertEquals(Keyboard(0, 0), last())
    }

    @Test
    fun slowPressDoesNotLatch() {
        mods.press(PanelMod.SHIFT)
        sched.advanceBy(400)
        release(PanelMod.SHIFT)
        assertEquals(emptySet(), lit)
        assertEquals(Keyboard(0, 0), last())
    }

    @Test
    fun aPressOfExactly200MsStillLatches() {
        mods.press(PanelMod.SHIFT)
        sched.advanceBy(200)
        mods.release(PanelMod.SHIFT)
        assertEquals(setOf(PanelMod.SHIFT), lit)
    }

    @Test
    fun aPressOf201MsDoesNotLatch() {
        mods.press(PanelMod.SHIFT)
        sched.advanceBy(201)
        mods.release(PanelMod.SHIFT)
        assertEquals(emptySet(), lit)
    }

    @Test
    fun aKeyDuringAShortPressStopsTheLatch() {
        press(PanelMod.SHIFT)
        arrow()
        release(PanelMod.SHIFT)
        assertEquals(emptySet(), lit)
    }

    @Test
    fun touchingALatchedModifierTurnsItOffOnLiftAndDoesNotLatchAgain() {
        tap(PanelMod.SHIFT)
        press(PanelMod.SHIFT)
        assertEquals(setOf(PanelMod.SHIFT), lit)
        assertEquals(Keyboard(Mods.SHIFT, 0), last())
        release(PanelMod.SHIFT)
        assertEquals(emptySet(), lit)
        assertEquals(Keyboard(0, 0), last())
    }

    @Test
    fun bothModifiersLatchTogether() {
        tap(PanelMod.SHIFT)
        tap(PanelMod.WORD)
        arrow()
        assertEquals(setOf(PanelMod.SHIFT, PanelMod.WORD), lit)
        assertEquals(Keyboard(Mods.SHIFT or Mods.ALT, Keys.LEFT_ARROW), sent()[sent().size - 2])
    }

    @Test
    fun macWordButtonIsOption() {
        tap(PanelMod.WORD)
        assertEquals(Keyboard(Mods.ALT, 0), last())
        tap(PanelMod.WORD)
        profile = profile.copy(os = HostOs.WINDOWS)
        tap(PanelMod.WORD)
        assertEquals(Keyboard(Mods.CTRL, 0), last())
        tap(PanelMod.WORD)
        profile = profile.copy(wordMod = Mods.GUI)
        tap(PanelMod.WORD)
        assertEquals(Keyboard(Mods.GUI, 0), last())
    }

    @Test
    fun theModifierPressedIsTheOneReleased() {
        press(PanelMod.WORD)
        profile = profile.copy(os = HostOs.WINDOWS)
        sched.advanceBy(400)
        release(PanelMod.WORD)
        assertEquals(Keyboard(0, 0), last())
    }

    @Test
    fun onChangeOnlyWhenTheLitSetChanges() {
        tap(PanelMod.SHIFT)
        press(PanelMod.SHIFT)
        release(PanelMod.SHIFT)
        release(PanelMod.SHIFT)
        mods.clear()
        assertEquals(listOf(setOf(PanelMod.SHIFT), emptySet()), changes)
    }

    @Test
    fun clearLetsGoOfEverything() {
        tap(PanelMod.SHIFT)
        press(PanelMod.WORD)
        mods.clear()
        run()
        assertEquals(emptySet(), lit)
        assertEquals(Keyboard(0, 0), last())
    }

    private fun becomes(os: HostOs) {
        profile = profile.copy(os = os)
        mods.wordModChanged()
        sched.advanceBy(10)
    }

    @Test
    fun aLatchedWordModifierIsLetGoWhenTheComputersIsAnother() {
        tap(PanelMod.SHIFT)
        tap(PanelMod.WORD)
        becomes(HostOs.WINDOWS)
        assertEquals(setOf(PanelMod.SHIFT), lit)
        assertEquals(Keyboard(Mods.SHIFT, 0), last())
        arrow()
        assertEquals(Keyboard(Mods.SHIFT, Keys.LEFT_ARROW), sent()[sent().size - 2])
        tap(PanelMod.WORD)
        assertEquals(Keyboard(Mods.SHIFT or Mods.CTRL, 0), last())
    }

    @Test
    fun aHeldWordModifierIsLetGoAndItsReleaseDoesNothing() {
        press(PanelMod.WORD)
        becomes(HostOs.WINDOWS)
        assertEquals(emptySet(), lit)
        assertEquals(Keyboard(0, 0), last())
        val count = link.sent.size
        // Still within the time of a tap, which must not latch it.
        release(PanelMod.WORD)
        run()
        assertEquals(emptySet(), lit)
        assertEquals(count, link.sent.size)
    }

    @Test
    fun aChangeThatKeepsTheWordModifierLetsNothingGo() {
        tap(PanelMod.WORD)
        val count = link.sent.size
        profile = profile.copy(name = "Another")
        mods.wordModChanged()
        run()
        assertEquals(setOf(PanelMod.WORD), lit)
        assertEquals(count, link.sent.size)
    }

    private fun letters(text: String) = Layouts.get(profile.layout).encode(text, false).strokes
        .flatMap { listOf(Keyboard(it.mods, it.usage), Keyboard(0, 0)) }

    @Test
    fun dictationClearsTheLatch() {
        tap(PanelMod.SHIFT)
        link.sent.clear()
        typist.type("да", Language.BULGARIAN) {}
        sched.advanceBy(1000)
        assertEquals(listOf(Keyboard(0, 0)) + letters("да"), sent())
        assertEquals(emptySet(), lit)
    }

    @Test
    fun undoAndRetypeClearTheLatch() {
        typist.type("да", Language.BULGARIAN) {}
        sched.advanceBy(1000)
        tap(PanelMod.SHIFT)
        typist.retypeInOtherLanguage()
        sched.advanceBy(1000)
        assertEquals(emptySet(), lit)
        tap(PanelMod.SHIFT)
        link.sent.clear()
        typist.undo()
        sched.advanceBy(1000)
        assertEquals(emptySet(), lit)
        assertTrue(sent().all { it.mods == 0 })
    }

    @Test
    fun aModifierHeldThroughADictationGoesOutAndItsReleaseSendsNothing() {
        press(PanelMod.SHIFT)
        typist.type("да", Language.BULGARIAN) {}
        assertEquals(emptySet(), lit)
        sched.advanceBy(1000)
        val count = link.sent.size
        release(PanelMod.SHIFT)
        run()
        assertEquals(count, link.sent.size)
    }

    @Test
    fun aModifierTouchedWhileADictationIsTypedDoesNotStayLit() {
        typist.type("да", Language.BULGARIAN) {}
        sched.advanceBy(0)
        tap(PanelMod.SHIFT)
        sched.advanceBy(1000)
        assertEquals(emptySet(), lit)
        link.sent.clear()
        arrow()
        assertEquals(listOf(Keyboard(0, Keys.LEFT_ARROW), Keyboard(0, 0)), sent())
    }
}
