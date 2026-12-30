package io.github.dizag.trackpad

import io.github.dizag.trackpad.core.Scheduler
import io.github.dizag.trackpad.core.output.HeldKeys
import io.github.dizag.trackpad.core.output.HeldKeysWhileConnected
import io.github.dizag.trackpad.core.output.KeyOut
import io.github.dizag.trackpad.core.panel.ClipboardCommand
import io.github.dizag.trackpad.core.panel.ClipboardKeys
import io.github.dizag.trackpad.core.panel.LetGoFirstKeyOut
import io.github.dizag.trackpad.core.panel.LettersKeys
import io.github.dizag.trackpad.core.panel.OneKeyMods
import io.github.dizag.trackpad.core.panel.PanelHold
import io.github.dizag.trackpad.core.panel.PanelInput
import io.github.dizag.trackpad.core.panel.PanelKey
import io.github.dizag.trackpad.core.panel.PanelKeys
import io.github.dizag.trackpad.core.panel.PanelMod
import io.github.dizag.trackpad.core.panel.StickyMods
import io.github.dizag.trackpad.core.panel.TextChange
import io.github.dizag.trackpad.core.profile.ComputerProfile
import io.github.dizag.trackpad.core.profile.wordModInForce
import io.github.dizag.trackpad.ui.panel.LettersActions
import io.github.dizag.trackpad.ui.panel.PanelActions
import io.github.dizag.trackpad.ui.panel.PanelLeaving

/**
 * The parts behind the panels of keys put together. The callbacks are called on the
 * core thread, and only when something happens, so their targets may be made after this.
 */
class Panels(
    queue: TaskQueue,
    held: HeldKeys,
    scheduler: Scheduler,
    /** Whether there is a computer to press anything on. */
    connected: () -> Boolean,
    profile: () -> ComputerProfile,
    /** What a press does to the text on the computer. */
    onText: (TextChange) -> Unit,
    leave: () -> Unit,
    onLit: (Set<PanelMod>) -> Unit,
    /** Hears the bits of the modifiers of the letters that are on. */
    onLettersLit: (Int) -> Unit,
    /** A key or a modifier was pressed, and the press was taken. */
    onPressed: () -> Unit,
) {
    private val whileConnected = HeldKeysWhileConnected(held, connected)
    private val mods = StickyMods(whileConnected, { profile().wordModInForce() }, onLit)
    private val keys = PanelKeys(whileConnected, scheduler, profile, onText)
    private val clipboard = ClipboardKeys(
        whileConnected,
        hold = {
            keys.letGo()
            mods.letGo()
        },
        os = { profile().os },
        onCaretMoved = { onText(TextChange.CARET_MOVED) },
    )
    private val onCore: PanelActions = OnCore(keys, mods, clipboard, onPressed)
    private val lettersMods = OneKeyMods(whileConnected, onLettersLit)
    private val letters = LettersKeys(whileConnected, scheduler, lettersMods, onText)
    private val lettersOnCore: LettersActions = LettersOnCore(letters, lettersMods, onPressed)

    /** For the session. */
    val forSession: PanelInput = PanelInput {
        mods.clear()
        keys.clear()
        lettersMods.clear()
        letters.clear()
    }

    /** Everything that the panels have down on the computer. Core thread. */
    val hold = PanelHold {
        keys.letGo()
        mods.letGo()
        letters.letGo()
        lettersMods.letGo()
    }

    /** The arrows and the numbers, for the screen's thread. */
    val actions: PanelActions = CorePanelActions(queue) { onCore }

    /** For the screen's thread. */
    val leaving = PanelLeaving { queue.post(leave) }

    /** The letters, for the screen's thread. */
    val lettersActions: LettersActions = CoreLettersActions(queue) { lettersOnCore }

    /** The profile in force is another one. Called on the core thread. */
    fun wordModChanged() = mods.wordModChanged()

    /**
     * [out] for typing that no modifier that is on gets into. That [hold] was let go of when the
     * recording started is not enough: one may be turned on while the words are recognised, and
     * undoing, retyping, Enter and the test text have no recording.
     */
    fun typingOut(out: KeyOut): KeyOut = LetGoFirstKeyOut(out) {
        mods.letGo()
        lettersMods.letGo()
    }

    private class OnCore(
        private val keys: PanelKeys,
        private val mods: StickyMods,
        private val clipboard: ClipboardKeys,
        private val onPressed: () -> Unit,
    ) : PanelActions {
        override fun keyDown(k: PanelKey) {
            // With Shift, Windows and Linux would cut the selected text and lose what was copied.
            if (k == PanelKey.DELETE) mods.letGo()
            if (keys.press(k)) onPressed()
        }

        override fun keyUp(k: PanelKey) = keys.release(k)

        override fun toggle(m: PanelMod) {
            if (mods.toggle(m)) onPressed()
        }

        override fun clipboard(c: ClipboardCommand) {
            if (clipboard.press(c)) onPressed()
        }
    }

    private class LettersOnCore(
        private val keys: LettersKeys,
        private val mods: OneKeyMods,
        private val onPressed: () -> Unit,
    ) : LettersActions {
        override fun keyDown(k: Int) {
            if (keys.press(k)) onPressed()
        }

        override fun keyUp(k: Int) = keys.release(k)

        override fun modDown(mod: Int) {
            if (mods.press(mod)) onPressed()
        }

        override fun modUp(mod: Int) = mods.release(mod)

        override fun modCancelled(mod: Int) = mods.cancel(mod)
    }
}
