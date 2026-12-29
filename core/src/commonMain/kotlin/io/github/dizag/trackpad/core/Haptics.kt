package io.github.dizag.trackpad.core

/** What the phone says by vibrating. */
enum class Buzz { HOLD, LISTENING, NOTHING_HEARD, NO_LINK, KEY }

/** Vibration. [play] returns at once. */
interface Haptics {
    fun play(b: Buzz)
}
