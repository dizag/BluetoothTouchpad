package io.github.dizag.magnifier.voice

/** Plays sound that is ready, one piece at a time. All calls and answers are on the main thread. */
interface PcmPlayer {
    /**
     * Plays [samples] of `SoundShape.RATE`, mono. [onEnd] comes once, later, unless [stop] is called before it. Between
     * the pieces of one speech the player may keep what it needs from the phone, until [stop].
     */
    fun play(samples: FloatArray, onEnd: (PlayEnd) -> Unit)

    /** Silence at once. The next piece is of another speech. */
    fun stop()
}

/** INTERRUPTED: something else on the phone, a call for example, needs the sound. */
enum class PlayEnd { PLAYED, INTERRUPTED, FAILED }
