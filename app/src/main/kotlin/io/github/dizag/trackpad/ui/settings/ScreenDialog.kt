package io.github.dizag.trackpad.ui.settings

import android.app.AlertDialog

/** The one dialog of a screen: it must not outlive the screen. */
class ScreenDialog {
    private var shown: AlertDialog? = null

    /** A second tap while a dialog is up shows nothing more. */
    fun show(dialog: () -> AlertDialog) {
        if (shown?.isShowing == true) return
        shown = dialog().also { it.show() }
    }

    fun dismiss() {
        shown?.dismiss()
        shown = null
    }
}
