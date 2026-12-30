package io.github.dizag.trackpad.skin

import io.github.dizag.trackpad.ports.Observed
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class SkinLooksTest {
    private class FakeMotion(var allowed: Boolean = true) : Observed<Boolean> {
        val observers = mutableListOf<(Boolean) -> Unit>()

        override fun observe(observer: (Boolean) -> Unit) {
            observers += observer
            observer(allowed)
        }

        override fun stopObserving(observer: (Boolean) -> Unit) {
            observers -= observer
        }

        fun change(allowed: Boolean) {
            this.allowed = allowed
            observers.toList().forEach { it(allowed) }
        }
    }

    private val off = SkinSettings(Background.PLAIN, showVoice = false)
    private val voiceOnly = SkinSettings(Background.PLAIN, showVoice = true)
    private val hexagons = SkinSettings(Background.HEXAGONS, showVoice = false)
    private val hexagonLook = SkinLook(Background.HEXAGONS, showVoice = false)
    private var settings = hexagons
    private var failed = false
    private val motion = FakeMotion()
    private val posted = mutableListOf<Runnable>()
    private val looks = SkinLooks({ settings }, motion, { failed }, posted::add)
    private val seen = mutableListOf<SkinLook?>()
    private val observer: (SkinLook?) -> Unit = { seen += it }

    @Test
    fun bothChoicesOffNeedNoSkin() {
        assertNull(lookFor(off, motionAllowed = true, failed = false))
    }

    @Test
    fun eitherChoiceNeedsASkin() {
        assertEquals(
            SkinLook(Background.PLAIN, showVoice = true),
            lookFor(voiceOnly, motionAllowed = true, failed = false),
        )
        assertEquals(hexagonLook, lookFor(hexagons, motionAllowed = true, failed = false))
    }

    @Test
    fun onlyAPlainBackgroundHasNoGrid() {
        assertEquals(
            listOf(Background.PLAIN),
            Background.entries.filterNot { SkinLook(it, showVoice = true).showGrid },
        )
    }

    @Test
    fun noMotionOrAFailureNeedsNoSkin() {
        assertNull(lookFor(hexagons, motionAllowed = false, failed = false))
        assertNull(lookFor(hexagons, motionAllowed = true, failed = true))
    }

    @Test
    fun aNewObserverHearsTheSettingsOfThatMomentOnce() {
        looks.observe(observer)
        looks.stopObserving(observer)
        settings = voiceOnly
        looks.observe(observer)

        assertEquals(listOf<SkinLook?>(hexagonLook, SkinLook(Background.PLAIN, true)), seen)
        assertEquals(seen.last(), looks.look)
    }

    @Test
    fun batterySaverComesAndGoes() {
        looks.observe(observer)

        motion.change(false)
        motion.change(false)
        motion.change(true)

        assertEquals(listOf(hexagonLook, null, hexagonLook), seen)
    }

    @Test
    fun aFailureIsHeardOnTheThreadOfTheScreens() {
        looks.observe(observer)
        failed = true

        looks.lookAgain()
        assertEquals(listOf<SkinLook?>(hexagonLook), seen)

        posted.single().run()
        assertEquals(listOf(hexagonLook, null), seen)
        assertEquals(0, motion.observers.size)
    }

    @Test
    fun motionIsFollowedOnlyWhileSomebodyLooks() {
        looks.observe(observer)
        val second: (SkinLook?) -> Unit = {}
        looks.observe(second)
        assertEquals(1, motion.observers.size)

        looks.stopObserving(observer)
        assertEquals(1, motion.observers.size)
        looks.stopObserving(second)
        assertEquals(0, motion.observers.size)
    }

    @Test
    fun withBothChoicesOffMotionIsNotFollowed() {
        settings = off

        looks.observe(observer)

        assertEquals(listOf<SkinLook?>(null), seen)
        assertEquals(0, motion.observers.size)
    }
}
