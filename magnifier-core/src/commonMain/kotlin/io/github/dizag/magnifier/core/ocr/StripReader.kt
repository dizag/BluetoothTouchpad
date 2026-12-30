package io.github.dizag.magnifier.core.ocr

/** Reads some lines of a page, at once if [parallel] can. */
internal class StripReader(private val parallel: Parallel) {
    fun read(picture: Picture, lines: List<LineBox>, reader: LineReader): Map<LineBox, ReadLine> =
        lines.zip(parallel.map(lines) { reader.read(LineCutter.cut(picture, it)) }).toMap()
}
