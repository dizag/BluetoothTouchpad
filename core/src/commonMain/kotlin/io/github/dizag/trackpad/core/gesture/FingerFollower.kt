package io.github.dizag.trackpad.core.gesture

/** Tells the movement of one finger from where it was [last]. */
internal class FingerFollower(
    private var last: Finger,
    private var lastMs: Long,
    private val config: () -> GestureConfig,
    private val emit: (Intent) -> Unit,
) {
    /** False if the finger is not in the frame. */
    fun follow(f: TouchFrame): Boolean {
        val finger = f.fingers.firstOrNull { it.id == last.id } ?: return false
        val dx = finger.x - last.x
        val dy = finger.y - last.y
        if (dx != 0f || dy != 0f) emit(Intent.Move(dx, dy, config().sampleMs(lastMs, f.timeMs)))
        last = finger
        lastMs = f.timeMs
        return true
    }
}
