package io.github.dizag.trackpad

import android.app.Application
import io.github.dizag.trackpad.bluetooth.AndroidHidLink
import io.github.dizag.trackpad.bluetooth.AndroidHidRadio
import io.github.dizag.trackpad.bluetooth.BluetoothAccess
import io.github.dizag.trackpad.bluetooth.HostReports
import io.github.dizag.trackpad.bluetooth.LinkController
import io.github.dizag.trackpad.bluetooth.Pairing
import io.github.dizag.trackpad.core.gesture.GestureConfig
import io.github.dizag.trackpad.core.gesture.GestureRecognizer
import io.github.dizag.trackpad.core.gesture.TouchFrame
import io.github.dizag.trackpad.core.hid.LinkListeners
import io.github.dizag.trackpad.core.motion.Acceleration
import io.github.dizag.trackpad.core.motion.MotionConfig
import io.github.dizag.trackpad.core.output.Output
import io.github.dizag.trackpad.core.session.PointerRouter
import io.github.dizag.trackpad.core.session.Session
import io.github.dizag.trackpad.ui.LinkStatus
import io.github.dizag.trackpad.ui.ScreenHost
import io.github.dizag.trackpad.ui.TouchInput

/** Puts the concrete parts together and keeps the link up while a screen is open. */
class App : Application(), ScreenHost {
    private val core by lazy { CoreThread() }
    private val access by lazy { BluetoothAccess(this) }
    private val probe by lazy { latencyProbe(core::nowMs) }
    private val listeners = LinkListeners { listOf(status, session) }
    private val link: AndroidHidLink by lazy {
        val reports = HostReports(listeners)
        val radio = AndroidHidRadio(this, core, access, reports)
        val controller = LinkController(radio, core, listeners, reports)
        AndroidHidLink(core, sender = controller, control = controller)
    }
    private val session: Session by lazy {
        val output = Output(probe.link(link), core)
        val gestureConfig = GestureConfig()
        val motionConfig = MotionConfig()
        val router = PointerRouter(probe.pointer(output), Acceleration { motionConfig })
        // Nothing scrolls yet, so there is no inertia.
        val gestures = GestureRecognizer({ gestureConfig }, core, inertia = { false }, emit = router::on)
        Session(gestures, output)
    }

    override val status by lazy { LinkStatus(mainExecutor) }
    override val pairing: Pairing get() = access
    override val touch = object : TouchInput {
        override fun onFrame(f: TouchFrame) = core.post {
            probe.touched(f.timeMs)
            session.onTouch(f)
        }

        override fun onCancel() = core.post { session.onTouchCancelled() }
    }

    override fun onCreate() {
        super.onCreate()
        registerActivityLifecycleCallbacks(
            ScreenCounter(onFirst = ::retryLink, onNone = ::hide),
        )
    }

    // The link remembers the latest computer itself; a stored one will be passed here.
    override fun retryLink() = link.start(lastHost = null)

    private fun hide() {
        // Both go through the core thread in this order, so the release still reaches the computer.
        core.post { session.onHidden() }
        link.stop()
    }
}
