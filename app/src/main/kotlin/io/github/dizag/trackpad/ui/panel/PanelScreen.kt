package io.github.dizag.trackpad.ui.panel

import android.view.View
import io.github.dizag.trackpad.core.panel.PanelId
import io.github.dizag.trackpad.core.panel.PanelMod
import io.github.dizag.trackpad.core.panel.PanelSwitch
import io.github.dizag.trackpad.ports.Observed
import io.github.dizag.trackpad.ui.AppHidden
import io.github.dizag.trackpad.ui.StripView
import io.github.dizag.trackpad.ui.Watching

/** The panels of one screen: which is shown, and what reaches them from outside. */
class PanelScreen(
    private val strip: StripView,
    private val place: PanelHost,
    private val trackpad: View,
    private val arrows: KeyGridView,
    private val numbers: KeyGridView,
    private val actions: PanelActions,
    lit: Observed<Set<PanelMod>>,
    wordMod: Observed<Int>,
    private val appHidden: AppHidden,
    /** The fingers on the trackpad say nothing more. */
    private val dropTouches: () -> Unit,
) {
    private val watching = Watching()
    private val switch = PanelSwitch(onLeave = ::leaveShown, onChange = ::show)
    private val showTrackpad: () -> Unit = switch::backToTrackpad

    init {
        val arrowsPanel = ArrowsPanel(arrows, arrows.context::getString, actions)
        watching.add(lit, arrowsPanel::showLit)
        watching.add(wordMod, arrowsPanel::showWordMod)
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

    fun start() = watching.start()

    /** Out of sight nothing of the panel may stay down or latched. */
    fun stop() {
        switch.letGo()
        watching.stop()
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
