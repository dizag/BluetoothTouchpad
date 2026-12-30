package io.github.dizag.magnifier.core.voice

/** One step on the way from what is written to what is said. */
internal fun interface TextRule {
    fun apply(text: String): String
}

/** Puts what [read] says in the place of everything that the [pattern] finds. */
internal class PatternRule(private val pattern: Regex, private val read: (Found) -> String) : TextRule {
    constructor(source: String, anyCase: Boolean = false, read: (Found) -> String) :
        this(pattern(source, anyCase), read)

    override fun apply(text: String): String = pattern.replace(text) { read(Found(it, text)) }
}

/** A place in the text at which a pattern was found, with its groups. A group that is not there is empty. */
internal class Found(private val match: MatchResult, private val text: String) {
    val whole: String get() = match.value
    val before: String get() = text.substring(0, match.range.first)
    val after: String get() = text.substring(match.range.last + 1)

    /** The dot of an abbreviation is also that of the sentence when a capital letter follows. */
    val sentenceDot: String get() = if (capitalNext.containsMatchIn(after)) "." else ""

    operator fun get(group: Int): String = match.groupValues[group]
}

private val capitalNext = pattern("""^\s+[А-ЯA-Z]""")
