package io.github.dizag.trackpad.skin

import android.graphics.Canvas
import android.graphics.Paint

/** One thing that shows the voice. It draws around the origin and knows nothing of the others. */
interface VoicePart {
    /** [voice] is how much the voice is shown, 0..1. Allocates nothing. */
    fun draw(canvas: Canvas, voice: Float)
}

/** The quiet look of what is not reached yet. */
internal fun Paint.setTrack(config: SkinConfig, voice: Float) =
    setLine(config.quietColor, config.trackOpacity * voice, config.trackThickness)
