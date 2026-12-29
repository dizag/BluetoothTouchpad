package io.github.dizag.trackpad.ui.panel

import io.github.dizag.trackpad.core.Buzz
import io.github.dizag.trackpad.core.Haptics
import io.github.dizag.trackpad.core.panel.PanelKey
import io.github.dizag.trackpad.core.panel.PanelMod
import kotlin.test.Test
import kotlin.test.assertEquals

class VibratingPanelActionsTest {
    private val next = RecordingPanelActions()
    private val played = mutableListOf<Buzz>()
    private var on = true
    private val actions = VibratingPanelActions(
        next,
        object : Haptics {
            override fun play(b: Buzz) {
                played.add(b)
            }
        },
    ) { on }

    private fun useEverything() {
        actions.keyDown(PanelKey.UP)
        actions.keyUp(PanelKey.UP)
        actions.modDown(PanelMod.SHIFT)
        actions.modUp(PanelMod.SHIFT)
        actions.left()
    }

    @Test
    fun oneTickForEachPressAndNoneForARelease() {
        useEverything()
        assertEquals(listOf(Buzz.KEY, Buzz.KEY), played)
        assertEquals(listOf("keyDown UP", "keyUp UP", "modDown SHIFT", "modUp SHIFT", "left"), next.said)
    }

    @Test
    fun switchedOffItStaysStill() {
        on = false
        useEverything()
        assertEquals(emptyList<Buzz>(), played)
        assertEquals(5, next.said.size)
    }

    @Test
    fun theSettingIsReadAtEachPress() {
        on = false
        actions.keyDown(PanelKey.UP)
        on = true
        actions.keyDown(PanelKey.DOWN)
        assertEquals(listOf(Buzz.KEY), played)
    }
}
