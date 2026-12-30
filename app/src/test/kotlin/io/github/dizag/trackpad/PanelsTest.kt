package io.github.dizag.trackpad

import io.github.dizag.shared.ManualQueue
import io.github.dizag.trackpad.core.hid.HostId
import io.github.dizag.trackpad.core.Cancellable
import io.github.dizag.trackpad.core.Scheduler
import io.github.dizag.trackpad.core.hid.KeyStroke
import io.github.dizag.trackpad.core.hid.Keys
import io.github.dizag.trackpad.core.hid.Mods
import io.github.dizag.trackpad.core.output.HeldKeys
import io.github.dizag.trackpad.core.output.KeyOut
import io.github.dizag.trackpad.core.output.KeyStep
import io.github.dizag.trackpad.core.panel.ClipboardCommand
import io.github.dizag.trackpad.core.panel.PanelKey
import io.github.dizag.trackpad.core.panel.PanelMod
import io.github.dizag.trackpad.core.panel.TextChange
import io.github.dizag.trackpad.core.panel.TextChange.CARET_MOVED
import io.github.dizag.trackpad.core.panel.TextChange.SPACED
import io.github.dizag.trackpad.core.panel.TextChange.TYPED
import io.github.dizag.trackpad.core.profile.ComputerProfile
import io.github.dizag.trackpad.core.profile.HostOs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class PanelsTest {
    private val queue = ManualQueue()
    private val sent = mutableListOf<String>()
    private var taken = true
    private val held = object : HeldKeys {
        override fun takesPresses() = taken

        override fun tap(stroke: KeyStroke): Boolean {
            sent.add("tap ${stroke.usage}" + if (stroke.mods == 0) "" else " with ${stroke.mods}")
            return taken
        }

        override fun mod(mod: Int, down: Boolean): Boolean {
            sent.add("mod $mod $down")
            return taken
        }
    }

    /** What waits to be repeated. */
    private val repeating = mutableListOf<() -> Unit>()

    /** Time does not pass here: what is held for long is a matter of the keys themselves. */
    private val still = object : Scheduler {
        override fun nowMs() = 0L

        override fun at(timeMs: Long, block: () -> Unit): Cancellable {
            repeating.add(block)
            return Cancellable { repeating.remove(block) }
        }
    }
    private val heard = mutableListOf<TextChange>()
    private var left = 0
    private var presses = 0
    private var lit = emptySet<PanelMod>()
    private var lettersLit = 0
    private var os = HostOs.WINDOWS
    private var connected = true
    private val panels = Panels(
        queue,
        held,
        still,
        connected = { connected },
        profile = { ComputerProfile(HostId("01"), "PC", os) },
        onText = heard::add,
        leave = { left++ },
        onLit = { lit = it },
        onLettersLit = { lettersLit = it },
        onPressed = { presses++ },
    )

    private fun onCore(say: () -> Unit) {
        say()
        queue.runAll()
    }

    private fun type() {
        val out = object : KeyOut {
            override fun submit(
                batch: List<KeyStep>,
                onSent: (steps: Int) -> Unit,
                onDone: (completed: Boolean) -> Unit,
            ) {
                sent.add("typing")
            }
        }
        panels.typingOut(out).submit(emptyList())
    }

    private fun pressShift() = onCore { panels.actions.toggle(PanelMod.SHIFT) }

    @Test
    fun theWordModifierIsTheComputers() {
        onCore { panels.actions.toggle(PanelMod.WORD) }
        assertEquals(listOf("mod ${Mods.CTRL} true"), sent)
        assertEquals(setOf(PanelMod.WORD), lit)
    }

    @Test
    fun aKeyIsPressedAndSaysWhatItDoesToTheText() {
        onCore { panels.actions.keyDown(PanelKey.LEFT) }
        onCore { panels.actions.keyUp(PanelKey.LEFT) }
        onCore { panels.actions.keyDown(PanelKey.N1) }
        assertEquals(
            listOf("tap ${Keys.LEFT_ARROW}", "tap ${Keys.D1}"),
            sent,
        )
        assertEquals(listOf(CARET_MOVED, TYPED), heard)
    }

    @Test
    fun aKeyLeavesShiftOn() {
        pressShift()
        for (key in listOf(PanelKey.LEFT, PanelKey.N1)) {
            onCore { panels.actions.keyDown(key) }
            onCore { panels.actions.keyUp(key) }
            assertEquals(setOf(PanelMod.SHIFT), lit, "$key")
        }
    }

    @Test
    fun copyAndPasteTurnShiftOffAndSendTheComputersShortcut() {
        pressShift()
        sent.clear()
        onCore { panels.actions.clipboard(ClipboardCommand.COPY) }
        assertEquals(
            listOf("mod ${Mods.SHIFT} false", "tap ${Keys.C} with ${Mods.CTRL}"),
            sent,
        )
        assertEquals(emptySet(), lit)
        assertEquals(emptyList(), heard)
        onCore { panels.actions.clipboard(ClipboardCommand.PASTE) }
        assertEquals(listOf("tap ${Keys.V} with ${Mods.CTRL}"), sent.drop(2))
        assertEquals(listOf(CARET_MOVED), heard)
        assertEquals(3, presses)
    }

    /** With Shift, Windows and Linux would cut the selected text and lose what was copied. */
    @Test
    fun deletingTurnsTheModifiersOffFirst() {
        pressShift()
        onCore { panels.actions.toggle(PanelMod.WORD) }
        sent.clear()
        onCore { panels.actions.keyDown(PanelKey.DELETE) }
        assertEquals(
            listOf("mod ${Mods.SHIFT} false", "mod ${Mods.CTRL} false", "tap ${Keys.DELETE}"),
            sent,
        )
        assertEquals(emptySet(), lit)
        assertEquals(3, presses)
    }

    @Test
    fun aSwitchEndsTheRepeatingOfDeleteButNotOfAnArrow() {
        for ((key, left) in listOf(PanelKey.DELETE to 0, PanelKey.LEFT to 1)) {
            onCore { panels.actions.keyDown(key) }
            assertEquals(1, repeating.size, "$key")
            pressShift()
            assertEquals(left, repeating.size, "$key")
            onCore { panels.actions.keyUp(key) }
            pressShift()
        }
    }

    @Test
    fun aModifierOfTheLettersThatLeavesEndsTheRepeatingOfItsKey() {
        for (leave in listOf(panels.lettersActions::modUp, panels.lettersActions::modCancelled)) {
            onCore { panels.lettersActions.modDown(Mods.SHIFT) }
            onCore { panels.lettersActions.keyDown(Keys.A) }
            assertEquals(1, repeating.size)
            onCore { leave(Mods.SHIFT) }
            assertEquals(0, repeating.size)
            onCore { panels.lettersActions.keyUp(Keys.A) }
        }
    }

    @Test
    fun aTakenPressIsToldOnceAndOnlyOnTheQueue() {
        panels.actions.keyDown(PanelKey.LEFT)
        assertEquals(0, presses)
        queue.runAll()
        assertEquals(1, presses)
        onCore { panels.actions.keyUp(PanelKey.LEFT) }
        assertEquals(1, presses)
        pressShift()
        assertEquals(2, presses)
        // The second press turns it off, and is felt too.
        pressShift()
        assertEquals(3, presses)
    }

    @Test
    fun aRefusedPressIsNotTold() {
        taken = false
        onCore { panels.actions.keyDown(PanelKey.LEFT) }
        onCore { panels.actions.toggle(PanelMod.SHIFT) }
        onCore { panels.actions.clipboard(ClipboardCommand.PASTE) }
        assertEquals(0, presses)
        assertEquals(emptySet(), lit)
        assertEquals(emptyList(), heard)
    }

    /** Everything the arrows and the numbers can press, one after another. */
    private fun pressEverything() {
        onCore { panels.actions.keyDown(PanelKey.LEFT) }
        onCore { panels.actions.keyDown(PanelKey.N1) }
        onCore { panels.actions.clipboard(ClipboardCommand.COPY) }
        onCore { panels.actions.clipboard(ClipboardCommand.PASTE) }
        pressShift()
    }

    @Test
    fun withNoComputerEveryPressIsRefused() {
        connected = false
        pressEverything()
        assertEquals(emptyList<String>(), sent)
        assertEquals(emptyList(), heard)
        assertEquals(emptySet(), lit)
        assertEquals(0, presses)
        connected = true
        pressEverything()
        assertEquals(listOf(CARET_MOVED, TYPED, CARET_MOVED), heard)
        assertEquals(setOf(PanelMod.SHIFT), lit)
        assertEquals(5, presses)
    }

    @Test
    fun whatIsDownIsStillLetGoOfWithNoComputer() {
        pressShift()
        onCore { panels.actions.keyDown(PanelKey.UP) }
        connected = false
        sent.clear()
        onCore { panels.actions.keyUp(PanelKey.UP) }
        pressShift()
        assertEquals(listOf("mod ${Mods.SHIFT} false"), sent)
        assertEquals(emptySet(), lit)
    }

    @Test
    fun copyingWithAnArrowUnderAnotherFingerLetsGoOfShift() {
        pressShift()
        onCore { panels.actions.keyDown(PanelKey.LEFT) }
        sent.clear()
        onCore { panels.actions.clipboard(ClipboardCommand.COPY) }
        onCore { panels.actions.keyUp(PanelKey.LEFT) }
        assertEquals(
            listOf(
                "mod ${Mods.SHIFT} false",
                "tap ${Keys.C} with ${Mods.CTRL}",
            ),
            sent,
        )
    }

    @Test
    fun typingTurnsShiftOff() {
        pressShift()
        assertEquals(setOf(PanelMod.SHIFT), lit)
        sent.clear()
        type()
        assertEquals(listOf("mod ${Mods.SHIFT} false", "typing"), sent)
        assertEquals(emptySet(), lit)
    }

    @Test
    fun everythingThePanelsHaveDownIsLetGoOf() {
        pressShift()
        onCore { panels.actions.keyDown(PanelKey.LEFT) }
        onCore { panels.lettersActions.keyDown(Keys.A) }
        tapLettersMod(Mods.GUI)
        sent.clear()
        panels.hold.letGo()
        assertTrue("mod ${Mods.SHIFT} false" in sent)
        assertEquals(emptySet(), lit)
        assertEquals(0, lettersLit)
        sent.clear()
        onCore { panels.actions.keyUp(PanelKey.LEFT) }
        onCore { panels.lettersActions.keyUp(Keys.A) }
        assertEquals(emptyList<String>(), sent)
    }

    @Test
    fun aWordModifierThatIsOnDoesNotOutliveItsComputer() {
        os = HostOs.MAC
        onCore { panels.actions.toggle(PanelMod.WORD) }
        sent.clear()
        os = HostOs.WINDOWS
        panels.wordModChanged()
        assertEquals(listOf("mod ${Mods.ALT} false"), sent)
        assertEquals(emptySet(), lit)
    }

    @Test
    fun theSessionClearsBothKinds() {
        pressShift()
        onCore { panels.actions.keyDown(PanelKey.UP) }
        panels.forSession.clear()
        assertEquals(emptySet(), lit)
        sent.clear()
        onCore { panels.actions.keyUp(PanelKey.UP) }
        assertEquals(emptyList<String>(), sent)
    }

    @Test
    fun leavingIsPassedOnInOrder() {
        panels.leaving.left()
        panels.actions.keyDown(PanelKey.UP)
        assertEquals(0, left)
        queue.runAll()
        assertEquals(1, left)
        assertEquals(listOf(CARET_MOVED), heard)
    }

    private fun tapLettersMod(mod: Int) = onCore {
        panels.lettersActions.modDown(mod)
        panels.lettersActions.modUp(mod)
    }

    @Test
    fun aLetterTakesTheModifierTappedBeforeItAndTellsWhatItDoes() {
        tapLettersMod(Mods.SHIFT)
        assertEquals(Mods.SHIFT, lettersLit)
        assertEquals(1, presses)
        onCore { panels.lettersActions.keyDown(Keys.A) }
        onCore { panels.lettersActions.keyUp(Keys.A) }
        onCore { panels.lettersActions.keyDown(Keys.SPACE) }
        assertEquals("tap ${Keys.A} with ${Mods.SHIFT}", sent.first { it.startsWith("tap") })
        assertEquals(0, lettersLit)
        assertEquals(listOf(TYPED, SPACED), heard)
        assertEquals(3, presses)
        // The arrows have modifiers of their own.
        assertEquals(emptySet(), lit)
    }

    @Test
    fun withNoComputerTheLettersAreRefusedToo() {
        connected = false
        tapLettersMod(Mods.SHIFT)
        onCore { panels.lettersActions.keyDown(Keys.A) }
        assertEquals(emptyList<String>(), sent)
        assertEquals(0, lettersLit)
        assertEquals(emptyList(), heard)
        assertEquals(0, presses)
    }

    @Test
    fun aModifierOfTheLettersWhoseTouchIsTakenAwayDoesNotStayOn() {
        onCore { panels.lettersActions.modDown(Mods.SHIFT) }
        onCore { panels.lettersActions.modCancelled(Mods.SHIFT) }
        assertEquals(0, lettersLit)
    }

    @Test
    fun typingTurnsTheModifiersOfTheLettersOff() {
        tapLettersMod(Mods.GUI)
        type()
        assertEquals(0, lettersLit)
        assertEquals("typing", sent.last())
    }

    @Test
    fun theSessionClearsTheLetters() {
        tapLettersMod(Mods.SHIFT)
        onCore { panels.lettersActions.keyDown(Keys.A) }
        tapLettersMod(Mods.CTRL)
        panels.forSession.clear()
        assertEquals(0, lettersLit)
        sent.clear()
        onCore { panels.lettersActions.keyUp(Keys.A) }
        assertEquals(emptyList<String>(), sent)
    }
}
