package io.github.dizag.magnifier.core.ocr

/** A mask marks only the core of a line. This gives the line its full size back, without leaving the picture. */
internal class LineGrowth(private val unclip: Float) {
    /** What is added on each side of a rectangle. */
    fun by(length: Float, height: Float): Float = length * height * unclip / (2 * (length + height))

    /** The curve of [line] has to be 0 in the middle; that of the result is too. */
    fun of(line: LineBox, mask: Mask): LineBox {
        val wanted = by(line.length, line.height)
        fun side(along: Float, across: Float, alongStep: Float, acrossStep: Float): Float {
            val x = line.xAt(along, across)
            val y = line.yAt(along, across)
            return minOf(
                wanted,
                room(x, line.xAt(along + alongStep, across + acrossStep) - x, mask.width),
                room(y, line.yAt(along + alongStep, across + acrossStep) - y, mask.height),
            )
        }
        val left = side(-line.length / 2, line.curve.offsetAt(0f), alongStep = -1f, acrossStep = 0f)
        val right = side(line.length / 2, line.curve.offsetAt(1f), alongStep = 1f, acrossStep = 0f)
        val above = side(0f, -line.height / 2, alongStep = 0f, acrossStep = -1f)
        val below = side(0f, line.height / 2, alongStep = 0f, acrossStep = 1f)

        val curve = line.curve.between(-left / line.length, 1 + right / line.length)
        val middle = curve.offsetAt(0.5f)
        val along = (right - left) / 2
        val across = middle + (below - above) / 2
        return line.copy(
            centreX = line.xAt(along, across),
            centreY = line.yAt(along, across),
            length = line.length + left + right,
            height = line.height + above + below,
            curve = curve.plus(-middle),
        )
    }

    /** How many steps of [step] fit between [from] and the border it leads to: 0 or [size]. */
    private fun room(from: Float, step: Float, size: Int): Float = when {
        step > 0 -> maxOf(0f, (size - from) / step)
        step < 0 -> maxOf(0f, from / -step)
        else -> Float.MAX_VALUE
    }
}
