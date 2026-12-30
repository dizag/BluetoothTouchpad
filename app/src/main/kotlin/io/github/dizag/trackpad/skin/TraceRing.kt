package io.github.dizag.trackpad.skin

import android.graphics.Canvas
import android.graphics.Paint

/** The voice so far: a line outwards for each second, short and quiet for those still to come. */
class TraceRing(
    private val state: VoiceState,
    private val shades: Shades,
    private val config: SkinConfig,
) : VoicePart {
    private val spokes = Spokes(config.traceSeconds, start = 0f)
    private val paint = linePaint(Paint.Cap.ROUND)

    override fun draw(canvas: Canvas, voice: Float) {
        val present = state.seconds.toInt()
        val heights = state.trace.heights
        for (second in heights.indices) {
            if (second <= present) {
                val shade = shades.of(config.traceShade + config.traceShadeSwell * heights[second])
                paint.setLine(shade, config.traceOpacity * voice, config.traceThickness)
            } else {
                paint.setTrack(config, voice)
            }
            // A second still to come has no height, so its line is the shortest.
            val length = between(config.traceShortest, config.traceLongest, heights[second])
            spokes.draw(canvas, second, config.traceRadius, length, paint)
        }
    }
}
