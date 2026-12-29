package io.github.dizag.trackpad

import android.app.Application
import io.github.dizag.trackpad.bluetooth.AndroidHidLink
import io.github.dizag.trackpad.bluetooth.AndroidHidRadio
import io.github.dizag.trackpad.bluetooth.BluetoothAccess
import io.github.dizag.trackpad.bluetooth.HostReports
import io.github.dizag.trackpad.bluetooth.LinkController
import io.github.dizag.trackpad.bluetooth.Pairing
import io.github.dizag.trackpad.core.hid.HidReport
import io.github.dizag.trackpad.ui.LinkStatus
import io.github.dizag.trackpad.ui.ScreenHost

/** Puts the concrete parts together and keeps the link up while a screen is open. */
class App : Application(), ScreenHost {
    private val core by lazy { CoreThread() }
    private val access by lazy { BluetoothAccess(this) }
    private val link by lazy {
        val reports = HostReports(status)
        val radio = AndroidHidRadio(this, core, access, reports)
        val controller = LinkController(radio, core, status, reports)
        AndroidHidLink(core, sender = controller, control = controller)
    }

    override val status by lazy { LinkStatus(mainExecutor) }
    override val pairing: Pairing get() = access

    override fun onCreate() {
        super.onCreate()
        registerActivityLifecycleCallbacks(
            ScreenCounter(onFirst = ::retryLink, onNone = { link.stop() }),
        )
    }

    // The link remembers the latest computer itself; a stored one will be passed here.
    override fun retryLink() = link.start(lastHost = null)

    override fun moveCursorRight() = core.post {
        link.send(HidReport.Mouse(buttons = 0, dx = TEST_MOVE, dy = 0, wheel = 0, pan = 0))
    }

    private companion object {
        const val TEST_MOVE = 50
    }
}
