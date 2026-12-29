package io.github.dizag.trackpad.bluetooth

import io.github.dizag.trackpad.core.Cancellable
import io.github.dizag.trackpad.core.Scheduler
import io.github.dizag.trackpad.core.hid.EncodedReport
import io.github.dizag.trackpad.core.hid.HostId

/**
 * A radio that registers like Android's HidDeviceService: the app and its callback are stored
 * even when the native layer refuses, every further request is refused while they are stored,
 * unregistering forgets them at once but takes a while below, and the answer of that goes to
 * whatever callback is stored by then.
 */
class FakeHidService(private val scheduler: Scheduler) : HidRadio {
    private var stored: HidEvents? = null
    private var nativeRegistered = false
    private var leaving = false
    private val profiles = mutableListOf<HidEvents>()

    override fun availability() = Availability.READY

    override fun watchPower(onPower: (Boolean) -> Unit): Cancellable = object : Cancellable {
        override fun cancel() = Unit
    }

    override fun open(events: HidEvents): HidProfile {
        profiles += events
        return Profile(events)
    }

    /** The system hands over the latest profile. */
    fun answerProfile() = profiles.last().onReady()

    private fun later(ms: Long, block: () -> Unit) {
        scheduler.at(scheduler.nowMs() + ms, block)
    }

    private inner class Profile(private val events: HidEvents) : HidProfile {
        override fun register(): Boolean {
            if (stored != null) return false
            stored = events
            if (nativeRegistered) return false
            later(ANSWER_MS) {
                nativeRegistered = true
                stored?.onRegistration(true)
            }
            return true
        }

        override fun unregister() {
            if (stored == null) return
            stored = null
            if (!nativeRegistered || leaving) return
            leaving = true
            later(LEAVING_MS) {
                nativeRegistered = false
                leaving = false
                stored?.onRegistration(false)
            }
        }

        override fun connect(host: HostId) = true

        override fun disconnect(host: HostId) = true

        override fun send(host: HostId, report: EncodedReport) = true

        override fun close() = unregister()
    }

    private companion object {
        const val ANSWER_MS = 10L
        const val LEAVING_MS = 100L
    }
}
