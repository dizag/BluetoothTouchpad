package io.github.dizag.trackpad.skin

import android.graphics.Canvas
import android.graphics.drawable.Drawable
import kotlin.math.roundToInt

/** What is behind the lines: the colour of the screen and the plate on it, which has its sizes in pixels. */
class PlateLayer(
    private val plate: Drawable,
    private val screenColor: Int,
    private val pxPerDp: Float,
) : SkinLayer {
    override fun resize(width: Float, height: Float) =
        plate.setBounds(0, 0, (width * pxPerDp).roundToInt(), (height * pxPerDp).roundToInt())

    override fun step(moment: Moment) = false

    override fun draw(canvas: Canvas) {
        canvas.drawColor(screenColor)
        canvas.save()
        canvas.scale(1 / pxPerDp, 1 / pxPerDp)
        plate.draw(canvas)
        canvas.restore()
    }
}
