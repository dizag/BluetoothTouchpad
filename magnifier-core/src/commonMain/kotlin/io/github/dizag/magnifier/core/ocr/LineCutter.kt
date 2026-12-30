package io.github.dizag.magnifier.core.ocr

import kotlin.math.roundToInt

/** Cuts a line out of a page and straightens it. */
object LineCutter {
    /** The strip is [height] high and keeps the proportions of the line. */
    fun cut(picture: Picture, line: LineBox, height: Int = 48): Picture {
        val scale = line.height / height
        val width = maxOf(1, (line.length / scale).roundToInt())
        val pixels = IntArray(width * height)
        for (x in 0 until width) {
            val part = (x + 0.5f) / width
            val along = (part - 0.5f) * line.length
            val middle = line.curve.offsetAt(part)
            for (y in 0 until height) {
                val across = middle + (y + 0.5f) * scale - line.height / 2
                pixels[y * width + x] = picture.colourAt(line.xAt(along, across), line.yAt(along, across))
            }
        }
        return Picture(width, height, pixels)
    }
}
