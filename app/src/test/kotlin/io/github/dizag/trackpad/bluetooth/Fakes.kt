package io.github.dizag.trackpad.bluetooth

import io.github.dizag.trackpad.core.Cancellable
import io.github.dizag.trackpad.core.Scheduler
import io.github.dizag.trackpad.core.hid.EncodedReport
import io.github.dizag.trackpad.core.hid.HostId
import io.github.dizag.trackpad.core.hid.LinkListener
import io.github.dizag.trackpad.core.hid.LinkState

class RecordingListener : LinkListener {
    val events = mutableListOf<String>()
    val states = mutableListOf<LinkState>()

    override fun onState(s: LinkState) {
        states += s
    }

    override fun onFineScroll(enabled: Boolean) {
        events += "fineScroll $enabled"
    }

    override fun onCapsLock(on: Boolean) {
        events += "capsLock $on"
    }
}

class ManualScheduler : Scheduler {
    private class Task(val time: Long, val block: () -> Unit)

    private var now = 0L
    private val tasks = mutableListOf<Task>()

    override fun nowMs() = now

    override fun at(timeMs: Long, block: () -> Unit): Cancellable {
        val task = Task(timeMs, block)
        tasks += task
        return object : Cancellable {
            override fun cancel() {
                tasks -= task
            }
        }
    }

    fun advance(ms: Long) {
        val end = now + ms
        while (true) {
            val task = tasks.filter { it.time <= end }.minByOrNull { it.time } ?: break
            tasks -= task
            now = task.time
            task.block()
        }
        now = end
    }
}

class FakeRadio : HidRadio {
    var available = Availability.READY
    var refusesProfile = false
    var onPower: ((Boolean) -> Unit)? = null
    val profiles = mutableListOf<FakeProfile>()

    /** The answers of the next profiles to register(); true once they run out. */
    val registerAnswers = ArrayDeque<Boolean>()

    val profile get() = profiles.last()

    override fun availability() = available

    override fun watchPower(onPower: (Boolean) -> Unit): Cancellable {
        this.onPower = onPower
        return object : Cancellable {
            override fun cancel() {
                this@FakeRadio.onPower = null
            }
        }
    }

    override fun open(events: HidEvents): HidProfile? =
        if (refusesProfile) null else FakeProfile(events, registerAnswers).also { profiles += it }

    fun power(on: Boolean) {
        available = if (on) Availability.READY else Availability.OFF
        onPower?.invoke(on)
    }
}

class FakeProfile(val events: HidEvents, private val registerAnswers: ArrayDeque<Boolean>) : HidProfile {
    val calls = mutableListOf<String>()
    var connects = true
    var disconnects = true
    var sends = true

    override fun register(): Boolean {
        calls += "register"
        return registerAnswers.removeFirstOrNull() ?: true
    }

    override fun connect(host: HostId): Boolean {
        calls += "connect ${host.address}"
        return connects
    }

    override fun unregister() {
        calls += "unregister"
    }

    override fun disconnect(host: HostId): Boolean {
        calls += "disconnect ${host.address}"
        return disconnects
    }

    override fun send(host: HostId, report: EncodedReport): Boolean {
        calls += "send ${host.address} ${report.id}"
        return sends
    }

    override fun close() {
        calls += "close"
    }
}

class FakeHostMemory : HostMemory {
    var host: HostId? = null

    override fun recall() = host

    override fun remember(host: HostId) {
        this.host = host
    }
}

/** Picks what is preferred, unless told what else it knows. */
class FakePicker : HostPicker {
    var known: HostId? = null
    val asked = mutableListOf<HostId?>()

    override fun pick(preferred: HostId?): HostId? {
        asked += preferred
        return preferred ?: known
    }
}
