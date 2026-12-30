package io.github.dizag.magnifier.core.voice

private const val START = 0L

/** The input of the voice model for a text with marks of stress. */
class BulgarianPhonemes(data: VoiceData) {
    private val voice = SoundVoice(data)
    private val numbers = data.symbols.withIndex().associate { (number, symbol) -> symbol to number.toLong() }

    /** The numbers of the sounds after [START]. What the model has no number for is left out. */
    fun ids(stressed: String): LongArray {
        val sounds = voice.soundsOf(stressed).replace('-', ' ')
        return (listOf(START) + sounds.mapNotNull { numbers[it.toString()] }).toLongArray()
    }
}
