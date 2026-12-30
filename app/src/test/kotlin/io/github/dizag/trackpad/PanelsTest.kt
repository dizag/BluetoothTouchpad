package io.github.dizag.trackpad

import io.github.dizag.trackpad.core.Cancellable
import io.github.dizag.trackpad.core.Scheduler
import io.github.dizag.trackpad.core.hid.HostId
import io.github.dizag.trackpad.core.hid.Keys
import io.github.dizag.trackpad.core.hid.Mods
import io.github.dizag.trackpad.core.output.HeldKeys
import io.github.dizag.trackpad.core.output.KeyOut
import io.github.dizag.trackpad.core.output.KeyStep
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
    private val clock = object : Scheduler {
        var now = 0L

        override fun nowMs() = now

        override fun at(timeMs: Long, block: () -> Unit): Cancellable = error("No panel part waits")
    }
    private val heard = mutableListOf<String>()
    private var presses = 0
    private var lit = emptySet<PanelMod>()
    private var os = HostOs.WINDOWS
    private val panels = Panels(
        queue,
        clock,
        held,
        { ComputerProfile(HostId("01"), "PC", os) },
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

    private fun tapShift() {
        onCore { panels.actions.modDown(PanelMod.SHIFT) }
        onCore { panels.actions.modUp(PanelMod.SHIFT) }
    }

    @Test
    fun theWordModifierIsTheComputers() {
        onCore { panels.actions.modDown(PanelMod.WORD) }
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
    fun aKeyUsedWhileShiftIsUnderAFingerDoesNotLatchIt() {
        for (key in listOf(PanelKey.LEFT, PanelKey.N1)) {
            onCore { panels.actions.modDown(PanelMod.SHIFT) }
            onCore { panels.actions.keyDown(key) }
            onCore { panels.actions.keyUp(key) }
            onCore { panels.actions.modUp(PanelMod.SHIFT) }
            assertEquals(emptySet(), lit, "$key")
        }
    }

    @Test
    fun aRefusedKeyDoesNotCountAsUsed() {
        onCore { panels.actions.modDown(PanelMod.SHIFT) }
        taken = false
        onCore { panels.actions.keyDown(PanelKey.LEFT) }
        onCore { panels.actions.modUp(PanelMod.SHIFT) }
        assertEquals(setOf(PanelMod.SHIFT), lit)
        assertEquals(emptyList<String>(), heard)
    }

    @Test
    fun aTakenPressIsToldOnceAndOnlyOnTheQueue() {
        panels.actions.keyDown(PanelKey.LEFT)
        assertEquals(0, presses)
        queue.runAll()
        assertEquals(1, presses)
        onCore { panels.actions.keyUp(PanelKey.LEFT) }
        assertEquals(1, presses)
        tapShift()
        assertEquals(2, presses)
        // The second tap turns it off, and is felt too.
        tapShift()
        assertEquals(3, presses)
    }

    @Test
    fun aRefusedPressIsNotTold() {
        taken = false
        onCore { panels.actions.keyDown(PanelKey.LEFT) }
        onCore { panels.actions.modDown(PanelMod.SHIFT) }
        assertEquals(0, presses)
    }

    @Test
    fun typingTakesTheLatchOff() {
        tapShift()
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
    fun aLatchedWordModifierDoesNotOutliveItsComputer() {
        os = HostOs.MAC
        onCore { panels.actions.modDown(PanelMod.WORD) }
        onCore { panels.actions.modUp(PanelMod.WORD) }
        sent.clear()
        os = HostOs.WINDOWS
        panels.wordModChanged()
        assertEquals(listOf("mod ${Mods.ALT} false"), sent)
        assertEquals(emptySet(), lit)
    }

    @Test
    fun theSessionClearsBothKinds() {
        tapShift()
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
