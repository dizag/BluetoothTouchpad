package io.github.dizag.magnifier.core.voice

/**
 * The dictionaries from their files, in the form in which `tools/fetch-magnifier.sh` leaves them. [lines] gives the
 * lines of the file with a given name.
 */
fun voiceData(lines: (name: String) -> List<String>): VoiceData {
    fun table(name: String) = lines(name).associate(::pairOf)
    return VoiceData(
        acronyms = table("acronyms.tsv"),
        numberStress = table("number-stress.tsv").mapValues { it.value.toInt() },
        latinWords = table("latin-words.tsv"),
        stressPieces = lines("stress-pieces.txt"),
        symbols = lines("symbols.txt"),
    )
}

/** A line of a table: a word, a tab and what is known about it. */
internal fun pairOf(line: String): Pair<String, String> = line.substringBefore('\t') to line.substringAfter('\t')
