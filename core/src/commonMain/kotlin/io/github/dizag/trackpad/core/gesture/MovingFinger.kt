package io.github.dizag.trackpad.core.gesture

/**
 * One finger moving the pointer. A second finger that lands within the landing grace makes it a
 * gesture of several fingers; a later one changes nothing.
 */
internal class MovingFinger(
    private val downMs: Long,
    private val follower: FingerFollower,
    private val config: () -> GestureConfig,
    private val emit: (Intent) -> Unit,
    private val onJoined: () -> Gesture,
) : Gesture {
    /** [first] is the movement that took the finger out of the slop. */
    fun begin(first: Intent.Move): Gesture {
        emit(first)
        return this
    }

    override fun onFrame(f: TouchFrame): Gesture = when {
        f.fingers.size > 1 && f.timeMs - downMs <= config().landingGraceMs -> onJoined().onFrame(f)
        follower.follow(f) -> this
        else -> Silent
    }

    override fun onLift(timeMs: Long) = Unit

    override fun cancel() = Unit
}
