package io.github.dizag.magnifier.core.ocr

/** The ways to cut a block in two at a white channel at least [width] wide, from the left. */
internal fun List<LinePlace>.channels(width: Float): Sequence<Pair<List<LinePlace>, List<LinePlace>>> =
    divisions(sortedBy { it.left }, width, { it.left }, { it.right })

/** The ways to cut a block in two at a white band at least [height] high, from the top. */
internal fun List<LinePlace>.bands(height: Float): Sequence<Pair<List<LinePlace>, List<LinePlace>>> =
    divisions(sortedBy { it.top }, height, { it.top }, { it.bottom })

private fun divisions(
    sorted: List<LinePlace>,
    gap: Float,
    start: (LinePlace) -> Float,
    end: (LinePlace) -> Float,
): Sequence<Pair<List<LinePlace>, List<LinePlace>>> = sequence {
    var reached = end(sorted.first())
    for (index in 1 until sorted.size) {
        if (start(sorted[index]) - reached >= gap) {
            yield(sorted.subList(0, index) to sorted.subList(index, sorted.size))
        }
        reached = maxOf(reached, end(sorted[index]))
    }
}
