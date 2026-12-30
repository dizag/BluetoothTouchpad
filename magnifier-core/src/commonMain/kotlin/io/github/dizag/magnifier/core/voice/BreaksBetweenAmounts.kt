package io.github.dizag.magnifier.core.voice

import io.github.dizag.magnifier.core.text.LineBreaks

/** A mark that can make one number, one range or one product of the numbers around it. */
private const val JOINT = """[-‐‑‒–—−.,:/\u2044xXхХ×*·•'’]"""

/** What may stand between two numbers that are read as one: at most one mark, at the end of a line or after it. */
private const val BREAK = """$SAME_LINE$JOINT?$SAME_LINE\n$SAME_LINE$JOINT?$SAME_LINE"""
private const val BREAK_WITH_AND = """$SAME_LINE(?:и$SAME_LINE\n|\n${SAME_LINE}и)$SAME_LINE"""
private val twoAmounts = pattern("""\p{N}(?:$BREAK\p{N}|$BREAK_WITH_AND$fractionPattern)""")
private val numberAndNewEntry = pattern("""\p{N}$SAME_LINE\n$NEW_ENTRY""")

/**
 * The breaks that part the amounts of a list: "Порции: 4" above "250 г масло" is not 4250 grams. A unit on the next
 * line still belongs to the number, unless a new entry begins with it.
 */
object BreaksBetweenAmounts : LineBreaks {
    override fun mustStay(text: String, next: String): Boolean {
        val lines = "$text\n$next"
        return twoAmounts.containsMatchIn(lines) || numberAndNewEntry.containsMatchIn(lines)
    }
}
