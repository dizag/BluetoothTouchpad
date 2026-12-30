package io.github.dizag.trackpad.core.typing

import io.github.dizag.trackpad.core.hid.KeyStroke
import io.github.dizag.trackpad.core.hid.Keys
import io.github.dizag.trackpad.core.hid.Mods
import io.github.dizag.trackpad.core.layout.LayoutId
import io.github.dizag.trackpad.core.layout.Layouts
import io.github.dizag.trackpad.core.output.KeyOut
import io.github.dizag.trackpad.core.output.KeyStep
import io.github.dizag.trackpad.core.profile.LanguageSwitch
import io.github.dizag.trackpad.core.profile.takesCapsLock

/**
 * Types a sample with one layout, numbered, so that the user can point at the one that came out
 * right. The computer is left in the language it is in: the user has switched it to Bulgarian.
 */
class LayoutProbe(
    private val out: KeyOut,
    private val capsLock: () -> Boolean,
    private val switch: () -> LanguageSwitch,
) {
    fun type(id: LayoutId, onDone: (completed: Boolean) -> Unit = {}) {
        val number = VARIANTS.indexOf(id) + 1
        val capitals = capsLock() && !switch().takesCapsLock()
        val strokes = Layouts.get(id).encode("$number ${Layouts.PROBE}", capitals).strokes +
            // A new line that sends nothing in a chat, whatever the setting for dictation says.
            KeyStroke(Keys.ENTER, Mods.SHIFT)
        out.submit(strokes.map { KeyStep.Tap(it) }, onDone = onDone)
    }

    companion object {
        /** In the order of their numbers, which is the order the layouts are offered in. */
        val VARIANTS = listOf(LayoutId.PHONETIC_TRADITIONAL, LayoutId.PHONETIC_NEW, LayoutId.BDS)
    }
}
