package io.github.dizag.magnifier.core.ocr

/**
 * Makes a picture into three planes, blue, green and red, as the networks were trained on. A colour from 0 to 1 has the
 * [mean] of its plane taken off and is divided by the [deviation].
 */
internal class BgrPlanes(mean: FloatArray, deviation: FloatArray) {
    /** For each plane, what each of the 256 colours becomes. */
    private val values = Array(PLANES) { plane ->
        FloatArray(256) { (it / 255f - mean[plane]) / deviation[plane] }
    }

    /** Where [width] is over that of the picture, the rest at the right is zeros. */
    fun of(picture: Picture, width: Int = picture.width): Tensor {
        val planeSize = width * picture.height
        val result = FloatArray(PLANES * planeSize)
        for (plane in 0 until PLANES) {
            val ofColour = values[plane]
            val shift = plane * 8
            var from = 0
            for (y in 0 until picture.height) {
                var to = plane * planeSize + y * width
                repeat(picture.width) { result[to++] = ofColour[picture.pixels[from++] ushr shift and 255] }
            }
        }
        return Tensor(listOf(1, PLANES, picture.height, width), result)
    }

    private companion object {
        const val PLANES = 3
    }
}
