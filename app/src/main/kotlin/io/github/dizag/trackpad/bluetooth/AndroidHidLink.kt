package io.github.dizag.trackpad.bluetooth

import android.content.Context
import io.github.dizag.trackpad.CoreThread
import io.github.dizag.trackpad.core.hid.HidLink
import io.github.dizag.trackpad.core.hid.HidReport
import io.github.dizag.trackpad.core.hid.HostId
import io.github.dizag.trackpad.core.hid.LinkControl
import io.github.dizag.trackpad.core.hid.LinkListener

/**
 * The link to the computer over Android Bluetooth. [send] belongs to the core thread and
 * [listener] is called on it; the [LinkControl] calls may come from any thread.
 */
class AndroidHidLink(context: Context, private val core: CoreThread, listener: LinkListener) : HidLink, LinkControl {
    private val controller: LinkController

    init {
        val application = context.applicationContext
        val reports = HostReports(listener)
        val radio = AndroidHidRadio(application, core, BluetoothAccess(application), reports)
        controller = LinkController(radio, core, listener, reports)
    }

    override fun send(report: HidReport): Boolean = controller.send(report)

    override fun start(lastHost: HostId?) = core.post { controller.start(lastHost) }

    override fun connect(host: HostId) = core.post { controller.connect(host) }

    override fun stop() = core.post { controller.stop() }
}
