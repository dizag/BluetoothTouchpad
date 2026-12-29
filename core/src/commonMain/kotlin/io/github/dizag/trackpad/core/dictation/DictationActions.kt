package io.github.dizag.trackpad.core.dictation

/** What the owner can do about dictation. */
interface DictationActions {
    /** The talk button went down. */
    fun press()

    fun release()

    /** Takes the last dictation back. */
    fun undo()

    /** Types the last dictation again in the other language. */
    fun retype()
}
