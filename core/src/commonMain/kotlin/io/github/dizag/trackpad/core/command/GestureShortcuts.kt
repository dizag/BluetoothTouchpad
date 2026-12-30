package io.github.dizag.trackpad.core.command

import io.github.dizag.trackpad.core.gesture.Direction
import io.github.dizag.trackpad.core.profile.SystemCommand
import io.github.dizag.trackpad.core.session.SystemGestures
import kotlin.math.abs

/** Answers the system gestures with key combinations. */
class GestureShortcuts(
    private val swipes: SwipeMapping,
    private val keys: CommandKeys,
) : SystemGestures {
    override fun swipe(direction: Direction) = keys.send(swipes.command(direction))

    override fun zoom(steps: Int) =
        keys.send(if (steps > 0) SystemCommand.ZOOM_IN else SystemCommand.ZOOM_OUT, abs(steps))
}
