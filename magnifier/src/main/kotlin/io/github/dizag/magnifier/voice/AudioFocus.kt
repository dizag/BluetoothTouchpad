package io.github.dizag.magnifier.voice

/** The right to be the one that is heard on the phone, for a short time. */
interface AudioFocus {
    /** False when the phone does not give it now. [onLost] comes later, on the main thread, never after [giveBack]. */
    fun take(onLost: () -> Unit): Boolean

    /** What was heard before goes on. */
    fun giveBack()
}
