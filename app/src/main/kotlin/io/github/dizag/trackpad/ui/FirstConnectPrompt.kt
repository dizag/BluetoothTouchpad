package io.github.dizag.trackpad.ui

import android.app.AlertDialog
import android.content.Context
import io.github.dizag.trackpad.core.hid.LinkState

/** Keeps the dialog on the screen of [context] in step with the question, while that screen shows. */
class FirstConnectPrompt(private val context: Context, private val firstConnect: FirstConnect) {
    private var dialog: AlertDialog? = null
    private var shownFor: LinkState.Connected? = null
    private val update: (LinkState.Connected?) -> Unit = ::show

    fun start() = firstConnect.observe(update)

    /** The question stays unanswered and is put again on the next [start]. */
    fun stop() {
        firstConnect.stopObserving(update)
        show(null)
    }

    private fun show(computer: LinkState.Connected?) {
        if (computer == shownFor) return
        dialog?.dismiss()
        shownFor = computer
        dialog = computer?.let {
            firstConnectDialog(
                context,
                it,
                onSave = firstConnect::save,
                onClose = { firstConnect.dismiss(it.host) },
            ).apply { show() }
        }
    }
}
