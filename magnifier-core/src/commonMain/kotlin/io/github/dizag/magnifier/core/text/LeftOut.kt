package io.github.dizag.magnifier.core.text

/** Stands in the text in the place of one or more lines that could not be read. */
internal const val LEFT_OUT = "[...]"

private val leftOut = Regex(""" *\[\.\.\.] *""")

/** The text for a voice, which does not say the mark but does not join what is around it either. */
internal fun String.withoutLeftOut(): String = replace(leftOut, "\n").trim()
