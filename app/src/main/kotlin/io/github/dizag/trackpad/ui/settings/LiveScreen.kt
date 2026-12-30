package io.github.dizag.trackpad.ui.settings

import android.view.ViewGroup
import io.github.dizag.trackpad.ports.Observed
import io.github.dizag.trackpad.ui.Watching

/** A screen that follows what changes while it is seen. */
abstract class LiveScreen : SettingsScreen {
    protected lateinit var rows: ViewGroup
        private set
    protected val dialog = ScreenDialog()
    private val watching = Watching()

    final override fun show(rows: ViewGroup) {
        this.rows = rows
    }

    fun start() = watching.start()

    fun stop() {
        dialog.dismiss()
        watching.stop()
    }

    /** Said once, when the screen is made; [onChange] is called only between [start] and [stop]. */
    protected fun <T> watch(source: Observed<T>, onChange: (T) -> Unit) = watching.add(source, onChange)
}
