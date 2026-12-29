package io.github.dizag.trackpad.ui.settings

import android.app.AlertDialog
import android.view.ViewGroup
import io.github.dizag.trackpad.R
import io.github.dizag.trackpad.core.command.StrokeNames
import io.github.dizag.trackpad.core.hid.HostId
import io.github.dizag.trackpad.core.hid.LinkControl
import io.github.dizag.trackpad.core.hid.LinkState
import io.github.dizag.trackpad.core.hid.Mods
import io.github.dizag.trackpad.core.profile.ComputerProfile
import io.github.dizag.trackpad.core.profile.FirstConnectAnswers
import io.github.dizag.trackpad.core.profile.HostOs
import io.github.dizag.trackpad.core.profile.ProfileEditor
import io.github.dizag.trackpad.core.profile.wordModInForce
import io.github.dizag.trackpad.core.typing.Language
import io.github.dizag.trackpad.ui.ComputerList
import io.github.dizag.trackpad.ui.LinkStatus
import io.github.dizag.trackpad.ui.describe
import io.github.dizag.trackpad.ui.label
import io.github.dizag.trackpad.ui.offeredLayouts

/** One computer; every change is saved as it is made. */
class ComputerScreen(
    private val id: HostId?,
    private val computers: ComputerList,
    private val editor: ProfileEditor,
    private val status: LinkStatus,
    private val link: LinkControl,
    private val answers: FirstConnectAnswers,
    private val navigation: SettingsNavigation,
) : SettingsScreen, LiveScreen {
    private lateinit var rows: ViewGroup
    private val dialog = ScreenDialog()
    private var profile: ComputerProfile? = null
    private var read = false
    private var state: LinkState? = null

    private val showKnown: (List<ComputerProfile>?) -> Unit = { list ->
        val now = list?.find { it.id == id }
        val changed = now != profile || read != (list != null)
        profile = now
        read = list != null
        if (changed) draw()
    }
    private val showState: (LinkState?) -> Unit = {
        state = it
        draw()
    }

    override fun show(rows: ViewGroup) {
        this.rows = rows
    }

    override fun start() {
        status.observe(showState)
        computers.observe(showKnown)
    }

    override fun stop() {
        dialog.dismiss()
        status.stopObserving(showState)
        computers.stopObserving(showKnown)
    }

    private fun draw() {
        rows.removeAllViews()
        val now = profile
        if (now == null) {
            val connected = (state as? LinkState.Connected)?.takeIf { it.host == id }
            if (read && connected != null) {
                rows.addNewComputerRows(connected, dialog, answers)
            } else if (read) {
                rows.addTextRow(rows.context.getString(R.string.computer_gone))
            }
            return
        }
        navigation.rename(now.name)
        addConnection(now)
        addBasics(now)
        rows.addSwitching(now, dialog, ::draw) { switch -> edit { it.copy(switch = switch) } }
        addWordButton(now)
        rows.addOwnKeys(now, dialog) { overrides -> edit { it.copy(overrides = overrides(it.overrides)) } }
        rows.addLinkRow(R.string.forget_computer) { askToForget(now) }
    }

    private fun addConnection(now: ComputerProfile) {
        rows.addTextRow(rows.context.describe(state))
        if ((state as? LinkState.Connected)?.host != now.id) {
            rows.addLinkRow(R.string.connect) { link.connect(now.id) }
        }
    }

    private fun addBasics(now: ComputerProfile) {
        val context = rows.context
        rows.addRadioRow(R.string.computer_system, HostOs.entries, now.os, { context.getString(label(it)) }) { os ->
            edit { it.copy(os = os) }
        }
        addLanguage(R.string.usual_language, now.usual) { language -> edit { it.copy(usual = language) } }
        addLanguage(R.string.language_now, now.current) { language -> edit { it.copy(current = language) } }
        rows.addRadioRow(R.string.computer_layout, offeredLayouts, now.layout, { context.getString(label(it)) }) { id ->
            edit { it.copy(layout = id) }
        }
        rows.addKeyboardKind(now) { european -> edit { it.copy(europeanKeyboard = european) } }
    }

    private fun addLanguage(name: Int, chosen: Language, onPick: (Language) -> Unit) = rows.addChoiceRow(
        name,
        Option(R.string.language_bulgarian),
        Option(R.string.language_other),
        chosen == Language.OTHER,
    ) { onPick(if (it) Language.OTHER else Language.BULGARIAN) }

    private fun addWordButton(now: ComputerProfile) = rows.addRadioRow(
        R.string.word_button,
        listOf(Mods.CTRL, Mods.ALT, Mods.GUI),
        now.wordModInForce(),
        { StrokeNames.modifier(it, now.os) },
    ) { mod -> edit { it.copy(wordMod = mod) } }

    private fun askToForget(now: ComputerProfile) = dialog.show {
        AlertDialog.Builder(rows.context)
            .setTitle(rows.context.getString(R.string.forget_title, now.name))
            .setMessage(R.string.forget_message)
            .setPositiveButton(R.string.forget) { _, _ ->
                editor.forget(now.id)
                navigation.close()
            }
            .setNegativeButton(R.string.cancel, null)
            .create()
    }

    private fun edit(change: (ComputerProfile) -> ComputerProfile) {
        id?.let { editor.edit(it, change) }
    }
}
