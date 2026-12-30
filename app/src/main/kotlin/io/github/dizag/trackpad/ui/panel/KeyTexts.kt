package io.github.dizag.trackpad.ui.panel

import io.github.dizag.trackpad.R

/** The texts of a key that stands on more than one panel, so that it is written and read the same on each. */
internal enum class KeyTexts(val label: Int, val description: Int) {
    BACKSPACE(R.string.key_backspace, R.string.key_backspace_description),
    DELETE(R.string.key_delete, R.string.key_delete_description),
}
