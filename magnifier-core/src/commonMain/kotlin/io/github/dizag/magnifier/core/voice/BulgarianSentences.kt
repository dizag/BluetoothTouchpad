package io.github.dizag.magnifier.core.voice

/** The network that knows the stress of the Bulgarian words. */
fun interface StressNetwork {
    /** How well each vowel suits: a row for each word, as long as [StressBatch.vowelCount]. */
    fun scores(batch: StressBatch): FloatArray
}

/** The networks that make sound. */
fun interface SoundNetwork {
    /**
     * @param ids the sounds, by number
     * @param align makes of the durations that the network gives the sounds what [SoundShape.alignment] describes
     */
    fun wave(ids: LongArray, align: (durations: FloatArray) -> FloatArray): FloatArray
}

/**
 * The whole way from a Bulgarian text to sound, around the networks.
 *
 * @param rewrite what the text becomes before anything else is done with it
 */
class BulgarianSentences(
    private val stress: StressNetwork,
    private val sound: SoundNetwork,
    private val data: VoiceData,
    private val rewrite: (String) -> String = { it },
) : SentenceVoice {
    private val input = StressInput(data)
    private val phonemes = BulgarianPhonemes(data)

    override fun pieces(text: String): List<SpeechPiece> {
        val asked = input.prepare(longNumbers.apply(rewrite(text)))
        return SpeechPieces.of(asked.apply(asked.batches.map { it?.let(::choices) }))
    }

    override fun sound(piece: SpeechPiece): FloatArray {
        val ids = phonemes.ids(piece.text)
        val wave = sound.wave(ids) { SoundShape.alignment(SoundShape.frames(it, ids, data.symbols)) }
        return SoundShape.finish(wave, piece.pauseAfter)
    }

    private fun choices(batch: StressBatch): IntArray {
        val scores = stress.scores(batch)
        return IntArray(batch.wordCount) { word ->
            val row = word * batch.vowelCount
            (0 until batch.vowelCount).maxBy { scores[row + it] }
        }
    }
}
