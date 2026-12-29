package io.github.dizag.trackpad.core.profile

import io.github.dizag.trackpad.core.hid.HostId
import io.github.dizag.trackpad.core.hid.LinkListener
import io.github.dizag.trackpad.core.hid.LinkState
import io.github.dizag.trackpad.core.typing.Language

/**
 * The profile of the computer that is connected. Lives on the core thread.
 * [onChange] hears when the profile in force is another one.
 */
class CurrentComputer(
    private val store: ProfileStore,
    private val onChange: (ComputerProfile) -> Unit = {},
) : LinkListener, ProfileKeeper, ProfileEditor {
    private var connection: LinkState.Connected? = null

    /** The stored profile of [connection], read when it was made. */
    private var saved: ComputerProfile? = null

    /** The connected computer, if any. */
    val connectedHost: HostId? get() = connection?.host

    /**
     * A computer without a profile, or none at all, is taken for a Mac. Its keys are not exchanged
     * though: on any other computer that would type a wrong letter.
     */
    fun profile(): ComputerProfile = saved ?: ComputerProfile(
        connection?.host ?: NOBODY,
        connection?.name.orEmpty(),
        HostOs.MAC,
        europeanKeyboard = false,
    )

    /** For the connected computer the answer comes from memory, not from the store. */
    override fun isKnown(host: HostId): Boolean =
        if (host == connection?.host) saved != null else store.load(host) != null

    override fun save(p: ComputerProfile) {
        store.save(p)
        // Applies even if the write failed: it is what the user chose.
        if (p.id == connection?.host) telling { saved = p }
    }

    override fun edit(id: HostId, change: (ComputerProfile) -> ComputerProfile) {
        save(change(stored(id) ?: return))
    }

    override fun forget(id: HostId) {
        store.forget(id)
        // The copy goes too, or the next language guess would store it again.
        if (id == connection?.host) telling { saved = null }
    }

    /**
     * Keeps the guess of the language of [id], connected or not. Without a stored profile nothing
     * happens: storing one would keep the first-connect question from ever being asked.
     */
    fun saveLanguage(id: HostId, language: Language) {
        val now = stored(id) ?: return
        if (now.current != language) save(now.copy(current = language))
    }

    override fun onState(s: LinkState) {
        val next = s as? LinkState.Connected
        telling {
            if (next?.host != connection?.host) saved = next?.let { store.load(it.host) }
            connection = next
        }
    }

    override fun onFineScroll(enabled: Boolean) = Unit

    override fun onCapsLock(on: Boolean) = Unit

    private fun stored(id: HostId): ComputerProfile? =
        if (id == connection?.host) saved else store.load(id)

    private fun telling(change: () -> Unit) {
        val before = profile()
        change()
        val after = profile()
        if (after != before) onChange(after)
    }

    private companion object {
        val NOBODY = HostId("")
    }
}
