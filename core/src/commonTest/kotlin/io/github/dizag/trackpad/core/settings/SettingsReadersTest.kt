package io.github.dizag.trackpad.core.settings

import io.github.dizag.trackpad.core.FakeScheduler
import io.github.dizag.trackpad.core.gesture.GestureConfig
import io.github.dizag.trackpad.core.gesture.GestureRecognizer
import io.github.dizag.trackpad.core.gesture.Intent
import io.github.dizag.trackpad.core.gesture.frames
import io.github.dizag.trackpad.core.hid.MouseButton
import io.github.dizag.trackpad.core.motion.HostWheel
import io.github.dizag.trackpad.core.motion.ScrollConfig
import io.github.dizag.trackpad.core.motion.ScrollMotion
import io.github.dizag.trackpad.core.output.PointerOut
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** A changed setting changes what the parts that read it do, without making them again. */
class SettingsReadersTest {
    private var settings = Settings()
    private val sched = FakeScheduler()
    private val intents = mutableListOf<Intent>()
    private val recognizer =
        GestureRecognizer({ settings.applyTo(GestureConfig()) }, sched, { false }, intents::add)

    private var wheel = 0
    private val out = object : PointerOut {
        override fun move(dx: Int, dy: Int) = Unit

        override fun wheel(v: Int, h: Int) {
            wheel += v
        }

        override fun button(b: MouseButton, down: Boolean) = Unit
    }
    // Numbers of its own, so that tuning the defaults does not touch these tests.
    private val steps = ScrollConfig(coarseStepDp = 12f, fineNotchDp = 40f)
    private val scroll =
        ScrollMotion(out, sched, { steps }, { settings.scrollSettings() }, { HostWheel.EVEN })

    private fun play(record: String) = frames(record).forEach {
        sched.advanceBy(it.timeMs - sched.nowMs())
        recognizer.onFrame(it)
    }

    private fun pressed() = intents.any { it is Intent.Press }

    @Test
    fun dragByHoldingCanBeTurnedOff() {
        play("0:1@10,10 350:1@30,10 360:")
        assertTrue(pressed())
        sched.advanceBy(1000)
        intents.clear()
        settings = Settings(holdDrag = false)
        play("2000:1@10,10 2350:1@30,10 2360:")
        assertFalse(pressed())
    }

    @Test
    fun tapDragCanBeTurnedOff() {
        play("0:1@10,10 50: 150:1@10,10 160:1@30,10 170:")
        assertTrue(pressed())
        sched.advanceBy(1000)
        intents.clear()
        settings = Settings(tapDrag = false)
        play("2000:1@10,10 2050: 2150:1@10,10 2160:1@30,10 2170:")
        assertFalse(pressed())
    }

    @Test
    fun theScrollSpeedIsReadForEveryMovement() {
        scroll.scroll(0f, 24f, 8)
        assertEquals(2, wheel)
        settings = Settings(scrollSpeed = 2f)
        scroll.scroll(0f, 24f, 8)
        assertEquals(6, wheel)
    }

    @Test
    fun theScrollDirectionCanBeTurnedAround() {
        settings = Settings(scrollInvert = true)
        scroll.scroll(0f, 24f, 8)
        assertEquals(-2, wheel)
    }

    @Test
    fun inertiaCanBeTurnedOff() {
        scroll.fling(0f, 1f)
        assertTrue(scroll.isRunning())
        scroll.stop()
        settings = Settings(scrollInertia = false)
        scroll.fling(0f, 1f)
        assertFalse(scroll.isRunning())
    }
}
