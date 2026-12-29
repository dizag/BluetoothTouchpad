package io.github.dizag.trackpad.core.settings

import io.github.dizag.trackpad.core.hid.KeyStroke
import io.github.dizag.trackpad.core.hid.Keys
import io.github.dizag.trackpad.core.hid.Mods
import io.github.dizag.trackpad.core.motion.Acceleration
import io.github.dizag.trackpad.core.motion.MotionConfig
import kotlin.test.Test
import kotlin.test.assertEquals

class SettingsTest {
    @Test
    fun theDefaultSpeedIsOne() {
        assertEquals(1f, Settings().cursorSpeed)
    }

    @Test
    fun aSpeedInsideTheRangeIsKept() {
        assertEquals(2.5f, Settings(cursorSpeed = 2.5f).sanitized().cursorSpeed)
    }

    @Test
    fun aSpeedOutsideTheRangeIsBroughtToTheNearestEnd() {
        assertEquals(0.25f, Settings(cursorSpeed = -3f).sanitized().cursorSpeed)
        assertEquals(4f, Settings(cursorSpeed = 100f).sanitized().cursorSpeed)
        assertEquals(4f, Settings(cursorSpeed = Float.POSITIVE_INFINITY).sanitized().cursorSpeed)
    }

    @Test
    fun aSpeedThatIsNotANumberBecomesTheDefault() {
        assertEquals(1f, Settings(cursorSpeed = Float.NaN).sanitized().cursorSpeed)
    }

    @Test
    fun aChangedSpeedChangesTheNextMovement() {
        var settings = Settings()
        val acceleration = Acceleration { settings.applyTo(MotionConfig()) }
        assertEquals(15 to 0, acceleration.apply(10f, 0f, 1000))
        settings = Settings(cursorSpeed = 2f)
        assertEquals(30 to 0, acceleration.apply(10f, 0f, 1000))
    }

    @Test
    fun theAccelerationChangesFastMovementAndNotTheSpeed() {
        var settings = Settings()
        val acceleration = Acceleration { settings.applyTo(MotionConfig()) }
        assertEquals(50 to 0, acceleration.apply(10f, 0f, 10))
        settings = Settings(cursorAcceleration = 2f)
        assertEquals(85 to 0, acceleration.apply(10f, 0f, 10))
        assertEquals(15 to 0, acceleration.apply(10f, 0f, 1000))
    }

    @Test
    fun anAccelerationIsKeptInsideItsRange() {
        assertEquals(1f, Settings().cursorAcceleration)
        assertEquals(2.5f, Settings(cursorAcceleration = 2.5f).sanitized().cursorAcceleration)
        assertEquals(0.25f, Settings(cursorAcceleration = -3f).sanitized().cursorAcceleration)
        assertEquals(4f, Settings(cursorAcceleration = Float.POSITIVE_INFINITY).sanitized().cursorAcceleration)
        assertEquals(1f, Settings(cursorAcceleration = Float.NaN).sanitized().cursorAcceleration)
    }

    @Test
    fun swipesDoNotNavigateByDefaultAndTheChoiceSurvivesSanitizing() {
        assertEquals(false, Settings().swipeNavigates)
        assertEquals(true, Settings(cursorSpeed = 100f, swipeNavigates = true).sanitized().swipeNavigates)
    }

    @Test
    fun marksAreSpokenAndANewLineDoesNotSendByDefault() {
        assertEquals(true, Settings().spokenPunctuation)
        assertEquals(KeyStroke(Keys.ENTER, Mods.SHIFT), Settings().newLineStroke())
        assertEquals(KeyStroke(Keys.ENTER), Settings(newLineIsEnter = true).newLineStroke())
    }

    @Test
    fun theTouchAndScrollChoicesStartAsTheyWere() {
        val defaults = Settings()
        assertEquals(true, defaults.holdDrag)
        assertEquals(false, defaults.fastDrag)
        assertEquals(false, defaults.visibleButtons)
        assertEquals(1f, defaults.scrollSpeed)
        assertEquals(true, defaults.scrollInertia)
        assertEquals(false, defaults.scrollInvert)
    }

    @Test
    fun aScrollSpeedIsKeptInsideItsRange() {
        assertEquals(2.5f, Settings(scrollSpeed = 2.5f).sanitized().scrollSpeed)
        assertEquals(0.25f, Settings(scrollSpeed = -3f).sanitized().scrollSpeed)
        assertEquals(4f, Settings(scrollSpeed = Float.POSITIVE_INFINITY).sanitized().scrollSpeed)
        assertEquals(1f, Settings(scrollSpeed = Float.NaN).sanitized().scrollSpeed)
    }
}
