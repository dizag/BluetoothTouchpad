package io.github.dizag.magnifier.core.ocr

/** Finds the lines of a page on a smaller copy of it. */
internal class PageLineFinder(private val detection: Network) {
    private val finder = LineFinder()

    /** In the coordinates of [picture]. */
    fun find(picture: Picture): List<LineBox> {
        val output = detection.run(DetectionInput.of(picture))
        val (height, width) = output.shape.takeLast(2)
        val scaleX = picture.width.toFloat() / width
        val scaleY = picture.height.toFloat() / height
        return finder.find(Mask(width, height, output.values)).map { it.scaled(scaleX, scaleY) }
    }
}
