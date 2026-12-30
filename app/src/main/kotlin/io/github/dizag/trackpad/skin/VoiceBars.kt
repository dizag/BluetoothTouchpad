package io.github.dizag.trackpad.skin

import android.graphics.Canvas
import android.graphics.Paint

/** Straight down, in turns from the top: the lowest band is there. */
private const val BOTTOM = 0.5f

/** The round equaliser: a bar outwards for each height of [bands]. */
class VoiceBars(
    private val bands: VoiceBands,
    private val shades: Shades,
    private val config: SkinConfig,
) : VoicePart {
    private val spokes = Spokes(bands.heights.size, BOTTOM)
    private val size = BarSize(config)
    private val paint = linePaint(Paint.Cap.ROUND)

    override fun draw(canvas: Canvas, voice: Float) {
        for (i in bands.heights.indices) drawBar(canvas, i, voice)
    }

    private fun drawBar(canvas: Canvas, bar: Int, voice: Float) {
        val height = bands.heights[bar]
        val shade = shades.of(height)
        val glow = config.barGlow * (height - config.barGlowFrom)
        if (glow > 0) {
            paint.setLine(shade, glow * voice, config.barGlowThickness)
            drawBarLine(canvas, bar, height)
        }
        val opacity = between(config.barFaintest, config.barClearest, height)
        paint.setLine(shade, opacity * voice, size.thickness(height))
        drawBarLine(canvas, bar, height)
    }

    private fun drawBarLine(canvas: Canvas, bar: Int, height: Float) =
        spokes.draw(canvas, bar, config.ringRadius + config.ringSwell * bands.level, size.length(height), paint)
}
