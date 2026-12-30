package io.github.dizag.trackpad.skin

import android.graphics.Canvas
import android.graphics.Paint
import kotlin.math.roundToInt

/** The frame in progress, true only during it: the next one may use the same object. */
interface Moment {
    /** The time that things move by. */
    val seconds: Float

    /** How much the voice is shown, 0..1. */
    val voice: Float
}

/** One part of the skin, in dp. It knows nothing of the others. All on the skin's thread. */
interface SkinLayer {
    /** Called before anything else, and again for another surface. */
    fun resize(width: Float, height: Float)

    /** True while it still moves. */
    fun step(moment: Moment): Boolean

    /** Allocates nothing. Leaves the canvas as it was. */
    fun draw(canvas: Canvas)
}

internal fun linePaint(ends: Paint.Cap) = Paint(Paint.ANTI_ALIAS_FLAG).apply {
    style = Paint.Style.STROKE
    strokeCap = ends
}

/** Sets how the next line looks; [opacity] is 0..1. */
internal fun Paint.setLine(color: Int, opacity: Float, thickness: Float) {
    this.color = color
    alpha = (0xFF * opacity).roundToInt()
    strokeWidth = thickness
}
