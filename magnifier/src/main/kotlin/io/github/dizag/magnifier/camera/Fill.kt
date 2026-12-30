package io.github.dizag.magnifier.camera

import kotlin.math.roundToInt

/** Where a picture lies in a view that it fills whole: what does not fit is cut off equally at both sides. */
data class Fill(val left: Int, val top: Int, val width: Int, val height: Int) {
    companion object {
        /** Of the picture only the shape matters. */
        fun of(viewWidth: Int, viewHeight: Int, pictureWidth: Int, pictureHeight: Int): Fill {
            val scale = maxOf(viewWidth.toFloat() / pictureWidth, viewHeight.toFloat() / pictureHeight)
            val width = (pictureWidth * scale).roundToInt()
            val height = (pictureHeight * scale).roundToInt()
            return Fill((viewWidth - width) / 2, (viewHeight - height) / 2, width, height)
        }
    }
}
