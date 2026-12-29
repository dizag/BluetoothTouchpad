package io.github.dizag.trackpad

import io.github.dizag.trackpad.core.Buzz
import io.github.dizag.trackpad.core.Haptics
import kotlin.test.Test
import kotlin.test.assertEquals

class KeyVibrationTest {
    private val played = mutableListOf<Buzz>()
    private var on = true
    private val vibration = KeyVibration(
        object : Haptics {
            override fun play(b: Buzz) {
                played.add(b)
            }
        },
    ) { on }

    @Test
    fun oneTickForEachPress() {
        vibration.pressed()
        vibration.pressed()
        assertEquals(listOf(Buzz.KEY, Buzz.KEY), played)
    }

    @Test
    fun theSettingIsReadAtEachPress() {
        on = false
        vibration.pressed()
        assertEquals(emptyList<Buzz>(), played)
        on = true
        vibration.pressed()
        assertEquals(listOf(Buzz.KEY), played)
    }
}
