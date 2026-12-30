package io.github.dizag.trackpad.ui

import io.github.dizag.trackpad.bluetooth.PairedComputer
import io.github.dizag.trackpad.core.hid.LinkState
import io.github.dizag.trackpad.core.profile.ComputerProfile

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
