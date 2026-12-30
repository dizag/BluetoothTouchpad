package io.github.dizag.magnifier.core.text

/** Fewer lines do not show how high the text of a page is. */
private const val ENOUGH_LINES = 3

/** Of the height of the last sure line. The text under a title is higher than that, and a speck is not. */
private const val LARGEST_SPECK = 0.25f

/**
 * The lines of a page without the specks and the blots: the unsure boxes that are as high as no text near them. The
 * text near a box is the sure line above it, the one below it, and what most of the page down to there is as high as,
 * since a large title says nothing about the lines under it.
 *
 * Only the next sure line can still turn noise into a line, and nothing turns a line into noise. So what follows a sure
 * line does not change what is before it, but the marks after the last sure line may still merge.
 */
internal fun List<PageLine>.withoutNoise(): List<PageLine> {
    val kept = mutableListOf<PageLine>()
    var start = 0
    while (start < size) {
        val end = (start until size).firstOrNull { this[it].isSure } ?: size
        if (start < end) {
            val heights = heightsAround(start, end)
            kept += subList(start, end).filter { line -> heights.any { line.height in it / 2..it * 2 } }
        }
        if (end < size) kept += this[end]
        start = end + 1
    }
    return kept
}

/** How high the text may be where the lines from [start] to [end] are, none of which is sure. */
private fun List<PageLine>.heightsAround(start: Int, end: Int): List<Float> {
    val sure = listOfNotNull(getOrNull(start - 1), getOrNull(end)).map { it.height }
    val smallest = (sure.firstOrNull() ?: 0f) * LARGEST_SPECK
    val usual = (maxOf(start + 1, ENOUGH_LINES)..end).map { count -> take(count).medianHeight() }
    return sure + usual.filter { it > smallest }
}

private fun List<PageLine>.medianHeight(): Float = map { it.height }.sorted()[size / 2]
