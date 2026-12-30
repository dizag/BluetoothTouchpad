package io.github.dizag.magnifier.core.voice

/** @property pauseAfter in seconds */
data class SpeechPiece(val text: String, val pauseAfter: Float)

private const val SHORTEST = 20
private const val USUAL_PAUSE = 0.65f
private val pauses = mapOf('?' to 0.8f, '!' to 0.8f, '…' to 1.05f)
private val sentence = pattern("""[^.!?…]+[.!?…]*["»“”]?\s*""")
private val closing = pattern("""["»“”'\s]+$""")

/** The parts in which a text is spoken: sentences, of which a short one is joined to the next. */
object SpeechPieces {
    fun of(stressed: String): List<SpeechPiece> {
        val pieces = mutableListOf<String>()
        var current = ""
        for (part in sentence.findAll(stressed.singleSpaced())) {
            current = "$current ${part.value}".trim()
            if (current.length >= SHORTEST) {
                pieces += current
                current = ""
            }
        }
        if (current.isNotEmpty()) pieces += current
        return pieces.map { SpeechPiece(it, pauseAfter(it)) }
    }

    private fun pauseAfter(piece: String) = pauses[piece.replace(closing, "").lastOrNull()] ?: USUAL_PAUSE
}
