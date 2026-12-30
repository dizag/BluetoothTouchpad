package io.github.dizag.trackpad

import io.github.dizag.trackpad.core.hid.HostId
import io.github.dizag.trackpad.core.hid.Keys
import io.github.dizag.trackpad.core.hid.Mods
import io.github.dizag.trackpad.core.output.HeldKeys
import io.github.dizag.trackpad.core.output.KeyOut
import io.github.dizag.trackpad.core.output.KeyStep
import io.github.dizag.trackpad.core.panel.ClipboardCommand
import io.github.dizag.trackpad.core.panel.PanelKey
import io.github.dizag.trackpad.core.panel.PanelMod
import io.github.dizag.trackpad.core.profile.ComputerProfile
import io.github.dizag.trackpad.core.profile.HostOs
import kotlin.test.Test
import kotlin.test.assertEquals

class PanelsTest {
    private val queue = ManualQueue()
    private val sent = mutableListOf<String>()
    private var taken = true
    private val held = object : HeldKeys {
        override fun takesPresses() = taken

        override fun key(usage: Int, down: Boolean, withMods: Int): Boolean {
            sent.add("key $usage $down")
            return taken
        }

        override fun mod(mod: Int, down: Boolean): Boolean {
            sent.add("mod $mod $down")
            return taken
        }
    }
    private val heard = mutableListOf<String>()
    private var presses = 0
    private var lit = emptySet<PanelMod>()
    private var os = HostOs.WINDOWS
    private var connected = true
    private val panels = Panels(
        queue,
        held,
        connected = { connected },
        profile = { ComputerProfile(HostId("01"), "PC", os) },
        onCaretMoved = { heard.add("caret") },
        onTyped = { heard.add("typed") },
        leave = { heard.add("leave") },
        onLit = { lit = it },
        onPressed = { presses++ },
    )

    private fun onCore(say: () -> Unit) {
        say()
        queue.runAll()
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
            listOf("key ${Keys.LEFT_ARROW} true", "key ${Keys.LEFT_ARROW} false", "key ${Keys.D1} true"),
            sent,
        )
        assertEquals(listOf("caret", "typed"), heard)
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
        assertEquals(listOf("mod ${Mods.SHIFT} false", "key ${Keys.C} true", "key ${Keys.C} false"), sent)
        assertEquals(emptySet(), lit)
        assertEquals(emptyList<String>(), heard)
        onCore { panels.actions.clipboard(ClipboardCommand.PASTE) }
        assertEquals(listOf("key ${Keys.V} true", "key ${Keys.V} false"), sent.drop(3))
        assertEquals(listOf("caret"), heard)
        assertEquals(3, presses)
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
        assertEquals(emptyList<String>(), heard)
    }

    /** Everything the two panels can press, one after another. */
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
        assertEquals(emptyList<String>(), heard)
        assertEquals(emptySet(), lit)
        assertEquals(0, presses)
        connected = true
        pressEverything()
        assertEquals(listOf("caret", "typed", "caret"), heard)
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
        assertEquals(listOf("key ${Keys.UP_ARROW} false", "mod ${Mods.SHIFT} false"), sent)
        assertEquals(emptySet(), lit)
    }

    @Test
    fun copyingLetsGoOfTheArrowUnderAnotherFingerThenOfShift() {
        pressShift()
        onCore { panels.actions.keyDown(PanelKey.LEFT) }
        sent.clear()
        onCore { panels.actions.clipboard(ClipboardCommand.COPY) }
        onCore { panels.actions.keyUp(PanelKey.LEFT) }
        assertEquals(
            listOf(
                "key ${Keys.LEFT_ARROW} false",
                "mod ${Mods.SHIFT} false",
                "key ${Keys.C} true",
                "key ${Keys.C} false",
            ),
            sent,
        )
    }

    @Test
    fun typingTurnsShiftOff() {
        pressShift()
        assertEquals(setOf(PanelMod.SHIFT), lit)
        val out = object : KeyOut {
            override fun submit(
                batch: List<KeyStep>,
                onSent: (steps: Int) -> Unit,
                onDone: (completed: Boolean) -> Unit,
            ) {
                sent.add("typing")
            }
        }
        sent.clear()
        panels.typingOut(out).submit(emptyList())
        assertEquals(listOf("mod ${Mods.SHIFT} false", "typing"), sent)
        assertEquals(emptySet(), lit)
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
        panels.actions.left()
        panels.actions.keyDown(PanelKey.UP)
        assertEquals(emptyList<String>(), heard)
        queue.runAll()
        assertEquals(listOf("leave", "caret"), heard)
    }
}
