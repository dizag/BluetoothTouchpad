package io.github.dizag.magnifier.camera

import io.github.dizag.magnifier.core.reading.CaptureTrigger
import io.github.dizag.magnifier.core.reading.FrameLook
import io.github.dizag.magnifier.core.reading.MovedAgain
import io.github.dizag.magnifier.core.reading.TorchPolicy

/**
 * What the picture does by itself while the person aims: it lights the page in the dark and asks for a photo when it is
 * steady. It rests until [begin]. The owner of the screen begins it for each new page, also after coming back to the
 * screen, and pauses it when the page is being read.
 */
class Aiming(
    private val torch: (Boolean) -> Unit,
    private val capture: CaptureTrigger = CaptureTrigger(),
    private val policy: TorchPolicy = TorchPolicy(),
    private val moved: MovedAgain = MovedAgain(),
    private val onSteady: () -> Unit,
) {
    private var isOn = false

    /** The magnifier is opened: what was done by hand before is forgotten. */
    fun opened() = policy.reset()

    fun begin() {
        capture.again()
        policy.again()
        moved.forget()
        isOn = true
    }

    /** As [begin], after a photo without text. The next one is taken only when the phone has been moved. */
    fun beginAgain() {
        begin()
        moved.await()
    }

    /** The torch is left as it is, for the photo may still need it. The take puts it out. */
    fun pause() {
        isOn = false
    }

    /** The button of the torch. During a pause the wish waits for the next page. */
    fun torchByHand(on: Boolean) {
        policy.setByHand(on)
        if (isOn) torch(on)
    }

    /** The torch is told for every frame, so that a camera that was closed meanwhile learns of it too. */
    fun onFrame(look: FrameLook) {
        if (!isOn) return
        val isLit = policy.onFrame(look)
        torch(isLit)
        if (moved.onFrame(look, isLit) && capture.onFrame(look)) onSteady()
    }
}
