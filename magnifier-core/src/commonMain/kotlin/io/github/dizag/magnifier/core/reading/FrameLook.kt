package io.github.dizag.magnifier.core.reading

/**
 * What one frame of the camera is like. [sharpness] is from 0 to 1, and 1 is an edge as hard as the frame can show.
 * [movement] is how much changed since the frame before: 0 is nothing, 1 as much as the picture varies within itself.
 * [light] is about the lux of the place.
 */
data class FrameLook(val timeMs: Long, val sharpness: Float, val movement: Float, val light: Float)
