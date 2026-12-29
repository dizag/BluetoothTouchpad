package io.github.dizag.trackpad.core.dictation

import io.github.dizag.trackpad.core.typing.SpokenLanguage

/** What the owner can do about dictation. */
interface DictationActions {
    /** The talk button of [spoken] went down. */
    fun press(spoken: SpokenLanguage)

    fun release(spoken: SpokenLanguage)

    /** The hold was interrupted: what was said during it is thrown away. */
    fun cancel(spoken: SpokenLanguage)

    /** Presses Enter, after everything said so far. */
    fun enter()

    /** Takes the last dictation back. */
    fun undo()

    /** Types the last dictation again in the other language. */
    fun retype()
}
