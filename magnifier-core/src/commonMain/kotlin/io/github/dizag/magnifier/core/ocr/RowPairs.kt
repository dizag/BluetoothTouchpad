package io.github.dizag.magnifier.core.ocr

/**
 * Which lines on the two sides of a channel share a row: those beside each other, and a line that overlaps only one of
 * the side with fewer lines, for then it is a part of the cell next to that one.
 */
internal class RowPairs(val left: List<LinePlace>, val right: List<LinePlace>) {
    private val fewer = if (left.size <= right.size) left else right
    private val more = if (left.size <= right.size) right else left

    /** For each of [fewer], those of [more] in its row. */
    private val partners: List<Set<LinePlace>> = run {
        val onlyOne = more.associateWith { place -> fewer.filter { it.overlaps(place) }.singleOrNull() }
        fewer.map { one -> more.filter { it.isBeside(one) || onlyOne[it] === one }.toSet() }
    }
    private val paired: Set<LinePlace> = partners.flatten().toSet()

    val joinMost: Boolean = partners.count { it.isNotEmpty() } * 2 >= fewer.size
    val joinAll: Boolean = partners.all { it.isNotEmpty() } && paired.size == more.size

    /**
     * Whether, for all that is known of the slant, a line could as well belong to another row than its own. Only the
     * likely slants are asked, so a page may be paired wrongly without a doubt when its rows fan out strongly: seen from
     * very near, or from 30 cm when it is turned in two directions at once.
     */
    val isDoubtful: Boolean = fewer.indices.any { row ->
        partners[row].isNotEmpty() && fewer.indices.any { other ->
            !fewer[row].isBeside(fewer[other]) && partners[other].any { it.mayBeBeside(fewer[row]) }
        }
    }
}
