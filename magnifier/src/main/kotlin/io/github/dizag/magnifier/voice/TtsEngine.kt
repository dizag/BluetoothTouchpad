package io.github.dizag.magnifier.voice

/** A voice as the speech engine describes it. [language] is its ISO 639 code, of two or of three letters. */
data class OfferedVoice(
    val name: String,
    val language: String,
    val needsNetwork: Boolean,
    val installed: Boolean,
    /** More is better. */
    val quality: Int,
)

/** The speech engine of the phone, already started. */
interface TtsEngine {
    /** The most characters that [speak] takes at once. */
    val longest: Int

    /** Null when the engine does not answer, which says nothing about its voices. */
    fun voices(): List<OfferedVoice>?

    /** Says [text] after all that was given before; false if it is refused. News of it comes under [id]. */
    fun speak(text: String, voice: OfferedVoice, id: String): Boolean

    /** Silence at once; nothing given before is said. */
    fun stop()

    fun close()
}
