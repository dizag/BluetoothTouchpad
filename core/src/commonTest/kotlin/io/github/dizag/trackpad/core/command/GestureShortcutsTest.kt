package io.github.dizag.trackpad.core.command

import io.github.dizag.trackpad.core.gesture.Direction
import io.github.dizag.trackpad.core.hid.KeyStroke
import io.github.dizag.trackpad.core.output.FakeKeyOut
import io.github.dizag.trackpad.core.output.KeyStep
import io.github.dizag.trackpad.core.profile.SystemCommand
import kotlin.test.Test
import kotlin.test.assertEquals

class GestureShortcutsTest {
    private val keys = FakeKeyOut()
    private var navigates = false

    /** Each command has a usage of its own, so a batch says which one was sent. */
    private val shortcuts = GestureShortcuts(
        SwipeMapping { navigates },
        CommandKeys(keys) { KeyStroke(it.ordinal + 1) },
    )

    private fun tap(c: SystemCommand) = KeyStep.Tap(KeyStroke(c.ordinal + 1))

    private fun assertSwipe(direction: Direction, expected: SystemCommand) {
        keys.batches.clear()
        shortcuts.swipe(direction)
        assertEquals(listOf<List<KeyStep>>(listOf(tap(expected))), keys.batches.toList(), "$direction")
    }

    @Test
    fun swipeLeftGoesRight() {
        assertSwipe(Direction.LEFT, SystemCommand.DESKTOP_RIGHT)
        assertSwipe(Direction.RIGHT, SystemCommand.DESKTOP_LEFT)
    }

    @Test
    fun swipesUpAndDownShowEverythingAndTheDesktop() {
        assertSwipe(Direction.UP, SystemCommand.OVERVIEW)
        assertSwipe(Direction.DOWN, SystemCommand.SHOW_DESKTOP)
    }

    @Test
    fun whenSwipesNavigateTheSideOnesGoForwardAndBack() {
        assertSwipe(Direction.LEFT, SystemCommand.DESKTOP_RIGHT)
        navigates = true
        assertSwipe(Direction.LEFT, SystemCommand.FORWARD)
        assertSwipe(Direction.RIGHT, SystemCommand.BACK)
        assertSwipe(Direction.UP, SystemCommand.OVERVIEW)
        assertSwipe(Direction.DOWN, SystemCommand.SHOW_DESKTOP)
    }

    @Test
    fun zoomStepsAreOneBatchOfTaps() {
        shortcuts.zoom(3)
        shortcuts.zoom(-2)
        assertEquals(
            listOf<List<KeyStep>>(
                List(3) { tap(SystemCommand.ZOOM_IN) },
                List(2) { tap(SystemCommand.ZOOM_OUT) },
            ),
            keys.batches.toList(),
        )
    }

    @Test
    fun noZoomStepSendsNothing() {
        shortcuts.zoom(0)
        assertEquals(emptyList(), keys.batches)
    }
}
