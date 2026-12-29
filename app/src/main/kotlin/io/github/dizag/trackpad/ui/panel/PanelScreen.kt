package io.github.dizag.trackpad.ui.panel

import android.view.View
import io.github.dizag.trackpad.core.panel.PanelId
import io.github.dizag.trackpad.core.panel.PanelMod
import io.github.dizag.trackpad.core.panel.PanelSwitch
import io.github.dizag.trackpad.ui.ScreenValue
import io.github.dizag.trackpad.ui.StripView

/** The panels of one screen: which is shown, and what reaches them from outside. */
class PanelScreen(
    private val strip: StripView,
    private val place: PanelHost,
    private val trackpad: View,
    private val arrows: KeyGridView,
    private val numbers: KeyGridView,
    private val actions: PanelActions,
    private val lit: ScreenValue<Set<PanelMod>>,
    private val wordMod: ScreenValue<Int>,
    /** The fingers on the trackpad say nothing more. */
    private val dropTouches: () -> Unit,
) {
    private val arrowsPanel = ArrowsPanel(arrows, arrows.context::getString, actions)
    private val showLit: (Set<PanelMod>) -> Unit = arrowsPanel::showLit
    private val showWordMod: (Int) -> Unit = arrowsPanel::showWordMod
    private val switch = PanelSwitch(onLeave = ::leaveShown, onChange = ::show)

    init {
        NumbersPanel(numbers, numbers.context::getString, actions)
        strip.connectPanels(
            onArrows = { switch.tap(PanelId.ARROWS) },
            onNumbers = { switch.tap(PanelId.NUMBERS) },
        )
    }

    fun start() {
        lit.observe(showLit)
        wordMod.observe(showWordMod)
    }

    fun stop() {
        lit.stopObserving(showLit)
        wordMod.stopObserving(showWordMod)
    }

    /** The screen goes for good: nothing of its panel may stay down or latched. */
    fun close() {
        if (switch.current != PanelId.TRACKPAD) actions.left()
    }

    private fun leaveShown() {
        dropTouches()
        actions.left()
    }

    private fun show(panel: PanelId) {
        place.show(
            when (panel) {
                PanelId.TRACKPAD -> trackpad
                PanelId.ARROWS -> arrows
                PanelId.NUMBERS -> numbers
            },
        )
        strip.lightPanels(arrows = panel == PanelId.ARROWS, numbers = panel == PanelId.NUMBERS)
    }
}
