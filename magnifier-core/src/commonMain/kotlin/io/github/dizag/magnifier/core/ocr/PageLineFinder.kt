package io.github.dizag.magnifier.core.ocr

/** A page turned some way, with the lines found on it in its own coordinates. */
internal class PageLines(val picture: Picture, val lines: List<LineBox>)

/** Finds the lines of a page on a smaller copy of it. */
internal class PageLineFinder(private val detection: Network) {
    private val finder = LineFinder()

    fun find(picture: Picture): PageLines {
        val output = detection.run(DetectionInput.of(picture))
        val (height, width) = output.shape.takeLast(2)
        val scaleX = picture.width.toFloat() / width
        val scaleY = picture.height.toFloat() / height
        return PageLines(picture, finder.find(Mask(width, height, output.values)).map { it.scaled(scaleX, scaleY) })
    }
}
