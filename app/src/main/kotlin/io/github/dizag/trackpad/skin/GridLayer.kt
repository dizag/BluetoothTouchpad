package io.github.dizag.trackpad.skin

import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path

/**
 * The grid with the wave under the finger. It is quiet except around the finger and its trail, and
 * dims while the voice is shown.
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
    private lateinit var light: GridLight
    private lateinit var lines: LineGroups
    private val plate = Path()
    private val paint = linePaint(Paint.Cap.ROUND)
    private val finger = FloatArray(2)
    private var opacity = 0f

    override fun resize(width: Float, height: Float) {
        val mesh = grid.mesh(width, height)
        wave = Wave(mesh, config)
        light = GridLight(mesh, config)
        lines = LineGroups(mesh, config.glowGroups, config.sightGroups)
        plate.rewind()
        plate.addRoundRect(
            padInset, padInset, width - padInset, height - padInset,
            padCorner, padCorner, Path.Direction.CW,
        )
    }

    override fun step(moment: Moment): Boolean {
        if (touch.read(finger)) {
            wave.press(finger[0], finger[1])
            light.press(finger[0], finger[1])
        } else {
            wave.lift()
            light.lift()
        }
        val waving = wave.step(moment.seconds)
        val changing = light.step(moment.seconds)
        lines.sort(wave.x, wave.y, wave.glow, light.lit)
        opacity = 1 - config.gridDimming * moment.voice
        return waving || changing
    }

    override fun draw(canvas: Canvas) {
        canvas.save()
        canvas.clipPath(plate)
        for (group in 0 until lines.size) {
            if (lines.count(group) == 0) continue
            val glow = lines.glow(group)
            val sight = between(config.gridAtRest, 1f, lines.sight(group))
            paint.setLine(
                shades.grid(glow),
                between(config.gridFaintest, config.gridClearest, glow) * sight * opacity,
                between(config.gridThinnest, config.gridThickest, glow),
            )
            canvas.drawLines(lines.points, lines.start(group), lines.count(group), paint)
        }
        canvas.restore()
    }
}
