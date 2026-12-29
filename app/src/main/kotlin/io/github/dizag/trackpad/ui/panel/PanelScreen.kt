package io.github.dizag.trackpad.ui.panel

import android.view.View
import io.github.dizag.trackpad.core.panel.PanelId
import io.github.dizag.trackpad.core.panel.PanelMod
import io.github.dizag.trackpad.core.panel.PanelSwitch
import io.github.dizag.trackpad.ui.AppHidden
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
    private val appHidden: AppHidden,
    /** The fingers on the trackpad say nothing more. */
    private val dropTouches: () -> Unit,
) {
    private val arrowsPanel = ArrowsPanel(arrows, arrows.context::getString, actions)
    private val showLit: (Set<PanelMod>) -> Unit = arrowsPanel::showLit
    private val showWordMod: (Int) -> Unit = arrowsPanel::showWordMod
    private val switch = PanelSwitch(onLeave = ::leaveShown, onChange = ::show)
    private val showTrackpad: () -> Unit = switch::backToTrackpad

    init {
        NumbersPanel(numbers, numbers.context::getString, actions)
        strip.connectPanels(
            onArrows = { switch.tap(PanelId.ARROWS) },
            onNumbers = { switch.tap(PanelId.NUMBERS) },
        )
        // Heard also while another screen of the application is in front of this one.
        appHidden.observe(showTrackpad)
    }

    val shown: PanelId get() = switch.current

    /** Shows [panel] again on a screen that replaces another, such as after a turn of the phone. */
    fun restore(panel: PanelId) = switch.show(panel)

    fun start() {
        lit.observe(showLit)
        wordMod.observe(showWordMod)
    }

    /** Out of sight nothing of the panel may stay down or latched. */
    fun stop() {
        switch.letGo()
        lit.stopObserving(showLit)
        wordMod.stopObserving(showWordMod)
    }

    /** The screen goes for good. */
    fun close() = appHidden.stopObserving(showTrackpad)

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
