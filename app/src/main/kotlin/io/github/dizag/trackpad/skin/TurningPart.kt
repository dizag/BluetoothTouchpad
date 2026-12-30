package io.github.dizag.trackpad.skin

import android.graphics.Canvas

/** An angle that changes. An interface of its own, because a Kotlin function would make an object for each time. */
fun interface Angle {
    /** Clockwise. */
    fun radians(): Float
}

/** Draws [part] turned by [angle] around the origin. */
class TurningPart(private val part: VoicePart, private val angle: Angle) : VoicePart {
    override fun draw(canvas: Canvas, voice: Float) {
        canvas.save()
        canvas.rotate(Math.toDegrees(angle.radians().toDouble()).toFloat())
        part.draw(canvas, voice)
        canvas.restore()
    }
}
