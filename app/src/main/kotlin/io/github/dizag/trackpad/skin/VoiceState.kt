package io.github.dizag.trackpad.skin

/** Everything the parts of the voice show, from [sound]. On the skin's thread. */
class VoiceState(private val sound: LatestSound, config: SkinConfig) {
    val bands = VoiceBands(config)
    val trace = VoiceTrace(config)
    val turn = VoiceTurn(config)

    /** How long the recording has been going on, by the clock; once it has ended, how long it was seen to. */
    var seconds = 0f
        private set

    private var last: Recorded? = null

    fun step(frameSeconds: Float) {
        // Asked once, as another recording may start at any moment.
        val recorded = sound.recorded
        if (recorded !== last) turnTo(recorded)
        if (recorded != null) hear(recorded)
        bands.step(frameSeconds)
        trace.step(frameSeconds)
        turn.step(bands.level, turning = recorded != null, frameSeconds)
    }

    /** The bars fall silent; the trace stays until there is a new recording to show. */
    private fun turnTo(recorded: Recorded?) {
        last = recorded
        bands.silence()
        if (recorded != null) trace.clear()
    }

    private fun hear(recorded: Recorded) {
        seconds = recorded.seconds
        val piece = sound.take(recorded) ?: return
        bands.hear(piece)
        trace.hear(seconds.toInt(), bands.loudness)
    }
}
