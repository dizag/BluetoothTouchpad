package io.github.dizag.trackpad

import android.app.Application
import io.github.dizag.trackpad.bluetooth.AndroidHidLink
import io.github.dizag.trackpad.bluetooth.BluetoothAccess
import io.github.dizag.trackpad.bluetooth.Pairing
import io.github.dizag.trackpad.core.hid.HidReport
import io.github.dizag.trackpad.ui.LinkStatus
import io.github.dizag.trackpad.ui.ScreenHost

/** Puts the concrete parts together and keeps the link up while a screen is open. */
class App : Application(), ScreenHost {
    private val core by lazy { CoreThread() }
    private val link by lazy { AndroidHidLink(this, core, status) }

    override val status by lazy { LinkStatus(mainExecutor) }
    override val pairing: Pairing by lazy { BluetoothAccess(this) }

    override fun onCreate() {
        super.onCreate()
        registerActivityLifecycleCallbacks(
            ScreenCounter(onFirst = ::retryLink, onNone = { link.stop() }),
        )
    }

    override fun retryLink() = link.start(status.lastHost)

    override fun moveCursorRight() = core.post {
        link.send(HidReport.Mouse(buttons = 0, dx = TEST_MOVE, dy = 0, wheel = 0, pan = 0))
    }

    private companion object {
        const val TEST_MOVE = 50
    }
}
