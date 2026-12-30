package io.github.dizag.magnifier.core.ocr

import io.github.dizag.magnifier.core.text.PageLine
import io.github.dizag.magnifier.core.text.isCyrillic

/** Reads a printed page, part by part, with the model that fits its letters. [latin] is asked for only when needed. */
class PageRecogniser(
    detection: Network,
    private val cyrillic: LineReader,
    private val latin: () -> LineReader,
    parallel: Parallel,
) {
    private val strips = StripReader(parallel)
    private val probe = PageProbe(PageLineFinder(detection), strips, cyrillic)

    /**
     * Of [photos] of one page the one read with more confidence is used. [onPart] gets new lines in reading order; the
     * last call has last = true. [wanted] is asked between the steps; once it says no, nothing more is done or given.
     */
    fun read(photos: List<Picture>, wanted: () -> Boolean, onPart: (lines: List<PageLine>, last: Boolean) -> Unit) {
        val best = surest(photos, wanted) ?: return
        if (!wanted()) return
        if (isCyrillic(best.read.values)) {
            readParts(best.page, cyrillic, best.read, wanted, onPart)
        } else {
            readParts(best.page, latin(), emptyMap(), wanted, onPart)
        }
    }

    /** The first of equals. Null when no longer [wanted]. */
    private fun surest(photos: List<Picture>, wanted: () -> Boolean): ProbedPage? {
        var best: ProbedPage? = null
        for (photo in photos) {
            val probed = probe.look(photo, wanted) ?: return null
            if (best == null || probed.confidence > best.confidence) best = probed
        }
        return best
    }

    /** At least half of the letters. A page of digits alone needs no other model. */
    private fun isCyrillic(lines: Collection<ReadLine>): Boolean {
        val letters = lines.flatMap { line -> line.text.filter { it.isLetter() }.toList() }
        return letters.count { it.isCyrillic() } * 2 >= letters.size
    }

    private fun readParts(
        page: PageLines,
        reader: LineReader,
        known: Map<LineBox, ReadLine>,
        wanted: () -> Boolean,
        onPart: (lines: List<PageLine>, last: Boolean) -> Unit,
    ) {
        val parts = partsOf(ReadingOrder.of(page.lines))
        for ((index, part) in parts.withIndex()) {
            if (!wanted()) return
            val read = known + strips.read(page.picture, part.filter { it !in known }, reader)
            if (!wanted()) return
            onPart(part.map { pageLine(it, read.getValue(it)) }, index == parts.lastIndex)
        }
    }

    /** A short part first, so that the voice can start early. A page without lines is one empty part. */
    private fun partsOf(lines: List<LineBox>): List<List<LineBox>> =
        listOf(lines.take(FIRST_PART)) + lines.drop(FIRST_PART).chunked(NEXT_PARTS)

    /**
     * The top and the bottom are those of the left end, at the height of the text itself. The box around a slanted line
     * would be much higher than its text, and the blank space between paragraphs would not be seen.
     */
    private fun pageLine(line: LineBox, read: ReadLine): PageLine {
        val start = -line.length / 2
        val startY = line.yAt(start, line.curve.offsetAt(0f))
        return PageLine(
            text = read.text,
            confidence = read.confidence,
            left = line.xAt(start, 0f),
            top = startY - line.height / 2,
            right = line.xAt(line.length / 2, 0f),
            bottom = startY + line.height / 2,
        )
    }

    private companion object {
        const val FIRST_PART = 3
        const val NEXT_PARTS = 6
    }
}
