package io.github.dizag.trackpad.core

/** Hears that the caret on the computer may no longer be where the last text ended. */
fun interface CaretListener {
    fun caretMoved()
}
