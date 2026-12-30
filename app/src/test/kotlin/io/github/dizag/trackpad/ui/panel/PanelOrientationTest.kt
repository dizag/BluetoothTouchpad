package io.github.dizag.trackpad.ui.panel

import android.content.pm.ActivityInfo
import io.github.dizag.trackpad.core.panel.PanelId
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class PanelOrientationTest {
    private val others = PanelId.entries - PanelId.LETTERS

    @Test
    fun theLettersAskForTheSideOfThePhoneEvenWhenRotationIsOff() {
        assertEquals(ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE, PanelId.LETTERS.orientation())
    }

    @Test
    fun theOthersLeaveTheOrientationToTheSystem() {
        for (panel in others) assertEquals(ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED, panel.orientation(), "$panel")
    }

    @Test
    fun onlyTheLettersAreNotDrawnUpright() {
        assertFalse(PanelId.LETTERS.fits(landscape = false))
        assertTrue(PanelId.LETTERS.fits(landscape = true))
        for (panel in others) for (landscape in listOf(true, false)) assertTrue(panel.fits(landscape), "$panel")
    }
}
