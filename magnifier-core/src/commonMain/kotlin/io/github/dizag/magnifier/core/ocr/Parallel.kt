package io.github.dizag.magnifier.core.ocr

/** Does many pieces of work, at once if it can. */
interface Parallel {
    /** The results are in the order of [items]. */
    fun <T, R> map(items: List<T>, work: (T) -> R): List<R>
}
