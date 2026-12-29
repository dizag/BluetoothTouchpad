package io.github.dizag.trackpad.ui.settings

import android.view.ViewGroup
import io.github.dizag.trackpad.R
import io.github.dizag.trackpad.core.hid.LinkState
import io.github.dizag.trackpad.core.profile.FirstConnectAnswers
import io.github.dizag.trackpad.ui.firstConnectDialog

/** Offers the first-connect question about [computer], which has no profile yet. */
fun ViewGroup.addNewComputerRows(computer: LinkState.Connected, dialog: ScreenDialog, answers: FirstConnectAnswers) {
    addTextRow(context.getString(R.string.computer_without_profile, computer.name))
    addLinkRow(R.string.describe_computer) {
        // Closing it changes nothing: it is offered here for as long as there is no profile.
        dialog.show { firstConnectDialog(context, computer, onSave = answers::save, onClose = {}) }
    }
}
