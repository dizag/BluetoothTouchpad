package io.github.dizag.trackpad.skin

import android.graphics.Canvas
import android.graphics.Paint

private const val FULL_TURN = 360f

/** Where the canvas has the top of a circle, in degrees. */
private const val TOP = -90f

/** The parts of the second: an arc over a quiet circle. */
class SecondRing(private val state: VoiceState, private val config: SkinConfig) : VoicePart {
    private val arc = Arc(from = 0f, share = 0f)
    private val paint = linePaint(Paint.Cap.BUTT)

    override fun draw(canvas: Canvas, voice: Float) {
        val radius = config.secondRadius
        paint.setTrack(config, voice)
        canvas.drawCircle(0f, 0f, radius, paint)
        secondArc(state.seconds, arc)
        paint.setLine(config.middleColor, config.secondOpacity * voice, config.secondThickness)
        canvas.drawArc(
            -radius, -radius, radius, radius,
            TOP + FULL_TURN * arc.from, FULL_TURN * arc.share, false, paint,
        )
    }
}
