package io.github.dizag.trackpad.core.panel

import io.github.dizag.trackpad.core.panel.PanelId.ARROWS
import io.github.dizag.trackpad.core.panel.PanelId.LETTERS
import io.github.dizag.trackpad.core.panel.PanelId.NUMBERS
import io.github.dizag.trackpad.core.panel.PanelId.TRACKPAD
import kotlin.test.Test
import kotlin.test.assertEquals

class PanelSwitchTest {
    private val heard = mutableListOf<String>()
    private val panels = PanelSwitch({ heard.add("leave") }, { heard.add(it.name) })

    @Test
    fun startsWithTheTrackpad() = assertEquals(TRACKPAD, panels.current)

    @Test
    fun sameButtonReturnsToTrackpad() {
        panels.tap(ARROWS)
        panels.tap(ARROWS)
        assertEquals(TRACKPAD, panels.current)
        panels.tap(ARROWS)
        panels.tap(NUMBERS)
        assertEquals(NUMBERS, panels.current)
    }

    @Test
    fun leavesTheOldPanelBeforeShowingTheNew() {
        panels.tap(TRACKPAD)
        panels.tap(ARROWS)
        panels.tap(NUMBERS)
        assertEquals(listOf("leave", "ARROWS", "leave", "NUMBERS"), heard)
    }

    @Test
    fun lettingGoKeepsThePanel() {
        panels.tap(ARROWS)
        heard.clear()
        panels.letGo()
        assertEquals(listOf("leave"), heard)
        assertEquals(ARROWS, panels.current)
    }

    @Test
    fun theTrackpadHasNothingToLetGo() {
        panels.letGo()
        assertEquals(emptyList<String>(), heard)
    }

    @Test
    fun anyPanelGoesBackToTheTrackpad() {
        for (panel in listOf(ARROWS, NUMBERS, LETTERS)) {
            panels.tap(panel)
            heard.clear()
            panels.backToTrackpad()
            assertEquals(listOf("leave", "TRACKPAD"), heard)
            assertEquals(TRACKPAD, panels.current)
        }
    }

    @Test
    fun theTrackpadStaysWhenGoingBackToIt() {
        panels.backToTrackpad()
        assertEquals(emptyList<String>(), heard)
        assertEquals(TRACKPAD, panels.current)
    }

    @Test
    fun aPanelNamedIsShownAndStaysWhenNamedAgain() {
        panels.show(NUMBERS)
        panels.show(NUMBERS)
        assertEquals(listOf("leave", "NUMBERS"), heard)
        assertEquals(NUMBERS, panels.current)
    }
}
