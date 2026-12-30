package io.github.dizag.magnifier.core.text

/** Stands in the text in the place of one or more lines that could not be read. */
internal const val LEFT_OUT = "[...]"

private val leftOut = Regex(""" *\[\.\.\.] *""")

/** The text for a voice, which does not say the mark but does not join what is around it either. */
internal fun String.withoutLeftOut(): String = replace(leftOut, "\n").trim()

/** Where the marks at the end begin, or the end of the text when it has none there. */
internal fun String.endBeforeLastMarks(): Int {
    var end = length
    while (startsWith(LEFT_OUT, end - LEFT_OUT.length)) {
        end -= LEFT_OUT.length
        while (end > 0 && this[end - 1].isWhitespace()) end--
    }
    return end
}
