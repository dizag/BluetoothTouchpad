package io.github.dizag.trackpad.ui.settings

import android.view.ViewGroup
import io.github.dizag.trackpad.R
import io.github.dizag.trackpad.core.hid.LinkState
import io.github.dizag.trackpad.core.profile.ComputerProfile
import io.github.dizag.trackpad.core.profile.FirstConnectAnswers
import io.github.dizag.trackpad.core.profile.ProfileEditor
import io.github.dizag.trackpad.core.typing.LayoutId
import io.github.dizag.trackpad.core.typing.LayoutProbe
import io.github.dizag.trackpad.core.typing.ProbeState
import io.github.dizag.trackpad.ui.ComputerList
import io.github.dizag.trackpad.ui.LinkStatus
import io.github.dizag.trackpad.ui.label
import io.github.dizag.trackpad.ui.withoutProfile

/** Finds the layout of the connected computer by typing a sample in each. */
class LayoutProbeScreen(
    private val status: LinkStatus,
    private val probe: ProbeControl,
    private val editor: ProfileEditor,
    private val computers: ComputerList,
    private val answers: FirstConnectAnswers,
) : SettingsScreen, LiveScreen {
    private lateinit var rows: ViewGroup
    private val dialog = ScreenDialog()
    private var known: List<ComputerProfile>? = null
    private var state: LinkState? = null
    private var progress = ProbeState.IDLE

    /** An old refusal says nothing until the user asks again. */
    private var asked = false
    private var saved: LayoutId? = null

    private val showState: (LinkState?) -> Unit = {
        state = it
        draw()
    }
    private val showProgress: (ProbeState) -> Unit = {
        progress = it
        draw()
    }

    private val showKnown: (List<ComputerProfile>?) -> Unit = {
        known = it
        draw()
    }

    override fun show(rows: ViewGroup) {
        this.rows = rows
    }

    override fun start() {
        status.observe(showState)
        probe.observe(showProgress)
        computers.observe(showKnown)
    }

    override fun stop() {
        dialog.dismiss()
        computers.stopObserving(showKnown)
        status.stopObserving(showState)
        probe.stopObserving(showProgress)
    }

    private fun draw() {
        val context = rows.context
        rows.removeAllViews()
        val connected = state as? LinkState.Connected
        if (connected == null) {
            rows.addTextRow(context.getString(R.string.probe_not_connected))
            return
        }
        // Until the list is read it is not known whether a picked layout could be kept.
        if (known == null) return
        val unknown = withoutProfile(connected, known)
        if (unknown != null) {
            rows.addNewComputerRows(unknown, dialog, answers)
            return
        }
        rows.addTextRow(context.getString(R.string.probe_instruction))
        rows.addLinkRow(R.string.probe_type) {
            asked = true
            probe.start()
        }
        if (progress == ProbeState.TYPING) rows.addTextRow(context.getString(R.string.probe_typing))
        if (progress == ProbeState.DICTATION && asked) rows.addTextRow(context.getString(R.string.probe_dictating))
        known?.find { it.id == connected.host }?.let { computer ->
            rows.addKeyboardKind(computer) { european ->
                editor.edit(connected.host) { it.copy(europeanKeyboard = european) }
            }
        }
        rows.addHeading(R.string.probe_question)
        LayoutProbe.VARIANTS.forEachIndexed { index, id ->
            rows.addLinkRow(context.getString(R.string.probe_variant, index + 1, context.getString(label(id)))) {
                editor.edit(connected.host) { it.copy(layout = id) }
                saved = id
                draw()
            }
        }
        saved?.let { rows.addTextRow(context.getString(R.string.probe_saved, context.getString(label(it)))) }
    }
}
