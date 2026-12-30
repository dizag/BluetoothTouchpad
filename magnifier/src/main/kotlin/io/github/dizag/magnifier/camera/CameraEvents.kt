package io.github.dizag.magnifier.camera

import io.github.dizag.magnifier.core.reading.FrameLook

/** What the camera tells the screen, on the main thread. */
interface CameraEvents {
    /** There is a picture, also again after a trouble. Without a torch there is nothing for its button to do. */
    fun onReady(hasTorch: Boolean)

    /** There is no picture. Only after [CameraTrouble.IN_USE] may it come back without the camera being opened again. */
    fun onTrouble(trouble: CameraTrouble)

    /** At most ten times a second while there is a picture. */
    fun onLook(look: FrameLook)

    /** The torch went on or off, whoever did it. */
    fun onTorch(on: Boolean)
}
