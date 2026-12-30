package io.github.dizag.trackpad.core.typing

import io.github.dizag.trackpad.core.hid.HostId
import io.github.dizag.trackpad.core.hid.KeyStroke
import io.github.dizag.trackpad.core.hid.Keys
import io.github.dizag.trackpad.core.hid.Mods
import io.github.dizag.trackpad.core.layout.Layouts
import io.github.dizag.trackpad.core.output.FakeKeyOut
import io.github.dizag.trackpad.core.output.KeyStep
import io.github.dizag.trackpad.core.profile.ComputerProfile
import io.github.dizag.trackpad.core.profile.HostOs
import io.github.dizag.trackpad.core.profile.Language
import io.github.dizag.trackpad.core.profile.Language.BULGARIAN
import io.github.dizag.trackpad.core.profile.Language.OTHER
import io.github.dizag.trackpad.core.profile.LanguageSwitch
import io.github.dizag.trackpad.core.settings.Settings
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class TypistTest {
    private val next = KeyStroke(Keys.SPACE, Mods.GUI)
    private val toBg = KeyStroke(Keys.D1, Mods.CTRL)
    private val back = KeyStroke(Keys.D2, Mods.CTRL)

    private var profile = ComputerProfile(HostId("01"), "PC", HostOs.MAC, switch = LanguageSwitch.Toggle(next))
    private val saved = mutableListOf<Language>()
    private var caps = false
    private var settings = Settings()

    private val out = FakeKeyOut()
    private val typist = Typist(
        out,
        { profile },
        { id, language ->
            assertEquals(profile.id, id)
            if (language != profile.current) saved += language
            profile = profile.copy(current = language)
        },
        { caps },
        { settings.newLineStroke() },
    )
    private val results = mutableListOf<Pair<String, TypeResult>>()

    private fun type(text: String) = typist.type(text, BULGARIAN) { results += text to it }

    private fun tap(s: KeyStroke) = KeyStep.Tap(s)

    private fun letters(text: String, capsLock: Boolean = false) =
        Layouts.get(profile.layout).encode(text, capsLock).strokes.map(::tap)

    private fun switched(text: String) = listOf(tap(next), KeyStep.Pause(120)) + letters(text) + tap(next)

    private fun backspaces(n: Int) = List(n) { tap(KeyStroke(Keys.BACKSPACE)) }

    @Test
    fun itIsIdleOnlyWithNothingToType() {
        out.atOnce = false
        assertTrue(typist.isIdle)
        type("да")
        assertFalse(typist.isIdle)
        out.finish()
        assertTrue(typist.isIdle)
    }

    @Test
    fun togglesAroundText() {
        type("да")
        assertEquals(listOf(switched("да")), out.batches.toList())
        assertEquals(listOf("да" to TypeResult(true, "")), results.toList())
        assertEquals(emptyList(), saved)
    }

    @Test
    fun bulgarianAsUsualNeverSwitches() {
        profile = profile.copy(usual = BULGARIAN, current = BULGARIAN)
        type("да")
        assertEquals(listOf(letters("да")), out.batches.toList())
    }

    @Test
    fun manualNeverSwitches() {
        profile = profile.copy(switch = LanguageSwitch.Manual)
        type("да")
        assertTrue(typist.retypeInOtherLanguage())
        assertEquals(listOf(letters("да"), backspaces(2) + letters("да")), out.batches.toList())
        assertEquals(emptyList(), saved)
    }

    @Test
    fun directUsesItsOwnBack() {
        profile = profile.copy(switch = LanguageSwitch.Direct(toBg, back))
        type("да")
        assertEquals(
            listOf(listOf(tap(toBg), KeyStep.Pause(120)) + letters("да") + tap(back)),
            out.batches.toList(),
        )
    }

    @Test
    fun directWithoutBackStays() {
        profile = profile.copy(switch = LanguageSwitch.Direct(toBg, null))
        type("да")
        assertEquals(listOf(listOf(tap(toBg), KeyStep.Pause(120)) + letters("да")), out.batches.toList())
        assertEquals(listOf(BULGARIAN), saved.toList())
    }

    @Test
    fun undoDeletesExactly() {
        type(" две")
        out.batches.clear()
        assertTrue(typist.undo())
        assertEquals(listOf(backspaces(4)), out.batches.toList())
        assertFalse(typist.undo())
        assertFalse(typist.retypeInOtherLanguage())
    }

    @Test
    fun undoIgnoresSkipped() {
        type("а€б")
        assertEquals("€", results.single().second.skipped)
        out.batches.clear()
        typist.undo()
        assertEquals(listOf(backspaces(2)), out.batches.toList())
    }

    @Test
    fun retypeFlipsTheGuess() {
        type("да")
        out.batches.clear()
        assertTrue(typist.retypeInOtherLanguage())
        assertEquals(listOf(backspaces(2) + letters("да") + tap(next)), out.batches.toList())
        assertEquals(emptyList(), saved)
    }

    @Test
    fun theRetypedTextCanBeUndone() {
        type("да")
        typist.retypeInOtherLanguage()
        out.batches.clear()
        assertTrue(typist.undo())
        assertEquals(listOf(backspaces(2)), out.batches.toList())
    }

    @Test
    fun aCaretMoveDisablesUndoAndRetype() {
        type("да")
        typist.caretMoved()
        assertFalse(typist.undo())
        assertFalse(typist.retypeInOtherLanguage())
    }

    /** One toggle was sent, the one back was not. */
    @Test
    fun aTextCutShortLeavesTheComputerInItsLanguage() {
        out.atOnce = false
        type("да")
        out.finish(completed = false, sent = 3)
        assertEquals(BULGARIAN, profile.current)
        type("не")
        assertEquals(letters("не") + tap(next), out.batches.last())
        out.finish()
        assertEquals(OTHER, profile.current)
    }

    @Test
    fun aTextCutShortBeforeTheSwitchChangesNothing() {
        out.atOnce = false
        type("да")
        out.finish(completed = false, sent = 0)
        assertEquals(OTHER, profile.current)
    }

    @Test
    fun aTextCutShortAfterTheSwitchBackIsInTheUsualLanguage() {
        out.atOnce = false
        type("да")
        out.finish(completed = false, sent = out.batches.single().size)
        assertEquals(OTHER, profile.current)
    }

    /** The two deletions come before the switch. */
    @Test
    fun aRetypeCutShortKnowsWhetherItSwitched() {
        profile = profile.copy(usual = BULGARIAN, current = BULGARIAN)
        type("да")
        out.atOnce = false
        assertTrue(typist.retypeInOtherLanguage())
        out.finish(completed = false, sent = 2)
        assertEquals(OTHER, profile.current)
    }

    @Test
    fun aRetypeCutShortAfterItsSwitchIsInTheNewLanguage() {
        profile = profile.copy(usual = BULGARIAN, current = BULGARIAN)
        type("да")
        out.atOnce = false
        assertTrue(typist.retypeInOtherLanguage())
        out.finish(completed = false, sent = 3)
        assertEquals(BULGARIAN, profile.current)
    }

    @Test
    fun interruptedTypingCannotBeUndone() {
        out.atOnce = false
        profile = profile.copy(switch = LanguageSwitch.Direct(toBg, null))
        type("да")
        out.finish(completed = false)
        assertEquals(TypeResult(false, ""), results.single().second)
        assertFalse(typist.undo())
        assertEquals(emptyList(), saved)
    }

    @Test
    fun capsLockAsSwitchKeepsShift() {
        profile = profile.copy(switch = LanguageSwitch.Toggle(KeyStroke(Keys.CAPS_LOCK)))
        caps = true
        type("Аа")
        val strokes = out.batches.single().filterIsInstance<KeyStep.Tap>().map { it.stroke }
        assertEquals(listOf(Mods.SHIFT, 0), strokes.subList(1, 3).map { it.mods })
    }

    @Test
    fun capsLockTurnsShiftOver() {
        caps = true
        type("Аа")
        val caseStrokes = out.batches.single().subList(2, 4)
        assertEquals(letters("Аа", capsLock = true), caseStrokes)
        assertEquals(listOf(0, Mods.SHIFT), caseStrokes.map { (it as KeyStep.Tap).stroke.mods })
    }

    @Test
    fun newLineUsesSetting() {
        profile = profile.copy(switch = LanguageSwitch.Manual)
        type("\n")
        settings = Settings(newLineIsEnter = true)
        type("\n")
        assertEquals(
            listOf(listOf(tap(KeyStroke(Keys.ENTER, Mods.SHIFT))), listOf(tap(KeyStroke(Keys.ENTER)))),
            out.batches.toList(),
        )
        out.batches.clear()
        typist.undo()
        assertEquals(listOf(backspaces(1)), out.batches.toList())
    }

    @Test
    fun nothingToTypeSwitchesNothingAndKeepsTheLastDictation() {
        type("да")
        out.batches.clear()
        type("")
        type("€£")
        assertEquals(emptyList(), out.batches.toList())
        assertEquals(
            listOf("" to TypeResult(true, ""), "€£" to TypeResult(true, "€£")),
            results.drop(1),
        )
        assertTrue(typist.undo())
    }

    @Test
    fun aWaitingTextIsPlannedInItsTurnWithTheProfileOfThatMoment() {
        out.atOnce = false
        type("да")
        type("не")
        assertEquals(1, out.batches.size)
        profile = profile.copy(switch = LanguageSwitch.Manual)
        out.finish()
        assertEquals(letters("не"), out.batches.last())
        out.finish()
        assertEquals(listOf("да", "не"), results.map { it.first })
    }

    @Test
    fun nothingCanBeUndoneWhileTypingOrWaiting() {
        type("да")
        out.atOnce = false
        type("не")
        assertFalse(typist.undo())
        assertFalse(typist.retypeInOtherLanguage())
        out.finish()
        assertTrue(typist.undo())
        type("те")
        assertFalse(typist.undo())
    }

    @Test
    fun aTextTypedDuringAnUndoWaits() {
        type("да")
        out.atOnce = false
        typist.undo()
        type("не")
        assertEquals(2, out.batches.size)
        out.finish()
        assertEquals(switched("не"), out.batches.last())
    }

    @Test
    fun anInterruptionDropsEverythingWaitingAndReportsEachOnce() {
        out.atOnce = false
        type("да")
        type("не")
        type("те")
        out.finish(completed = false)
        assertEquals(1, out.batches.size)
        assertEquals(listOf("да", "не", "те"), results.map { it.first })
        assertTrue(results.none { it.second.completed })
    }

    @Test
    fun typingFromInsideOnDone() {
        profile = profile.copy(switch = LanguageSwitch.Manual)
        typist.type("да", BULGARIAN) {
            assertTrue(it.completed)
            type("не")
        }
        assertEquals(listOf(letters("да"), letters("не")), out.batches.toList())
        assertEquals(listOf("не"), results.map { it.first })
        out.batches.clear()
        typist.undo()
        assertEquals(listOf(backspaces(2)), out.batches.toList())
    }

    @Test
    fun aCaretMoveWhileTypingStillTypesButCannotBeUndone() {
        out.atOnce = false
        type("да")
        typist.caretMoved()
        out.finish()
        assertTrue(results.single().second.completed)
        assertFalse(typist.undo())
    }

    @Test
    fun aKeyWaitsItsTurnAndEndsTheCorrections() {
        out.atOnce = false
        type("да")
        var pressed = false
        typist.press(KeyStroke(Keys.ENTER)) { pressed = it }
        assertEquals(1, out.batches.size)
        out.finish()
        assertEquals(listOf(tap(KeyStroke(Keys.ENTER))), out.batches.last())
        out.finish()
        assertTrue(pressed)
        assertFalse(typist.undo())
    }

    @Test
    fun aRetypeStaysInTheLanguageOfTheText() {
        profile = profile.copy(current = OTHER, usual = OTHER)
        typist.type("hi", OTHER) {}
        assertTrue(typist.retypeInOtherLanguage())
        val hi = listOf(tap(KeyStroke(Keys.H)), tap(KeyStroke(Keys.I)))
        assertEquals(listOf(hi, backspaces(2) + tap(next) + KeyStep.Pause(120) + hi), out.batches)
    }
}
