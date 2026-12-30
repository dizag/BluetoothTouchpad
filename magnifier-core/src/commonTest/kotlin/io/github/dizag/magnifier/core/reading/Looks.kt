package io.github.dizag.magnifier.core.reading

/** A frame that is sharp, still and well lit unless told otherwise. */
fun look(timeMs: Long, sharpness: Float = 1f, movement: Float = 0f, light: Float = 1000f) =
    FrameLook(timeMs, sharpness, movement, light)
