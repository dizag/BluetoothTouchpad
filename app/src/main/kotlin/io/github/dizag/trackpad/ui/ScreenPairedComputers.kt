package io.github.dizag.trackpad.ui

import io.github.dizag.trackpad.TaskQueue
import io.github.dizag.trackpad.bluetooth.PairedComputer
import io.github.dizag.trackpad.bluetooth.PairedComputers
import io.github.dizag.trackpad.core.hid.LinkState
import io.github.dizag.trackpad.core.profile.ComputerProfile
import java.util.concurrent.Executor

/** The computers paired with the phone, for the screens. Empty until they are first read. */
interface PairedList {
    fun observe(observer: (List<PairedComputer>) -> Unit)

    fun stopObserving(observer: (List<PairedComputer>) -> Unit)

    /** One may have been paired or unpaired since. */
    fun refresh()
}

/** Reads [computers] on [queue] and shows them on the thread of [screens]. */
class ScreenPairedComputers(
    private val queue: TaskQueue,
    screens: Executor,
    private val computers: PairedComputers,
) : PairedList {
    private val list = ScreenValue<List<PairedComputer>>(screens, emptyList())

    override fun observe(observer: (List<PairedComputer>) -> Unit) {
        list.observe(observer)
        refresh()
    }

    override fun stopObserving(observer: (List<PairedComputer>) -> Unit) = list.stopObserving(observer)

    override fun refresh() = queue.post { list.set(computers.paired()) }
}

/**
 * The [paired] computers to offer a connection to, by name: those without a profile. The connected
 * one is asked about instead. None until the profiles, [known], are read.
 */
fun offered(
    paired: List<PairedComputer>,
    known: List<ComputerProfile>?,
    state: LinkState?,
): List<PairedComputer> {
    if (known == null) return emptyList()
    val taken = known.map { it.id } + listOfNotNull((state as? LinkState.Connected)?.host)
    return paired.filter { it.host !in taken }.sortedBy { it.name.lowercase() }
}
