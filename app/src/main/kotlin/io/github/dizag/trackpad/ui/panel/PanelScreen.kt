package io.github.dizag.trackpad.ui.panel

import io.github.dizag.trackpad.core.panel.PanelId
import io.github.dizag.trackpad.core.panel.PanelSwitch
import io.github.dizag.trackpad.ui.StripView
import io.github.dizag.trackpad.ui.Watching

/** The panels of one screen: which is shown, and what reaches them from outside. */
class PanelScreen(
    private val strip: StripView,
    private val views: PanelViews,
    private val host: PanelsHost,
    /** Asks the system for one of the orientations of an activity. */
    private val turn: (Int) -> Unit,
    /** The fingers on the trackpad say nothing more. */
    private val dropTouches: () -> Unit,
) {
    private val watching = Watching()
    private val switch = PanelSwitch(onLeave = ::leaveShown, onChange = ::show)
    private val showInUse: (PanelId) -> Unit = switch::show

    init {
        val arrows = ArrowsPanel(views.arrows, views.arrows.context::getString, host.panelActions)
        watching.add(host.litModifiers, arrows::showLit)
        watching.add(host.computerLabels.wordModifier, arrows::showWordMod)
        NumbersPanel(views.numbers, views.numbers.context::getString, host.panelActions)
        val letters = LettersPanel(views.letters, views.letters.context::getString, host.lettersActions)
        watching.add(host.litLettersModifiers, letters::showLit)
        watching.add(host.computerLabels.hostOs, letters::showOs)
        strip.connectPanels(switch::tap)
        // Heard also while another screen of the application is in front of this one.
        host.panelInUse.observe(showInUse)
    }

    fun start() = watching.start()

    /** Out of sight nothing of the panel may stay down or on. */
    fun stop() {
        switch.letGo()
        watching.stop()
    }

    /** The screen goes for good. */
    fun close() = host.panelInUse.stopObserving(showInUse)

    private fun leaveShown() {
        dropTouches()
        host.panelLeaving.left()
    }

    private fun show(panel: PanelId) {
        views.show(panel)
        strip.lightPanel(panel)
        turn(panel.orientation())
        host.panelInUse.use(panel)
    }
}
