package io.github.dizag.magnifier.voice

/** Where the sound leaves the app. */
fun interface SoundSink {
    /**
     * Plays [samples] and returns when they are heard, or soon after [isWanted] says no, with silence at once. Throws
     * when the phone cannot play.
     */
    fun play(samples: FloatArray, isWanted: () -> Boolean)
}
