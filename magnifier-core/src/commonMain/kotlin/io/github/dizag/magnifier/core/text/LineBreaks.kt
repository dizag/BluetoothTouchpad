package io.github.dizag.magnifier.core.text

/** Knows which lines of a page say something else when they are written on one line. */
fun interface LineBreaks {
    /** Whether [next] is to stay on a line of its own under [text], which has no break in it. */
    fun mustStay(text: String, next: String): Boolean
}
