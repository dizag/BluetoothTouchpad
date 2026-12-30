package io.github.dizag.trackpad.core.panel

import io.github.dizag.trackpad.core.FakeScheduler
import io.github.dizag.trackpad.core.hid.FakeLink
import io.github.dizag.trackpad.core.hid.HidReport.Keyboard
import io.github.dizag.trackpad.core.hid.HostId
import io.github.dizag.trackpad.core.hid.Keys
import io.github.dizag.trackpad.core.hid.Mods
import io.github.dizag.trackpad.core.layout.Layouts
import io.github.dizag.trackpad.core.output.KeyStep
import io.github.dizag.trackpad.core.output.Output
import io.github.dizag.trackpad.core.profile.ComputerProfile
import io.github.dizag.trackpad.core.profile.HostOs
import io.github.dizag.trackpad.core.profile.Language
import io.github.dizag.trackpad.core.profile.LanguageSwitch
import io.github.dizag.trackpad.core.profile.wordModInForce
import io.github.dizag.trackpad.core.typing.Typist
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class StickyModsTest {
    private val link = FakeLink()
    private val sched = FakeScheduler()
    private val output = Output(link, sched)
    private var profile = ComputerProfile(HostId("01"), "PC", HostOs.MAC, switch = LanguageSwitch.Manual)
    private val changes = mutableListOf<Set<PanelMod>>()
    private val mods = StickyMods(output, { profile.wordModInForce() }, { changes.add(it) })
    private val keys = PanelKeys(output, { profile }, onCaretMoved = {}, onTyped = {})
    private val typist = Typist(
        LetGoFirstKeyOut(output, mods),
        { profile },
        { _, _ -> },
        { false },
        { error("no new line") },
    )

    private val lit: Set<PanelMod> get() = changes.lastOrNull().orEmpty()

    private fun run() = sched.advanceBy(100)

    private fun sent() = link.sent.map { it as Keyboard }

    private fun last() = sent().last()

    private fun press(m: PanelMod): Boolean = mods.toggle(m).also { sched.advanceBy(10) }

    private fun arrow() {
        keys.press(PanelKey.LEFT)
        sched.advanceBy(10)
        keys.release(PanelKey.LEFT)
        sched.advanceBy(10)
    }

    @Test
    fun onePressTurnsItOnAndTheNextTurnsItOff() {
        assertTrue(press(PanelMod.SHIFT))
        assertEquals(setOf(PanelMod.SHIFT), lit)
        assertEquals(Keyboard(Mods.SHIFT, 0), last())
        assertTrue(press(PanelMod.SHIFT))
        assertEquals(emptySet(), lit)
        assertEquals(listOf(Keyboard(Mods.SHIFT, 0), Keyboard(0, 0)), sent())
    }

    @Test
    fun itStaysOnHoweverMuchTimePasses() {
        press(PanelMod.SHIFT)
        sched.advanceBy(60_000)
        assertEquals(setOf(PanelMod.SHIFT), lit)
        assertEquals(listOf(Keyboard(Mods.SHIFT, 0)), sent())
    }

    @Test
    fun arrowsDoNotTurnItOff() {
        press(PanelMod.SHIFT)
        arrow()
        arrow()
        run()
        assertEquals(setOf(PanelMod.SHIFT), lit)
        val arrows = listOf(Keyboard(Mods.SHIFT, Keys.LEFT_ARROW), Keyboard(Mods.SHIFT, 0))
        assertEquals(listOf(Keyboard(Mods.SHIFT, 0)) + arrows + arrows, sent())
    }

    @Test
    fun bothModifiersAreOnTogetherAndGoOffApart() {
        press(PanelMod.SHIFT)
        press(PanelMod.WORD)
        arrow()
        assertEquals(setOf(PanelMod.SHIFT, PanelMod.WORD), lit)
        assertEquals(Keyboard(Mods.SHIFT or Mods.ALT, Keys.LEFT_ARROW), sent()[sent().size - 2])
        press(PanelMod.SHIFT)
        assertEquals(setOf(PanelMod.WORD), lit)
        assertEquals(Keyboard(Mods.ALT, 0), last())
    }

    @Test
    fun aRefusedPressLightsNothingAndTheNextOneTurnsItOn() {
        output.submit(listOf(KeyStep.Pause(50)))
        assertFalse(press(PanelMod.SHIFT))
        assertEquals(emptyList(), changes)
        run()
        assertTrue(press(PanelMod.SHIFT))
        assertEquals(setOf(PanelMod.SHIFT), lit)
        assertEquals(Keyboard(Mods.SHIFT, 0), last())
    }

    @Test
    fun macWordButtonIsOption() {
        press(PanelMod.WORD)
        assertEquals(Keyboard(Mods.ALT, 0), last())
        press(PanelMod.WORD)
        profile = profile.copy(os = HostOs.WINDOWS)
        press(PanelMod.WORD)
        assertEquals(Keyboard(Mods.CTRL, 0), last())
        press(PanelMod.WORD)
        profile = profile.copy(wordMod = Mods.GUI)
        press(PanelMod.WORD)
        assertEquals(Keyboard(Mods.GUI, 0), last())
    }

    @Test
    fun theModifierTurnedOnIsTheOneTurnedOff() {
        press(PanelMod.WORD)
        profile = profile.copy(os = HostOs.WINDOWS)
        press(PanelMod.WORD)
        assertEquals(Keyboard(0, 0), last())
    }

    @Test
    fun onChangeOnlyWhenTheLitSetChanges() {
        press(PanelMod.SHIFT)
        press(PanelMod.SHIFT)
        mods.letGo()
        mods.clear()
        assertEquals(listOf(setOf(PanelMod.SHIFT), emptySet()), changes)
    }

    @Test
    fun clearForgetsWhatTheOutputHasLetGoOf() {
        press(PanelMod.SHIFT)
        output.letGo()
        mods.clear()
        assertEquals(emptySet(), lit)
        run()
        assertEquals(listOf(Keyboard(Mods.SHIFT, 0), Keyboard(0, 0)), sent())
    }

    @Test
    fun letGoTurnsEverythingOff() {
        press(PanelMod.SHIFT)
        press(PanelMod.WORD)
        mods.letGo()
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
    fun aWordModifierThatIsOnIsLetGoWhenTheComputersIsAnother() {
        press(PanelMod.SHIFT)
        press(PanelMod.WORD)
        becomes(HostOs.WINDOWS)
        assertEquals(setOf(PanelMod.SHIFT), lit)
        assertEquals(Keyboard(Mods.SHIFT, 0), last())
        arrow()
        assertEquals(Keyboard(Mods.SHIFT, Keys.LEFT_ARROW), sent()[sent().size - 2])
        press(PanelMod.WORD)
        assertEquals(Keyboard(Mods.SHIFT or Mods.CTRL, 0), last())
    }

    @Test
    fun aChangeThatKeepsTheWordModifierLetsNothingGo() {
        press(PanelMod.WORD)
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
    fun dictationTurnsItOff() {
        press(PanelMod.SHIFT)
        link.sent.clear()
        typist.type("да", Language.BULGARIAN) {}
        sched.advanceBy(1000)
        assertEquals(listOf(Keyboard(0, 0)) + letters("да"), sent())
        assertEquals(emptySet(), lit)
    }

    @Test
    fun undoAndRetypeTurnItOff() {
        typist.type("да", Language.BULGARIAN) {}
        sched.advanceBy(1000)
        press(PanelMod.SHIFT)
        typist.retypeInOtherLanguage()
        sched.advanceBy(1000)
        assertEquals(emptySet(), lit)
        press(PanelMod.SHIFT)
        link.sent.clear()
        typist.undo()
        sched.advanceBy(1000)
        assertEquals(emptySet(), lit)
        assertTrue(sent().all { it.mods == 0 })
    }

    @Test
    fun aModifierPressedWhileADictationIsTypedIsNotLit() {
        typist.type("да", Language.BULGARIAN) {}
        sched.advanceBy(0)
        press(PanelMod.SHIFT)
        sched.advanceBy(1000)
        assertEquals(emptySet(), lit)
        link.sent.clear()
        arrow()
        assertEquals(listOf(Keyboard(0, Keys.LEFT_ARROW), Keyboard(0, 0)), sent())
    }
}
