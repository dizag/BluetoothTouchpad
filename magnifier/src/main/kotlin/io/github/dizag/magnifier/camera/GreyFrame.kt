package io.github.dizag.magnifier.camera

import java.nio.ByteBuffer

/** The brightness of a frame, one byte from 0 to 255 for each pixel, row after row. */
class GreyFrame(val width: Int, val height: Int, val brightness: ByteArray)

/** A part of a [plane] whose rows begin [rowStride] bytes apart. */
fun greyFrame(plane: ByteBuffer, rowStride: Int, left: Int, top: Int, width: Int, height: Int): GreyFrame {
    val rows = plane.duplicate()
    val brightness = ByteArray(width * height)
    repeat(height) { y ->
        rows.position((top + y) * rowStride + left)
        rows.get(brightness, y * width, width)
    }
    return GreyFrame(width, height, brightness)
}
