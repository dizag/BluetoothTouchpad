package io.github.dizag.trackpad.ui.settings

import io.github.dizag.trackpad.R
import io.github.dizag.trackpad.bluetooth.PairedComputer
import io.github.dizag.trackpad.core.hid.LinkControl
import io.github.dizag.trackpad.core.hid.LinkState
import io.github.dizag.trackpad.core.profile.ComputerProfile
import io.github.dizag.trackpad.core.profile.FirstConnectAnswers
import io.github.dizag.trackpad.ports.Observed
import io.github.dizag.trackpad.ports.Refreshed
import io.github.dizag.trackpad.ui.describe
import io.github.dizag.trackpad.ui.offered
import io.github.dizag.trackpad.ui.ordered
import io.github.dizag.trackpad.ui.withoutProfile

/** The known computers, the connected one on top, and the paired ones that are not known yet. */
class ComputersScreen(
    computers: Observed<List<ComputerProfile>?>,
    pairedComputers: Refreshed<List<PairedComputer>>,
    status: Observed<LinkState?>,
    private val link: LinkControl,
    private val answers: FirstConnectAnswers,
    private val navigation: SettingsNavigation,
) : LiveScreen() {
    private var known: List<ComputerProfile>? = null
    private var paired = emptyList<PairedComputer>()
    private var state: LinkState? = null

    init {
        watch(status) {
            state = it
            draw()
            // A new computer is paired before it connects.
            pairedComputers.refresh()
        }
        watch(computers) {
            known = it
            draw()
        }
        watch(pairedComputers) {
            val changed = it != paired
            paired = it
            if (changed) draw()
        }
    }

    private fun draw() {
        val context = rows.context
        rows.removeAllViews()
        rows.addTextRow(context.describe(state))
        val list = known
        withoutProfile(state, list)?.let { rows.addNewComputerRows(it, dialog, answers) }
        if (list != null) {
            val unknown = offered(paired, list, state)
            if (list.isEmpty() && unknown.isEmpty()) rows.addTextRow(context.getString(R.string.no_computers))
            val connected = (state as? LinkState.Connected)?.host
            ordered(list, connected).forEach { computer ->
                val name = if (computer.id == connected) {
                    context.getString(R.string.computer_connected, computer.name)
                } else {
                    computer.name
                }
                rows.addLinkRow(name) { navigation.openComputer(computer.id) }
            }
            unknown.forEach { computer ->
                rows.addLinkRow(context.getString(R.string.connect_to, computer.name)) { link.connect(computer.host) }
            }
        }
        rows.addLinkRow(R.string.new_computer) { navigation.pair() }
    }
}
