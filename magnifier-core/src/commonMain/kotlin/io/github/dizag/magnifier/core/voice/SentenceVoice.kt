package io.github.dizag.magnifier.core.voice

/** Says a text in parts, so that the first can be heard while the next is being made. */
interface SentenceVoice {
    fun pieces(text: String): List<SpeechPiece>

    /** The [piece] as sound of [SoundShape.RATE], with the pause at its end. */
    fun sound(piece: SpeechPiece): FloatArray
}
