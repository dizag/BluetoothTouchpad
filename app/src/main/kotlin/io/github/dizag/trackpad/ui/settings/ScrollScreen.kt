package io.github.dizag.trackpad.ui.settings

import io.github.dizag.trackpad.R
import io.github.dizag.trackpad.core.hid.LinkState
import io.github.dizag.trackpad.core.motion.ScrollConfig
import io.github.dizag.trackpad.core.profile.ComputerProfile
import io.github.dizag.trackpad.core.profile.ProfileEditor
import io.github.dizag.trackpad.core.settings.Settings
import io.github.dizag.trackpad.core.settings.SettingsStore
import io.github.dizag.trackpad.ports.Observed
import io.github.dizag.trackpad.ui.connectedProfile

/**
 * How two fingers scroll, on every computer and on the connected one; every change is saved as it
 * is made.
 */
class ScrollScreen(
    private val store: SettingsStore,
    status: Observed<LinkState?>,
    computers: Observed<List<ComputerProfile>?>,
    private val editor: ProfileEditor,
) : LiveScreen() {
    private var state: LinkState? = null
    private var known: List<ComputerProfile>? = null
    private var shown: ComputerProfile? = null

    init {
        watch(status) {
            state = it
            update()
        }
        watch(computers) {
            known = it
            update()
        }
    }

    /** Only another profile draws again: a finger may be on the speed. */
    private fun update() {
        val now = connectedProfile(state, known)
        if (now == shown && rows.childCount > 0) return
        shown = now
        rows.removeAllViews()
        addForAll()
        now?.let(::addForConnected)
    }

    private fun addForAll() {
        val now = store.current
        val limits = ScrollConfig()
        rows.addSpeedRow(
            R.string.scroll_speed,
            now.scrollSpeed,
            Settings().scrollSpeed,
            SpeedScale(limits.minSpeed, limits.maxSpeed),
        ) { store.save(store.current.copy(scrollSpeed = it)) }
        rows.addSwitchRow(R.string.scroll_inertia, now.scrollInertia) {
            store.save(store.current.copy(scrollInertia = it))
        }
        rows.addSwitchRow(R.string.scroll_invert, now.scrollInvert) {
            store.save(store.current.copy(scrollInvert = it))
        }
    }

    private fun addForConnected(computer: ComputerProfile) = rows.addWheelKind(computer) { finer ->
        editor.edit(computer.id) { it.copy(finerWheel = finer) }
    }
}
