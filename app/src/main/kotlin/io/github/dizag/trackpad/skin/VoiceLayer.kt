package io.github.dizag.trackpad.skin

import android.graphics.Canvas
import android.graphics.Paint
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private const val FULL_TURN = 360f

/** The voice in the middle: bars around a circle and rings inside it. It moves while it is shown. */
class VoiceLayer(
    private val sound: LatestSound,
    private val shades: Shades,
    private val config: SkinConfig,
    private val padInset: Float,
) : SkinLayer {
    private val bands = VoiceBands(config)

    /** The direction of each bar. The first and the last are beside straight down. */
    private val directionX = FloatArray(bands.heights.size) { sin(angle(it)) }
    private val directionY = FloatArray(bands.heights.size) { cos(angle(it)) }

    /** How far each ring has turned, in degrees. */
    private val turned = FloatArray(config.rings.size)
    private val barPaint = linePaint(Paint.Cap.ROUND)
    private val ringPaint = linePaint(Paint.Cap.BUTT)
    private lateinit var shape: VoiceShape
    private var middleX = 0f
    private var middleY = 0f
    private var voice = 0f

    private fun angle(bar: Int) = (2 * PI * (bar + 0.5) / bands.heights.size).toFloat()

    override fun resize(width: Float, height: Float) {
        shape = VoiceShape(width, height, config, padInset)
        middleX = width / 2
        middleY = height / 2
    }

    override fun step(moment: Moment): Boolean {
        voice = moment.voice
        sound.take()?.let(bands::hear)
        if (!sound.recording) bands.silence()
        bands.step(moment.seconds)
        for (i in turned.indices) {
            val turn = Math.toDegrees(config.rings[i].turn.toDouble()).toFloat()
            turned[i] = (turned[i] + turn * moment.seconds) % FULL_TURN
        }
        return voice > config.restVoice
    }

    override fun draw(canvas: Canvas) {
        if (voice == 0f) return
        canvas.save()
        canvas.translate(middleX, middleY)
        canvas.scale(shape.scale, shape.scale)
        for (i in turned.indices) drawRing(canvas, config.rings[i], turned[i])
        for (i in bands.heights.indices) drawBar(canvas, i)
        canvas.restore()
    }

    private fun drawRing(canvas: Canvas, ring: Ring, turned: Float) {
        val shade = shades.of(config.ringShade + config.ringShadeSwell * bands.level)
        ringPaint.setLine(shade, ring.opacity * voice, ring.thickness)
        val radius = ring.radius + ring.swell * bands.level
        val step = FULL_TURN / ring.arcs
        for (arc in 0 until ring.arcs) {
            canvas.drawArc(
                -radius, -radius, radius, radius,
                turned + arc * step, step * ring.share, false, ringPaint,
            )
        }
    }

    private fun drawBar(canvas: Canvas, bar: Int) {
        val height = bands.heights[bar]
        val shade = shades.of(height)
        val glow = config.barGlow * (height - config.barGlowFrom)
        if (glow > 0) {
            barPaint.setLine(shade, glow * voice, config.barGlowThickness)
            drawBarLine(canvas, bar, height)
        }
        val opacity = between(config.barFaintest, config.barClearest, height)
        barPaint.setLine(shade, opacity * voice, shape.barThickness(height))
        drawBarLine(canvas, bar, height)
    }

    private fun drawBarLine(canvas: Canvas, bar: Int, height: Float) {
        val start = config.ringRadius + config.ringSwell * bands.level
        val end = start + shape.barLength(height)
        canvas.drawLine(
            directionX[bar] * start, directionY[bar] * start,
            directionX[bar] * end, directionY[bar] * end,
            barPaint,
        )
    }
}
