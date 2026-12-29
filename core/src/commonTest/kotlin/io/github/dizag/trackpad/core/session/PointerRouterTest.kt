package io.github.dizag.trackpad.core.session

import io.github.dizag.trackpad.core.Buzz
import io.github.dizag.trackpad.core.CaretListener
import io.github.dizag.trackpad.core.Haptics
import io.github.dizag.trackpad.core.gesture.Direction
import io.github.dizag.trackpad.core.gesture.Intent
import io.github.dizag.trackpad.core.hid.MouseButton
import io.github.dizag.trackpad.core.hid.MouseButton.LEFT
import io.github.dizag.trackpad.core.hid.MouseButton.RIGHT
import io.github.dizag.trackpad.core.motion.Acceleration
import io.github.dizag.trackpad.core.motion.MotionConfig
import io.github.dizag.trackpad.core.motion.Scroller
import io.github.dizag.trackpad.core.output.PointerOut
import kotlin.test.Test
import kotlin.test.assertEquals

class PointerRouterTest {
    private val calls = mutableListOf<String>()
    private val out = object : PointerOut {
        override fun move(dx: Int, dy: Int) {
            calls.add("move $dx $dy")
        }

        override fun wheel(v: Int, h: Int) {
            calls.add("wheel $v $h")
        }

        override fun button(b: MouseButton, down: Boolean) {
            calls.add("$b $down")
        }
    }
    private val haptics = object : Haptics {
        override fun play(b: Buzz) {
            calls.add("buzz $b")
        }
    }
    private val scroller = object : Scroller {
        override fun scroll(dx: Float, dy: Float, dtMs: Long) {
            calls.add("scroll $dx $dy $dtMs")
        }

        override fun fling(vx: Float, vy: Float) {
            calls.add("fling $vx $vy")
        }

        override fun stop() {
            calls.add("stop")
        }
    }
    private val shortcuts = object : SystemGestures {
        override fun swipe(direction: Direction) {
            calls.add("swipe $direction")
        }

        override fun zoom(steps: Int) {
            calls.add("zoom $steps")
        }
    }
    // Numbers of its own, so that tuning the defaults does not touch these tests.
    private val curve = MotionConfig(slowDpPerMs = 0.1f, slowGain = 1f, fastDpPerMs = 1.5f, fastGain = 3.5f)
    private val router = PointerRouter(out, Acceleration { curve }, scroller, haptics, shortcuts, CaretListener { calls.add("caret") })

    @Test
    fun aMoveIsAccelerated() {
        router.on(Intent.Move(12f, 0f, 8))
        assertEquals(listOf("move 42 0"), calls)
    }

    @Test
    fun aMoveWithoutAWholeStepSendsNothing() {
        router.on(Intent.Move(0.4f, 0.4f, 100))
        assertEquals(emptyList(), calls)
    }

    @Test
    fun aClickIsDownThenUp() {
        router.on(Intent.Click(LEFT))
        assertEquals(listOf("caret", "LEFT true", "LEFT false"), calls)
    }

    @Test
    fun pressAndReleaseSetTheButton() {
        router.on(Intent.Press(RIGHT))
        router.on(Intent.Release(RIGHT))
        assertEquals(listOf("caret", "RIGHT true", "RIGHT false"), calls)
    }

    @Test
    fun anArmedHoldBuzzes() {
        router.on(Intent.HoldArmed)
        assertEquals(listOf("buzz HOLD"), calls)
    }

    @Test
    fun scrollingGoesToTheScroller() {
        router.on(Intent.Scroll(1.5f, 2.5f, 8))
        router.on(Intent.ScrollEnd(0.5f, 1.5f))
        router.on(Intent.StopInertia)
        assertEquals(listOf("scroll 1.5 2.5 8", "fling 0.5 1.5", "stop"), calls)
    }

    @Test
    fun swipesAndZoomsGoToTheSystemGestures() {
        router.on(Intent.Swipe(Direction.LEFT))
        router.on(Intent.Zoom(-2))
        assertEquals(listOf("caret", "swipe LEFT", "caret", "zoom -2"), calls)
    }
}
