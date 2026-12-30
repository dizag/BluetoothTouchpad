package io.github.dizag.magnifier.core.ocr

/** Reads a block row by row. The first column names the rows; the cells beside a name are read after it. */
internal object TableRows {
    fun read(block: List<LinePlace>, lineHeight: Float): List<LinePlace> {
        if (block.isEmpty()) return block
        val (names, rest) = block.channels(lineHeight).firstOrNull() ?: return block.inRows().flatten()
        val rows = names.inRows()
        val labels = rows.map { it.first().middle }
        val columns = columnsOf(rest, lineHeight).map { CellMatch(labels, it, lineHeight).cells }
        fun beside(index: Int) = read(columns.flatMap { it[index] }, lineHeight)

        return beside(0) + rows.flatMapIndexed { index, row -> row + beside(index + 1) }
    }

    private fun columnsOf(block: List<LinePlace>, lineHeight: Float): List<List<LinePlace>> {
        val (first, rest) = block.channels(lineHeight).firstOrNull() ?: return listOf(block)
        return listOf(first) + columnsOf(rest, lineHeight)
    }
}
