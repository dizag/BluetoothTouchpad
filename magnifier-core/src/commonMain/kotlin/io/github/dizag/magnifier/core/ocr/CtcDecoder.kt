package io.github.dizag.magnifier.core.ocr

/** What was read in a line and how sure the network was of it, from 0 to 1. */
data class ReadLine(val text: String, val confidence: Float)

/**
 * Makes text from the scores of a network that names a class at each step along a line. Class 0 is the blank, then come
 * the [characters], and the last class is a space.
 */
class CtcDecoder(private val characters: List<String>) {
    /** A letter lasts for several steps, so one that is repeated counts again only after a blank. */
    fun decode(scores: Tensor): ReadLine {
        val (_, steps, classes) = scores.shape
        require(classes == characters.size + 2) { "$classes classes for ${characters.size} characters" }
        val text = StringBuilder()
        var sum = 0f
        var kept = 0
        var previous = BLANK
        for (step in 0 until steps) {
            val first = step * classes
            var best = first
            for (index in first until first + classes) if (scores.values[index] > scores.values[best]) best = index
            val found = best - first
            if (found != BLANK && found != previous) {
                text.append(characters.getOrElse(found - 1) { " " })
                sum += scores.values[best]
                kept++
            }
            previous = found
        }
        return ReadLine(text.toString(), if (kept == 0) 0f else sum / kept)
    }

    private companion object {
        const val BLANK = 0
    }
}
