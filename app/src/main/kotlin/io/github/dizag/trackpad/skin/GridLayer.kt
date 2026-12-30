package io.github.dizag.trackpad.skin

import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path

/**
 * The grid with the wave under the finger. It is quiet until touched and dims while the voice is
 * shown.
 */
class GridLayer(
    private val grid: Grid,
    private val touch: LatestTouch,
    private val shades: Shades,
    private val config: SkinConfig,
    private val padInset: Float,
    private val padCorner: Float,
) : SkinLayer {
    private lateinit var wave: Wave
    private lateinit var lines: LineGroups
    private val plate = Path()
    private val paint = linePaint(Paint.Cap.ROUND)
    private val finger = FloatArray(2)
    private val light = GridLight(config)
    private var opacity = 0f

    override fun resize(width: Float, height: Float) {
        val mesh = grid.mesh(width, height)
        wave = Wave(mesh, config)
        lines = LineGroups(mesh, config.glowGroups)
        plate.rewind()
        plate.addRoundRect(
            padInset, padInset, width - padInset, height - padInset,
            padCorner, padCorner, Path.Direction.CW,
        )
    }

    override fun step(moment: Moment): Boolean {
        val touched = touch.read(finger)
        if (touched) wave.press(finger[0], finger[1]) else wave.lift()
        val waving = wave.step(moment.seconds)
        val changing = light.step(touched, moment.seconds)
        lines.sort(wave.x, wave.y, wave.glow)
        opacity = light.opacity * (1 - config.gridDimming * moment.voice)
        return waving || changing
    }

    override fun draw(canvas: Canvas) {
        canvas.save()
        canvas.clipPath(plate)
        for (group in 0 until config.glowGroups) {
            val light = lines.light(group)
            paint.setLine(
                shades.grid(light),
                between(config.gridFaintest, config.gridClearest, light) * opacity,
                between(config.gridThinnest, config.gridThickest, light),
            )
            canvas.drawLines(lines.points, lines.start(group), lines.count(group), paint)
        }
        canvas.restore()
    }
}
