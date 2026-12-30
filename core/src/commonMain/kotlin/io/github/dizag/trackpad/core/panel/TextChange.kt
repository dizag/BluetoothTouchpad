package io.github.dizag.trackpad.core.panel

import io.github.dizag.trackpad.core.hid.KeyStroke
import io.github.dizag.trackpad.core.hid.Keys
import io.github.dizag.trackpad.core.hid.Mods

/** What a key does to the text before the caret on the computer. */
enum class TextChange {
    NONE,
    TYPED,

    /** A space was typed: the next text needs none of its own. */
    SPACED,

    /** The caret may be anywhere now. */
    CARET_MOVED,
}

fun KeyStroke.textChange(): TextChange = when {
    // A shortcut may paste, close or go elsewhere. Shift alone only makes a capital.
    mods and Mods.SHIFT.inv() != 0 -> TextChange.CARET_MOVED
    else -> when (usage) {
        Keys.UP_ARROW, Keys.DOWN_ARROW, Keys.LEFT_ARROW, Keys.RIGHT_ARROW,
        Keys.ENTER, Keys.TAB, Keys.ESCAPE,
        -> TextChange.CARET_MOVED
        Keys.SPACE -> TextChange.SPACED
        // Delete takes what is after the caret.
        Keys.CAPS_LOCK, Keys.DELETE -> TextChange.NONE
        else -> TextChange.TYPED
    }
}
