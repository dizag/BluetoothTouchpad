package io.github.dizag.trackpad.skin

import android.graphics.Canvas

/** The voice in the middle: its [parts], drawn in order, show [state]. It moves while it is shown. */
class VoiceLayer(
    private val state: VoiceState,
    private val parts: List<VoicePart>,
    private val config: SkinConfig,
    private val padInset: Float,
) : SkinLayer {
    private var scale = 0f
    private var middleX = 0f
    private var middleY = 0f
    private var voice = 0f

    override fun resize(width: Float, height: Float) {
        scale = VoiceShape(width, height, config, padInset).scale
        middleX = width / 2
        middleY = height / 2
    }

    override fun step(moment: Moment): Boolean {
        voice = moment.voice
        state.step(moment.seconds)
        return voice > 0f
    }

    override fun draw(canvas: Canvas) {
        if (voice == 0f) return
        canvas.save()
        canvas.translate(middleX, middleY)
        canvas.scale(scale, scale)
        for (i in parts.indices) parts[i].draw(canvas, voice)
        canvas.restore()
    }
}
