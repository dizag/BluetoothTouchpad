package io.github.dizag.trackpad.core.command

import io.github.dizag.trackpad.core.gesture.Direction
import io.github.dizag.trackpad.core.profile.SystemCommand

/** What a swipe asks for. The content follows the fingers: a swipe left shows what is on the right. */
class SwipeMapping(private val navigates: () -> Boolean) {
    fun command(direction: Direction): SystemCommand = when (direction) {
        Direction.LEFT -> if (navigates()) SystemCommand.FORWARD else SystemCommand.DESKTOP_RIGHT
        Direction.RIGHT -> if (navigates()) SystemCommand.BACK else SystemCommand.DESKTOP_LEFT
        Direction.UP -> SystemCommand.OVERVIEW
        Direction.DOWN -> SystemCommand.SHOW_DESKTOP
    }
}
