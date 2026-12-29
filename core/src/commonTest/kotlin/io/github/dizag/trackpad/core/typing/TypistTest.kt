package io.github.dizag.trackpad.core.typing

import io.github.dizag.trackpad.core.hid.HostId
import io.github.dizag.trackpad.core.hid.KeyStroke
import io.github.dizag.trackpad.core.hid.Keys
import io.github.dizag.trackpad.core.hid.Mods
import io.github.dizag.trackpad.core.layout.Layouts
import io.github.dizag.trackpad.core.output.KeyOut
import io.github.dizag.trackpad.core.output.KeyStep
import io.github.dizag.trackpad.core.profile.ComputerProfile
import io.github.dizag.trackpad.core.profile.HostOs
import io.github.dizag.trackpad.core.settings.Settings
import io.github.dizag.trackpad.core.typing.Language.BULGARIAN
import io.github.dizag.trackpad.core.typing.Language.OTHER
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

    /** With [atOnce] a batch is over before submit returns, otherwise when [finish] says. */
    private var atOnce = true
    private val batches = mutableListOf<List<KeyStep>>()
    private val pending = ArrayDeque<(Boolean) -> Unit>()
    private val out = object : KeyOut {
        override fun submit(batch: List<KeyStep>, onDone: (completed: Boolean) -> Unit) {
            batches += batch
            if (atOnce) onDone(true) else pending += onDone
        }
    }
    private val typist = Typist(
        out,
        { profile },
        {
            saved += it
            profile = profile.copy(current = it)
        },
        { caps },
        { settings.newLineStroke() },
    )
    private val results = mutableListOf<Pair<String, TypeResult>>()

    private fun type(text: String) = typist.type(text) { results += text to it }

    private fun finish(completed: Boolean = true) = pending.removeFirst()(completed)

    private fun tap(s: KeyStroke) = KeyStep.Tap(s)

    private fun letters(text: String, capsLock: Boolean = false) =
        Layouts.get(profile.layout).encode(text, capsLock).strokes.map(::tap)

    private fun switched(text: String) = listOf(tap(next), KeyStep.Pause(120)) + letters(text) + tap(next)

    private fun backspaces(n: Int) = List(n) { tap(KeyStroke(Keys.BACKSPACE)) }

    @Test
    fun itIsIdleOnlyWithNothingToType() {
        atOnce = false
        assertTrue(typist.isIdle)
        type("да")
        assertFalse(typist.isIdle)
        finish()
        assertTrue(typist.isIdle)
    }

    @Test
    fun togglesAroundText() {
        type("да")
        assertEquals(listOf(switched("да")), batches.toList())
        assertEquals(listOf("да" to TypeResult(true, "")), results.toList())
        assertEquals(emptyList(), saved)
    }

    @Test
    fun bulgarianAsUsualNeverSwitches() {
        profile = profile.copy(usual = BULGARIAN, current = BULGARIAN)
        type("да")
        assertEquals(listOf(letters("да")), batches.toList())
    }

    @Test
    fun manualNeverSwitches() {
        profile = profile.copy(switch = LanguageSwitch.Manual)
        type("да")
        assertTrue(typist.retypeInOtherLanguage())
        assertEquals(listOf(letters("да"), backspaces(2) + letters("да")), batches.toList())
        assertEquals(emptyList(), saved)
    }

    @Test
    fun directUsesItsOwnBack() {
        profile = profile.copy(switch = LanguageSwitch.Direct(toBg, back))
        type("да")
        assertEquals(
            listOf(listOf(tap(toBg), KeyStep.Pause(120)) + letters("да") + tap(back)),
            batches.toList(),
        )
    }

    @Test
    fun directWithoutBackStays() {
        profile = profile.copy(switch = LanguageSwitch.Direct(toBg, null))
        type("да")
        assertEquals(listOf(listOf(tap(toBg), KeyStep.Pause(120)) + letters("да")), batches.toList())
        assertEquals(listOf(BULGARIAN), saved.toList())
    }

    @Test
    fun undoDeletesExactly() {
        type(" две")
        batches.clear()
        assertTrue(typist.undo())
        assertEquals(listOf(backspaces(4)), batches.toList())
        assertFalse(typist.undo())
        assertFalse(typist.retypeInOtherLanguage())
    }

    @Test
    fun undoIgnoresSkipped() {
        type("а€б")
        assertEquals("€", results.single().second.skipped)
        batches.clear()
        typist.undo()
        assertEquals(listOf(backspaces(2)), batches.toList())
    }

    @Test
    fun retypeFlipsTheGuess() {
        type("да")
        batches.clear()
        assertTrue(typist.retypeInOtherLanguage())
        assertEquals(listOf(backspaces(2) + letters("да") + tap(next)), batches.toList())
        assertEquals(emptyList(), saved)
    }

    @Test
    fun theRetypedTextCanBeUndone() {
        type("да")
        typist.retypeInOtherLanguage()
        batches.clear()
        assertTrue(typist.undo())
        assertEquals(listOf(backspaces(2)), batches.toList())
    }

    @Test
    fun caretMovedDisablesUndo() {
        type("да")
        typist.caretMoved()
        assertFalse(typist.undo())
        assertFalse(typist.retypeInOtherLanguage())
    }

    @Test
    fun interruptedTypingCannotBeUndone() {
        atOnce = false
        profile = profile.copy(switch = LanguageSwitch.Direct(toBg, null))
        type("да")
        finish(completed = false)
        assertEquals(TypeResult(false, ""), results.single().second)
        assertFalse(typist.undo())
        assertEquals(emptyList(), saved)
    }

    @Test
    fun capsLockAsSwitchKeepsShift() {
        profile = profile.copy(switch = LanguageSwitch.Toggle(KeyStroke(Keys.CAPS_LOCK)))
        caps = true
        type("Аа")
        val strokes = batches.single().filterIsInstance<KeyStep.Tap>().map { it.stroke }
        assertEquals(listOf(Mods.SHIFT, 0), strokes.subList(1, 3).map { it.mods })
    }

    @Test
    fun capsLockTurnsShiftOver() {
        caps = true
        type("Аа")
        val caseStrokes = batches.single().subList(2, 4)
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
            batches.toList(),
        )
        batches.clear()
        typist.undo()
        assertEquals(listOf(backspaces(1)), batches.toList())
    }

    @Test
    fun nothingToTypeSwitchesNothingAndKeepsTheLastDictation() {
        type("да")
        batches.clear()
        type("")
        type("€£")
        assertEquals(emptyList(), batches.toList())
        assertEquals(
            listOf("" to TypeResult(true, ""), "€£" to TypeResult(true, "€£")),
            results.drop(1),
        )
        assertTrue(typist.undo())
    }

    @Test
    fun aWaitingTextIsPlannedInItsTurnWithTheProfileOfThatMoment() {
        atOnce = false
        type("да")
        type("не")
        assertEquals(1, batches.size)
        profile = profile.copy(switch = LanguageSwitch.Manual)
        finish()
        assertEquals(letters("не"), batches.last())
        finish()
        assertEquals(listOf("да", "не"), results.map { it.first })
    }

    @Test
    fun nothingCanBeUndoneWhileTypingOrWaiting() {
        type("да")
        atOnce = false
        type("не")
        assertFalse(typist.undo())
        assertFalse(typist.retypeInOtherLanguage())
        finish()
        assertTrue(typist.undo())
        type("те")
        assertFalse(typist.undo())
    }

    @Test
    fun aTextTypedDuringAnUndoWaits() {
        type("да")
        atOnce = false
        typist.undo()
        type("не")
        assertEquals(2, batches.size)
        finish()
        assertEquals(switched("не"), batches.last())
    }

    @Test
    fun anInterruptionDropsEverythingWaitingAndReportsEachOnce() {
        atOnce = false
        type("да")
        type("не")
        type("те")
        finish(completed = false)
        assertEquals(1, batches.size)
        assertEquals(listOf("да", "не", "те"), results.map { it.first })
        assertTrue(results.none { it.second.completed })
    }

    @Test
    fun typingFromInsideOnDone() {
        profile = profile.copy(switch = LanguageSwitch.Manual)
        typist.type("да") {
            assertTrue(it.completed)
            type("не")
        }
        assertEquals(listOf(letters("да"), letters("не")), batches.toList())
        assertEquals(listOf("не"), results.map { it.first })
        batches.clear()
        typist.undo()
        assertEquals(listOf(backspaces(2)), batches.toList())
    }

    @Test
    fun aCaretMoveWhileTypingStillTypesButCannotBeUndone() {
        atOnce = false
        type("да")
        typist.caretMoved()
        finish()
        assertTrue(results.single().second.completed)
        assertFalse(typist.undo())
    }

    @Test
    fun typingElsewhereDisablesUndoAndRetype() {
        type("да")
        typist.typedOutside()
        assertFalse(typist.undo())
        assertFalse(typist.retypeInOtherLanguage())
    }
}
