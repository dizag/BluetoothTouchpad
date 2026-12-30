package io.github.dizag.trackpad.skin

import android.graphics.Canvas

/**
 * The layers of one look, in order, and how much the voice is shown in them. [voiced] says
 * whether it is to be shown now. [makeLayers] is called on the skin's thread, like everything
 * here, so that neither its time nor its errors reach the screen's. [threads] run the drawing.
 */
class SkinScene(
    val threads: SkinThreads,
    private val config: SkinConfig,
    private val voiced: () -> Boolean,
    makeLayers: () -> List<SkinLayer>,
) {
    // One thread at a time, each started or ended after the other.
    private val layers by lazy(LazyThreadSafetyMode.NONE, makeLayers)
    private var voice = 0f

    /** In dp, as everything the layers draw. */
    fun resize(width: Float, height: Float) = layers.forEach { it.resize(width, height) }

    /** True while something still moves. */
    fun step(seconds: Float): Boolean {
        val target = if (voiced()) 1f else 0f
        voice = ease(voice, target, config.voiceRate, seconds)
        if (target == 0f && voice <= config.restVoice) voice = 0f
        val moment = Moment(seconds, voice)
        var moving = false
        for (i in layers.indices) if (layers[i].step(moment)) moving = true
        return moving
    }

    fun draw(canvas: Canvas) {
        for (i in layers.indices) layers[i].draw(canvas)
    }
}
