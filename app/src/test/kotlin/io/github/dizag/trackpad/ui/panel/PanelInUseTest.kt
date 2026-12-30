package io.github.dizag.trackpad.ui.panel

import io.github.dizag.trackpad.core.panel.PanelId
import io.github.dizag.trackpad.ui.ScreenValue
import kotlin.test.Test
import kotlin.test.assertEquals

class PanelInUseTest {
    private val inUse = PanelInUse(ScreenValue({ it.run() }, PanelId.TRACKPAD))
    private val seen = mutableListOf<PanelId>()
    private val screen: (PanelId) -> Unit = { seen.add(it) }

    @Test
    fun aScreenThatReplacesAnotherShowsThePanelInUse() {
        inUse.use(PanelId.LETTERS)
        inUse.observe(screen)
        assertEquals(listOf(PanelId.LETTERS), seen)
    }

    @Test
    fun aScreenThatIsThereWhenTheAppIsHiddenGoesBackToTheTrackpad() {
        inUse.use(PanelId.LETTERS)
        inUse.observe(screen)
        inUse.appHidden()
        assertEquals(listOf(PanelId.LETTERS, PanelId.TRACKPAD), seen)
    }

    @Test
    fun aScreenMadeAfterTheAppWasHiddenStartsWithTheTrackpad() {
        inUse.use(PanelId.LETTERS)
        inUse.appHidden()
        inUse.observe(screen)
        assertEquals(listOf(PanelId.TRACKPAD), seen)
    }
}
