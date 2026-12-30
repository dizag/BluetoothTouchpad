package io.github.dizag.magnifier.core.voice

/** What the original code made of one text. The files are written by `tools/voice-golden.mjs`. */
class GoldenSentence(lines: List<Pair<String, String>>) {
    private val values = lines.groupBy({ it.first }, { it.second })

    val text = value("text").orEmpty()
    val fails = "fails" in values
    val alone = value("alone")
    val normal = value("normal")
    val stressed = value("stressed")

    /** The numbers of each batch in the order of the script, or null where the model was not asked. */
    val batches = values["batch"].orEmpty().map { batch ->
        batch.takeIf { it.isNotEmpty() }?.split("|")?.map { numbers -> numbers.split(" ").map(String::toInt) }
    }
    val pieces = values["piece"].orEmpty().map { piece ->
        val (pause, ids, text) = piece.split("|", limit = 3)
        GoldenPiece(SpeechPiece(unescaped(text), pause.toFloat()), ids.split(" ").map(String::toLong))
    }

    private fun value(name: String) = values[name]?.single()?.let(::unescaped)
}

class GoldenPiece(val piece: SpeechPiece, val ids: List<Long>)

object GoldenVoice {
    val data = VoiceData(
        acronyms = table("acronyms.tsv").toMap(),
        numberStress = table("number-stress.tsv").associate { (word, vowel) -> word to vowel.toInt() },
        latinWords = table("latin-words.tsv").toMap(),
        stressPieces = numbered("stress-pieces.tsv"),
        symbols = numbered("symbols.tsv"),
    )
    val sentences = resource("golden.tsv").trimEnd('\n').split("\n\n").map { GoldenSentence(pairs(it)) }

    private fun table(name: String) = pairs(resource(name).trimEnd('\n'))

    private fun pairs(lines: String) = lines.split("\n").map { it.substringBefore('\t') to it.substringAfter('\t') }

    /** Only the entries that the sentences need are kept, each with its own number. */
    private fun numbered(name: String): List<String> {
        val entries = table(name).associate { (number, entry) -> number.toInt() to entry }
        return List(entries.keys.max() + 1) { entries[it].orEmpty() }
    }

    private fun resource(name: String) =
        checkNotNull(javaClass.getResourceAsStream("/voice/$name")) { name }.use { it.readBytes().decodeToString() }
}

private val escape = Regex("""\\(?:u([0-9A-F]{4})|\\)""")

private fun unescaped(value: String) =
    escape.replace(value) { it.groupValues[1].ifEmpty { null }?.toInt(16)?.toChar()?.toString() ?: "\\" }
